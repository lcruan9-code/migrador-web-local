package br.com.lcsistemas.syspdv.ourofarma.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * VSM ({@code clientes} + {@code endcli} + {@code telcli}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>1.958 clientes na base de referência, <b>todos pessoa física</b> ({@code FJ='F'}) — é
 * uma drogaria de bairro. 310 estão sem CPF. 1.136 têm endereço e 18 têm mais de um.
 *
 * <p><b>Não há cadastro de balcão para excluir.</b> Procurado por CONSUMIDOR, BALCÃO, À VISTA
 * e FINAL, com e sem acento: zero. O {@code CODCLI=1} chama-se "TESTE VSM" e é o registro que
 * o sistema cria na instalação, mas tem 3 títulos em aberto (R$ 28,30) — por isso <b>é
 * migrado</b>. Excluí-lo sumiria com dinheiro de verdade do contas a receber; se o operador
 * não quiser o cadastro, apaga no LC depois de conferir. Ver contrato §5.
 *
 * <p><b>Endereço: o desempate é nosso, não do acaso.</b> O script do setor faz um
 * {@code UPDATE ... JOIN endcli} sem escolher linha — com 18 clientes de dois endereços,
 * quem ganha depende da ordem de leitura. Aqui a regra é explícita: <b>RESIDENCIAL primeiro</b>
 * (1.125 das 1.154 linhas), e no empate o menor {@code IDENDCLI}.
 *
 * <p><b>Telefone em campo próprio</b> (contrato §5), pelo {@code TIPOTEL} da origem —
 * CELULAR 327, RESIDENCIAL 106, CONTATO 14, COMERCIAL 9. O fixo manda em {@code telefone}; o
 * celular fica em {@code tel_comercial}, ou sobe para {@code telefone} quando não há fixo
 * (que é o caso da maioria). O {@code CONTATO} não tem campo e vai para a {@code obs}.
 *
 * <p>Deixa {@code ctx["mapaClienteOurofarma"]} ligando {@code CODCLI} ao id do LC — é por ele
 * que o {@link OurofarmaReceberStep} acha o dono do título.
 */
public class OurofarmaClienteStep extends StepBase {

    /** Clientes que o LC já traz na instalação, inclusive o consumidor padrão (contrato §2). */
    private static final int CLIENTE_FIXOS = 2;
    static final String CHAVE_MAPA = "mapaClienteOurofarma";

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTE_FIXOS + 1),
                   "reset AI cliente");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<Integer, String[]> enderecos = carregarEnderecos(or);
        Map<Integer, String[]> telefones = carregarTelefones(or);

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT CODCLI, " + OfUtil.txtSql("NOMECLI") + " AS NOMECLI, "
                + OfUtil.txtSql("PAICLI") + " AS PAICLI, "
                + OfUtil.txtSql("MAECLI") + " AS MAECLI, "
                + OfUtil.txtSql("CONJUGE") + " AS CONJUGE, "
                + "CNPJCLI, RGCLI, RGEMISSOR, FJ, SEXOCLI, EMAILCLI, LIMITECLI, "
                + "CPFCONJUG, INSCRICAOMUNICIPAL, "
                + OfUtil.dataSql("DTNASC") + " AS DTNASC, "
                + OfUtil.dataSql("DTCADASTR") + " AS DTCADASTR "
                + "FROM " + OfUtil.SCHEMA + ".clientes ORDER BY CODCLI");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, tipo, "
                + "cpf_cnpj, rg, ie, ie_indicador, orgao, im, nascimento_adi, data_cadastro, "
                + "limite_credito, pai_adi, mae_adi, email_adi, sexo_adi, conjuje, cpf_conj, "
                + "cep, endereco, numero, bairro, referencia, telefone, tel_comercial, obs, "
                + "ativo, id_cidade, id_cidade2, id_estado, id_estado2, id_pais, "
                + "id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("CODCLI");
                String nome = OfUtil.txt(rs.getString("NOMECLI"));
                if (nome.isEmpty()) { ign++; continue; }

                boolean juridica = "J".equalsIgnoreCase(OfUtil.txt(rs.getString("FJ")));
                // Campo único na origem: em PJ o RGCLI é a inscrição estadual, em PF é o RG.
                // É o que o script do setor faz, e nesta base são 1.958 PF e nenhuma PJ.
                String doc = OfUtil.txt(rs.getString("RGCLI"));
                String rg = juridica ? "" : doc;
                String ie = juridica ? doc : "";

                String[] end = enderecos.get(Integer.valueOf(cod));
                String[] tel = telefones.get(Integer.valueOf(cod));

                int ibge = end != null ? OfUtil.inteiro(end[IBGE]) : 0;
                int[] ce = mapaCidade.get(Integer.valueOf(ibge));
                int idCidade = ce != null ? ce[0] : cidadeDef;
                int idEstado = ce != null ? ce[1] : estadoDef;

                try {
                    pst.setString(1,  fit(String.valueOf(cod), 20));   // numero_cartao
                    pst.setString(2,  fit(nome, 80));
                    pst.setString(3,  juridica ? fit(nome, 80) : "");
                    pst.setString(4,  juridica ? "J" : "F");
                    pst.setString(5,  fit(extrairNumeros(rs.getString("CNPJCLI")), 19));
                    pst.setString(6,  fit(rg, 17));
                    pst.setString(7,  fit(ie, 20));
                    pst.setString(8,  indicadorIe(null, ie, juridica ? "J" : "F"));
                    pst.setString(9,  fit(OfUtil.txt(rs.getString("RGEMISSOR")), 20));
                    pst.setString(10, fit(OfUtil.txt(rs.getString("INSCRICAOMUNICIPAL")), 20));
                    pst.setString(11, rs.getString("DTNASC"));
                    pst.setString(12, rs.getString("DTCADASTR"));
                    pst.setDouble(13, numBR(rs, "LIMITECLI"));
                    pst.setString(14, fit(OfUtil.txt(rs.getString("PAICLI")), 100));
                    pst.setString(15, fit(OfUtil.txt(rs.getString("MAECLI")), 100));
                    pst.setString(16, fit(OfUtil.txt(rs.getString("EMAILCLI")), 100));
                    pst.setString(17, sexo(rs.getString("SEXOCLI")));
                    pst.setString(18, fit(OfUtil.txt(rs.getString("CONJUGE")), 100));
                    pst.setString(19, fit(extrairNumeros(rs.getString("CPFCONJUG")), 19));
                    pst.setString(20, end != null ? fit(extrairNumeros(end[CEP]), 15) : "");
                    pst.setString(21, end != null ? fit(end[LOGRADOURO], 80) : "");
                    pst.setString(22, end != null ? fit(end[NUMERO], 10) : "");
                    pst.setString(23, end != null ? fit(end[BAIRRO], 45) : "");
                    pst.setString(24, end != null ? fit(end[COMPLEMENTO], 80) : "");
                    pst.setString(25, tel != null ? limparTelefone(tel[PRINCIPAL], 14) : "");
                    pst.setString(26, tel != null ? limparTelefone(tel[SECUNDARIO], 25) : "");
                    pst.setString(27, fit(observacao(tel), 100));
                    pst.setString(28, "1");
                    pst.setInt(29, idCidade);
                    pst.setInt(30, idCidade);
                    pst.setInt(31, idEstado);
                    pst.setInt(32, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(cod), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[OurofarmaClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo clientes: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[OurofarmaClienteStep] " + ins + " clientes, " + enderecos.size()
            + " com endereco, " + telefones.size() + " com telefone.");
        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    // Índices do vetor de endereço.
    private static final int CEP = 0, LOGRADOURO = 1, NUMERO = 2, BAIRRO = 3,
                             COMPLEMENTO = 4, IBGE = 5;

    /**
     * Um endereço por cliente, escolhido por regra e não pela ordem do banco.
     *
     * <p>{@code TIPOEND} medido nas 1.154 linhas: RESIDENCIAL 1.125, COMERCIAL 15, ENTREGA 7,
     * COBRANÇA 4, RUA 2, CASA 1. O residencial vem primeiro; no empate, o menor id.
     */
    private Map<Integer, String[]> carregarEnderecos(Connection or) {
        Map<Integer, String[]> mapa = new HashMap<Integer, String[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT e.CODCLI, e.CEPCLI, "
                + OfUtil.txtSql("e.ENDCLI") + " AS ENDCLI, "
                + OfUtil.txtSql("e.BAIRROCLI") + " AS BAIRROCLI, "
                + OfUtil.txtSql("e.COMPLEMENTO") + " AS COMPLEMENTO, "
                + "e.NUMERO, e.NUMCLI, c.CODIBGE "
                + "FROM " + OfUtil.SCHEMA + ".endcli e "
                + "LEFT JOIN " + OfUtil.SCHEMA + ".cidades c ON c.CODCID = e.CODCID "
                + "ORDER BY e.CODCLI, "
                + "CASE WHEN UPPER(TRIM(e.TIPOEND)) = 'RESIDENCIAL' THEN 0 ELSE 1 END, "
                + "e.IDENDCLI");
            while (rs.next()) {
                Integer cod = Integer.valueOf(rs.getInt("CODCLI"));
                if (mapa.containsKey(cod)) continue;          // o primeiro é o escolhido
                String numero = OfUtil.txt(rs.getString("NUMERO"));
                if (numero.isEmpty()) numero = OfUtil.txt(rs.getString("NUMCLI"));
                mapa.put(cod, new String[] {
                    OfUtil.txt(rs.getString("CEPCLI")),
                    OfUtil.txt(rs.getString("ENDCLI")),
                    numero,
                    OfUtil.txt(rs.getString("BAIRROCLI")),
                    OfUtil.txt(rs.getString("COMPLEMENTO")),
                    OfUtil.txt(rs.getString("CODIBGE"))
                });
            }
        } catch (SQLException e) {
            LOG.warning("[OurofarmaClienteStep] lendo endcli: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    // Índices do vetor de telefone.
    private static final int PRINCIPAL = 0, SECUNDARIO = 1, CONTATO = 2;

    /**
     * Telefones por cliente, já distribuídos nos campos do LC.
     *
     * <p>Com fixo: {@code telefone} = RESIDENCIAL e {@code tel_comercial} = CELULAR. Sem fixo
     * (o caso da maioria — 327 celulares contra 106 residenciais): o celular sobe para
     * {@code telefone}, e o COMERCIAL fica com a segunda vaga.
     */
    private Map<Integer, String[]> carregarTelefones(Connection or) {
        Map<Integer, String[]> mapa = new HashMap<Integer, String[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT CODCLI, UPPER(TRIM(TIPOTEL)) AS TIPOTEL, TELEFONE "
                + "FROM " + OfUtil.SCHEMA + ".telcli "
                + "WHERE TELEFONE IS NOT NULL AND TRIM(TELEFONE) <> '' "
                + "ORDER BY CODCLI, IDTELCLI");
            Map<Integer, String[]> brutos = new HashMap<Integer, String[]>();
            while (rs.next()) {
                Integer cod = Integer.valueOf(rs.getInt("CODCLI"));
                String tipo = OfUtil.txt(rs.getString("TIPOTEL"));
                String fone = OfUtil.txt(rs.getString("TELEFONE"));
                String[] v = brutos.get(cod);
                if (v == null) { v = new String[] {"", "", "", "", ""}; brutos.put(cod, v); }
                // O slot 4 é para tipo desconhecido ou NULL — separado do CONTATO de
                // propósito: só o que a origem chama de CONTATO pode sair rotulado assim na
                // obs. Na base há 1 cliente com TIPOTEL nulo, e inventar o rótulo para ele
                // seria escrever no cadastro uma informação que a origem não deu.
                int slot = "RESIDENCIAL".equals(tipo) ? 0
                         : "CELULAR".equals(tipo)     ? 1
                         : "COMERCIAL".equals(tipo)   ? 2
                         : "CONTATO".equals(tipo)     ? 3 : 4;
                if (v[slot].isEmpty()) v[slot] = fone;
            }
            for (Map.Entry<Integer, String[]> e : brutos.entrySet()) {
                String residencial = e.getValue()[0];
                String celular     = e.getValue()[1];
                String comercial   = e.getValue()[2];
                String contato     = e.getValue()[3];
                String outro       = e.getValue()[4];
                String principal, secundario;
                if (!residencial.isEmpty()) {
                    principal  = residencial;
                    secundario = !celular.isEmpty() ? celular : comercial;
                } else if (!celular.isEmpty()) {
                    principal  = celular;
                    secundario = comercial;
                } else if (!comercial.isEmpty()) {
                    principal  = comercial;
                    secundario = "";
                } else {
                    // Sobrou só o CONTATO (ou um tipo que a origem não nomeia). Ele costuma
                    // ser complemento e ir para a obs, mas quando é o ÚNICO telefone do
                    // cliente, deixá-lo só na observação seria perder o contato — medido na
                    // prova real: 5 clientes assim, de 397 com telefone.
                    principal  = !contato.isEmpty() ? contato : outro;
                    secundario = "";
                }
                // O CONTATO só vai para a obs se não tiver virado o telefone do cliente:
                // repetir o mesmo número nos dois lugares não informa nada.
                String obsContato = contato.equals(principal) ? "" : contato;
                mapa.put(e.getKey(), new String[] {principal, secundario, obsContato});
            }
        } catch (SQLException e) {
            LOG.warning("[OurofarmaClienteStep] lendo telcli: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** A obs do cliente é varchar(100): só o que não tem campo próprio. */
    private static String observacao(String[] tel) {
        String contato = (tel != null && tel[CONTATO] != null) ? tel[CONTATO] : "";
        return contato.isEmpty() ? "MIGRACAO VSM" : "CONTATO: " + contato;
    }

    /** O LC guarda o sexo por extenso; a origem, em uma letra. */
    private static String sexo(String v) {
        String s = OfUtil.txt(v).toUpperCase();
        if (s.startsWith("M")) return "Masculino";
        if (s.startsWith("F")) return "Feminino";
        return "";
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS, "rollback cliente");
    }
}

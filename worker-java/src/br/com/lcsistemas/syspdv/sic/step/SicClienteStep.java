package br.com.lcsistemas.syspdv.sic.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SIC ({@code TabCli}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>Na base de referência são 5.649 clientes, e <b>5.615 deles têm observação</b> — 14 MB de
 * histórico de compra escrito à mão pelo lojista, guardado no {@code .MB} ao lado da tabela.
 * Esse texto é o que o cliente mais vai sentir falta se não vier, então entra na {@code obs}.
 *
 * <p><b>Telefone e fax vão para as colunas próprias</b> (regra fixa da casa), e não só
 * empilhados na observação como fazia o script manual.
 *
 * <p><b>O balcão não vem.</b> "CONSUMIDOR FINAL" e companhia são o cadastro genérico de venda
 * à vista; o LC já tem o seu, e trazer o do SIC criaria um cliente duplicado — e, junto, uma
 * conta a receber que não é de ninguém.
 *
 * <p>O mapa {@code Controle → id} fica no contexto: o {@code LkCliente} do contas a receber
 * aponta para o {@code Controle}, não para o código impresso.
 */
public class SicClienteStep extends StepBase {

    /** Clientes que o LC já traz na instalação. */
    private static final int CLIENTE_FIXOS = 2;
    /**
     * A {@code obs} do cliente no LC é <b>varchar(100)</b>.
     *
     * <p>O histórico que o lojista escreve no SIC tem 2.600 caracteres em média, então quase
     * tudo é cortado. O script manual resolvia aumentando a coluna para 509; decisão do Ruan
     * em out/2026 foi <b>não mexer no schema do cliente</b>, e aqui o que se pode fazer é
     * gastar bem os 100: a observação entra primeiro, sem selo de migração na frente, porque
     * o começo da anotação ("PRIMEIRA COMPRA EM 20/06/08...") é a parte que informa.
     */
    private static final int OBS_MAX = 100;

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTE_FIXOS + 1),
                   "reset AI cliente");

        SicCidades cidades = SicCidades.carregar(my,
                ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());

        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0, cortados = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, endereco, "
                + "bairro, cep, telefone, fax, email_adi, obs, cpf_cnpj, ie, ie_indicador, "
                + "rg, nascimento_adi, pai_adi, cargo_emp, referencia, limite_credito, "
                + "id_cidade, id_cidade2, id_estado, id_estado2, id_clientecanal, id_pais, "
                + "id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0," + ID_PAIS + ","
                + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            for (Map<String, Object> r : SicUtil.banco(ctx).ler(SicUtil.T_CLIENTE)) {
                String controle = SicUtil.chave(r, "Controle");
                String nome = SicUtil.upper(r, "Nome");
                if (controle.isEmpty() || nome.isEmpty()) { ign++; continue; }
                if (ehBalcao(nome)) {
                    LOG.info("[SicClienteStep] balcao fora do cadastro: " + nome);
                    ign++; continue;
                }

                String doc = SicUtil.txt(r, "CGC");
                String ie = SicUtil.txt(r, "Insc");
                int[] cid = cidades.resolver(SicUtil.txt(r, "Cidade"), SicUtil.txt(r, "Estado"));
                try {
                    pst.setString(1, fit(controle, 20));
                    pst.setString(2, fit(nome, 60));
                    // Razão social só quando o documento é de empresa (CNPJ tem 14 dígitos).
                    pst.setString(3, ehCnpj(doc) ? fit(nome, 60) : "");
                    pst.setString(4, fit(SicUtil.upper(r, "Endereco"), 60));
                    pst.setString(5, fit(SicUtil.upper(r, "Bairro"), 40));
                    pst.setString(6, fit(SicUtil.txt(r, "Cep"), 9));
                    pst.setString(7, limparTelefone(SicUtil.txt(r, "Telefone"), 15));
                    pst.setString(8, limparTelefone(SicUtil.txt(r, "Fax"), 15));
                    pst.setString(9, fit(SicUtil.txt(r, "eMail"), 60));
                    String observacao = obs(r);
                    if (observacao.length() > OBS_MAX) cortados++;
                    pst.setString(10, fit(observacao, OBS_MAX));
                    pst.setString(11, fit(doc, 18));
                    pst.setString(12, fit(ie, 20));
                    pst.setString(13, indicadorIe(null, ie, "CLIENTE"));
                    pst.setString(14, fit(SicUtil.txt(r, "Identidade"), 20));
                    pst.setString(15, SicUtil.data(r, "Nascimento"));
                    pst.setString(16, fit(SicUtil.upper(r, "Filiacao"), 60));
                    pst.setString(17, fit(SicUtil.upper(r, "Profissao"), 40));
                    pst.setString(18, fit(SicUtil.txt(r, "RefCom"), 60));
                    pst.setDouble(19, SicUtil.num(r, "LimiteCred"));
                    pst.setInt(20, cid[0]);
                    pst.setInt(21, cid[0]);
                    pst.setInt(22, cid[1]);
                    pst.setInt(23, cid[1]);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(controle, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SicClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando cliente: " + e.getMessage(), e);
        } finally { close(pst); }

        // A tabela tem 14 MB de memo: solta da memória assim que o cadastro saiu.
        SicUtil.banco(ctx).esquecer(SicUtil.T_CLIENTE);

        if (cortados > 0) {
            LOG.warning("[SicClienteStep] " + cortados + " cliente(s) tiveram a observacao"
                + " cortada em " + OBS_MAX + " caracteres: e' o tamanho da coluna obs do LC,"
                + " e o historico do SIC e' bem maior que isso.");
            guardarAmostraErro(ctx, cortados + " observacao(oes) de cliente cortada(s) em "
                + OBS_MAX + " caracteres (tamanho da coluna obs do LC)");
        }

        ctx.put(SicUtil.MAPA_CLIENTE, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O cadastro genérico de venda à vista, que o LC já tem o seu. */
    static boolean ehBalcao(String nome) {
        String n = (nome == null ? "" : nome).trim().toUpperCase();
        return n.startsWith("CONSUMIDOR") || n.equals("CLIENTE FINAL")
            || n.equals("BALCAO") || n.equals("BALCÃO") || n.equals("A VISTA")
            || n.equals("VENDA BALCAO") || n.equals("NAO CADASTRADO");
    }

    /** CNPJ tem 14 dígitos; CPF, 11. */
    static boolean ehCnpj(String doc) {
        return (doc == null ? "" : doc).replaceAll("[^0-9]", "").length() == 14;
    }

    /**
     * A observação do cliente: o histórico que o lojista escreveu, e o que não coube em
     * coluna própria. Telefone e fax <b>não</b> se repetem aqui — já estão nos campos deles.
     */
    private static String obs(Map<String, Object> r) {
        StringBuilder sb = new StringBuilder();
        String livre = SicUtil.txt(r, "Obs");
        String atividade = SicUtil.txt(r, "Atividade");
        if (!atividade.isEmpty()) sb.append("ATIVIDADE: ").append(atividade).append("\n");
        if (!livre.isEmpty()) sb.append(livre).append("\n");
        sb.append("MIGRACAO SIC");
        return sb.toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTE_FIXOS, "rollback cliente");
    }
}

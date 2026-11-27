package br.com.lcsistemas.syspdv.sysala.step;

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
 * SYS ALA ({@code sys_cliente}) &rarr; {@code lc_sistemas.cliente}.
 *
 * <p>Medido na base de referência em 27/11/2026: <b>3.211 clientes</b>, 1.060 com CPF e 54 com
 * CNPJ. É crediário de mercadinho — a maioria do cadastro não tem documento, e isso é fiel.
 *
 * <p><b>O balcão não migra, e isso tem preço.</b> O cliente {@code cli_codigo} 1, "CONSUMIDOR",
 * é o balcão: o LC já traz o dele, e migrar o segundo duplicaria a venda avulsa (contrato §5).
 * <b>Os 80 títulos em aberto dele, somando R$ 16.651,96, saem junto</b> — o
 * {@link SysAlaReceberStep} loga esse número separado justamente para o operador não achar que
 * sumiu dinheiro sem explicação.
 *
 * <p><b>Telefone: o celular é a coluna que o cliente usa.</b> Medido: {@code cli_celular}
 * preenchido em 229, {@code cli_telefone} em 78, {@code cli_fax} em 3, {@code cli_telref1} em 1.
 * Por isso o campo principal do destino recebe o telefone quando existe e <b>cai para o
 * celular</b> quando não — sem isso, 229 clientes chegariam sem telefone nenhum no campo que a
 * tela do LC mostra primeiro. Os telefones de referência ({@code cli_telref1..5}) vão para a
 * observação, com o nome da referência, porque não têm coluna própria no destino.
 *
 * <p><b>{@code ie_indicador} sai do próprio IE, não da coluna da origem.</b> O SYS ALA tem
 * {@code cli_contribuinte_icms}, mas ela está <b>NULL nos 3.211</b> — não há o que migrar dali.
 * O indicador é deduzido pelo {@code StepBase.indicadorIe}, que é a regra única do projeto.
 *
 * <p>Deixa {@code ctx["mapaClienteSysAla"]} ({@code cli_codigo} como texto &rarr;
 * {@code cliente.id}), que o contas a receber usa.
 */
public class SysAlaClienteStep extends StepBase {

    private static final int CLIENTES_FIXOS = 2;
    private static final int DIGITOS_CNPJ = 14;

    public static final String CHAVE_MAPA = SysAlaUtil.MAPA_CLIENTE;

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = " + (CLIENTES_FIXOS + 1),
                   "reset AI cliente");

        SysAlaCidades cidades = SysAlaCidades.carregar(pg, my,
            ctx.getConfig().getCidadeDefaultId(), ctx.getConfig().getEstadoDefaultId());
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0, noPadrao = 0, balcao = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT cli_codigo, cli_nome, cli_fantasia, cli_cpf, cli_cnpj, cli_rgie,"
                + "       cli_endereco, cli_numero, cli_complemento, cli_bairro, cli_cidade,"
                + "       cli_estado, cli_cep, cli_telefone, cli_celular, cli_fax, cli_email,"
                + "       cli_obs, cli_pontodereferencia, cli_datanascimento, cli_cadastro,"
                + "       cli_limite, cli_pai, cli_mae, cli_contato, cli_ativo,"
                + "       cli_ref1, cli_telref1, cli_ref2, cli_telref2"
                + "  FROM sys_cliente ORDER BY cli_codigo");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente(numero_cartao, nome, razao_social, cpf_cnpj, "
                + "ie, ie_indicador, rg, tipo, nascimento_adi, data_cadastro, endereco, numero, "
                + "referencia, bairro, cep, telefone, tel_comercial, fax, email_adi, obs, "
                + "limite_credito, pai_adi, mae_adi, ativo, id_cidade, id_cidade2, id_estado, "
                + "id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?, "
                + ID_PAIS + ", 0, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = SysAlaUtil.txt(rs, "cli_nome");
                if (nome.isEmpty()) { ign++; continue; }
                if (SysAlaUtil.balcao(nome)) { balcao++; ign++; continue; }

                String id = SysAlaUtil.txt(rs, "cli_codigo");
                String cpf  = SysAlaUtil.digitos(SysAlaUtil.txt(rs, "cli_cpf"));
                String cnpj = SysAlaUtil.digitos(SysAlaUtil.txt(rs, "cli_cnpj"));
                String doc  = !cnpj.isEmpty() ? cnpj : cpf;
                String tipo = doc.length() == DIGITOS_CNPJ ? "J" : "F";

                // O SYS ALA guarda RG e IE na MESMA coluna; quem decide qual é o tipo de pessoa.
                String rgIe = SysAlaUtil.txt(rs, "cli_rgie");
                String ie = "J".equals(tipo) ? rgIe : "";
                String rg = "J".equals(tipo) ? "" : rgIe;

                String telefone = SysAlaUtil.txt(rs, "cli_telefone");
                String celular  = SysAlaUtil.txt(rs, "cli_celular");
                String fantasia = SysAlaUtil.txt(rs, "cli_fantasia");

                int[] cid = cidades.resolve(SysAlaUtil.txt(rs, "cli_cidade"),
                                            SysAlaUtil.txt(rs, "cli_estado"));
                if (cidades.ehPadrao(cid)) noPadrao++;

                try {
                    pst.setString(1, fit(id, 20));                                // numero_cartao
                    pst.setString(2, fit(nome, 80));
                    pst.setString(3, fit(fantasia.isEmpty() ? nome : fantasia, 80));
                    pst.setString(4, fit(doc, 19));
                    pst.setString(5, fit(ie, 20));
                    pst.setString(6, indicadorIe(null, ie, tipo));
                    pst.setString(7, fit(rg, 17));
                    pst.setString(8, tipo);
                    pst.setString(9, SysAlaUtil.data(rs, "cli_datanascimento"));
                    pst.setString(10, SysAlaUtil.data(rs, "cli_cadastro"));
                    pst.setString(11, fit(SysAlaUtil.txt(rs, "cli_endereco"), 80));
                    pst.setString(12, fit(SysAlaUtil.txt(rs, "cli_numero"), 10));
                    pst.setString(13, fit(SysAlaUtil.txt(rs, "cli_complemento"), 80));
                    pst.setString(14, fit(SysAlaUtil.txt(rs, "cli_bairro"), 45));
                    pst.setString(15, fit(SysAlaUtil.digitos(SysAlaUtil.txt(rs, "cli_cep")), 15));
                    pst.setString(16, limparTelefone(telefone.isEmpty() ? celular : telefone, 14));
                    pst.setString(17, limparTelefone(telefone.isEmpty() ? "" : celular, 25));
                    pst.setString(18, limparTelefone(SysAlaUtil.txt(rs, "cli_fax"), 14));
                    pst.setString(19, fit(SysAlaUtil.txt(rs, "cli_email"), 100));
                    pst.setString(20, observacao(rs, id));
                    pst.setDouble(21, SysAlaUtil.real(rs, "cli_limite"));
                    pst.setString(22, fit(SysAlaUtil.txt(rs, "cli_pai"), 100));
                    pst.setString(23, fit(SysAlaUtil.txt(rs, "cli_mae"), 100));
                    pst.setString(24, SysAlaUtil.SIM.equalsIgnoreCase(
                        SysAlaUtil.txt(rs, "cli_ativo")) ? "1" : "0");
                    pst.setInt(25, cid[0]);
                    pst.setInt(26, cid[0]);
                    pst.setInt(27, cid[1]);
                    pst.setInt(28, cid[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !id.isEmpty()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SysAlaClienteStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo sys_cliente: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SysAlaClienteStep] " + ins + " cliente(s); " + balcao
            + " de balcao fora (o LC ja tem o dele, e os titulos em aberto dele saem junto); "
            + noPadrao + " na cidade padrao da tela.");

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O que o SYS ALA tem e o destino não tem coluna para guardar. */
    private static String observacao(ResultSet rs, String id) {
        StringBuilder sb = new StringBuilder("SYS ALA ").append(id);
        String contato = SysAlaUtil.txt(rs, "cli_contato");
        if (!contato.isEmpty()) sb.append(" | CONTATO: ").append(contato);
        String ponto = SysAlaUtil.txt(rs, "cli_pontodereferencia");
        if (!ponto.isEmpty()) sb.append(" | PONTO DE REF: ").append(ponto);
        referencia(sb, SysAlaUtil.txt(rs, "cli_ref1"), SysAlaUtil.txt(rs, "cli_telref1"));
        referencia(sb, SysAlaUtil.txt(rs, "cli_ref2"), SysAlaUtil.txt(rs, "cli_telref2"));
        String obs = SysAlaUtil.txt(rs, "cli_obs");
        if (!obs.isEmpty()) sb.append(" | ").append(obs);
        return sb.toString();
    }

    private static void referencia(StringBuilder sb, String nome, String fone) {
        if (nome.isEmpty() && fone.isEmpty()) return;
        sb.append(" | REF: ").append(nome);
        if (!fone.isEmpty()) sb.append(' ').append(fone);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.cliente WHERE id > " + CLIENTES_FIXOS, "rollback cliente");
    }
}

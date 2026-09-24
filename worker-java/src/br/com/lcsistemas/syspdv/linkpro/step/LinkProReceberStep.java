package br.com.lcsistemas.syspdv.linkpro.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;

/**
 * LINK PRO ({@code pc_lancamento_parcela} a crédito, em aberto) &rarr;
 * {@code lc_sistemas.receber}.
 *
 * <p>A consulta e o porquê dela estão em {@link LinkProFinanceiro}.
 *
 * <p><b>Título sem cliente não entra.</b> São os lançamentos manuais de caixa, que o próprio
 * Link Pro exibe como "&lt;Não identificado&gt;" — no banco de referência, 28 dos 269, R$
 * 2.280,58. Sem cliente, a conta não abre no LC, então eles ficam contados como ignorados e o
 * total aparece no log.
 */
public class LinkProReceberStep extends StepBase {

    private static final int ID_PAGAMENTO_LP   = 6;
    private static final int ID_PLANOCONTAS_LP = 29;
    private static final int ID_CONTAMOV_LP    = 1;
    private static final int ID_CONVENIO_LP    = 1;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<Integer, Integer> mapaCliente = mapaCliente(ctx);
        String hoje = new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        String historico = "MIGRACAO LINK PRO: " + hoje;

        int ins = 0, ign = 0, err = 0, semCliente = 0, naoMigrado = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(LinkProFinanceiro.receber());

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber("
                + "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, "
                + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
                + "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, "
                + "valor_original, valor_rec, data_rec, juros_rec, multa_rec, valor_arec, "
                + "valor_desconto, agencia, conta, conciliado, numero_cheque, numero_boleto, "
                + "historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_COBRADOR + ", "
                + ID_VENDEDOR + ", " + ID_OPERADOR + ", "
                + ID_PAGAMENTO_LP + ", " + ID_PLANOCONTAS_LP + ", "
                + ID_CONTAMOV_LP + ", " + ID_CONVENIO_LP + ", "
                + "'FD', 'CA', '00', ?, ?, ?, ?, '1/1', "
                + "?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, ?)");

            while (rs.next()) {
                Integer idOrigem = toIntOrNull(rs.getString("id_contraparte"));
                if (idOrigem == null) { semCliente++; ign++; continue; }

                Integer idCliente = mapaCliente.get(idOrigem);
                if (idCliente == null) { naoMigrado++; ign++; continue; }

                String emissao = data(rs, "data_emissao");
                if (emissao == null) emissao = hoje;
                String documento = txt(rs.getString("documento"));
                String serie     = txt(rs.getString("serie"));
                String obs = "DOC " + documento + (serie.isEmpty() ? "" : " SERIE " + serie)
                           + " | " + historico;

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(documento, 20));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, data(rs, "data_vencimento"));
                    pst.setDouble(6, numBR(rs, "valor"));
                    pst.setString(7, historico);
                    pst.setString(8, fit(obs, 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[LinkProReceberStep] doc=" + documento + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber doc=" + documento + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo o financeiro: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semCliente > 0) {
            LOG.warning("[LinkProReceberStep] " + semCliente
                + " titulo(s) sem contraparte na origem (lancamento manual) — nao migrados.");
        }
        if (naoMigrado > 0) {
            LOG.warning("[LinkProReceberStep] " + naoMigrado
                + " titulo(s) de cliente que nao veio na migracao — nao migrados.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Data em texto (a origem entrega timestamp); null quando não há. */
    static String data(ResultSet rs, String coluna) {
        try {
            return data(rs.getString(coluna));
        } catch (SQLException e) {
            return null;
        }
    }

    /** Só a parte da data de um timestamp em texto ({@code 2015-01-27 00:00:00}). */
    static String data(String v) {
        if (v == null || v.trim().length() < 10) return null;
        return v.trim().substring(0, 10);
    }

    static String txt(String v) { return v == null ? "" : v.trim(); }

    @SuppressWarnings("unchecked")
    static Map<Integer, Integer> mapaCliente(MigracaoContext ctx) {
        Object o = ctx.get(LinkProClienteStep.CHAVE_MAPA);
        return o instanceof Map ? (Map<Integer, Integer>) o : new HashMap<Integer, Integer>();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

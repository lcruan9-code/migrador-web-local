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
 * LINK PRO ({@code pc_lancamento_parcela} a débito, em aberto) &rarr; {@code lc_sistemas.pagar}.
 *
 * <p>Mesmo razão financeiro do receber — o que muda é o lado do plano de contas. A consulta e o
 * porquê dela estão em {@link LinkProFinanceiro}.
 *
 * <p>No banco de referência todos os 40 títulos em aberto têm fornecedor (19 direto, 21 pela
 * compra), somando R$ 32.199,95.
 */
public class LinkProPagarStep extends StepBase {

    private static final int ID_PAGAMENTO_LP   = 46;
    private static final int ID_PLANOCONTAS_LP = 108;
    private static final int ID_CONTAMOV_LP    = 1;

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<Integer, Integer> mapaFornecedor = mapaFornecedor(ctx);
        String hoje = new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        String historico = "MIGRACAO LINK PRO: " + hoje;

        int ins = 0, ign = 0, err = 0, semFornecedor = 0, naoMigrado = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(LinkProFinanceiro.pagar());

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, parcela, valor_original, valor, "
                + "historico, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_LP + ", "
                + ID_PLANOCONTAS_LP + ", " + ID_CONTAMOV_LP + ", "
                + "'FP', 'CA', '00', ?, ?, ?, ?, '1/1', ?, ?, ?, ?)");

            while (rs.next()) {
                Integer idOrigem = toIntOrNull(rs.getString("id_contraparte"));
                if (idOrigem == null) { semFornecedor++; ign++; continue; }

                Integer idFornecedor = mapaFornecedor.get(idOrigem);
                if (idFornecedor == null) { naoMigrado++; ign++; continue; }

                String emissao = LinkProReceberStep.data(rs, "data_emissao");
                if (emissao == null) emissao = hoje;
                String documento = LinkProReceberStep.txt(rs.getString("documento"));
                double valor = numBR(rs, "valor");

                try {
                    pst.setInt(1, idFornecedor.intValue());
                    pst.setString(2, fit(documento, 20));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, LinkProReceberStep.data(rs, "data_vencimento"));
                    pst.setDouble(6, valor);
                    pst.setDouble(7, valor);
                    pst.setString(8, historico);
                    pst.setString(9, fit("DOC " + documento + " | " + historico, 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[LinkProPagarStep] doc=" + documento + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar doc=" + documento + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo o financeiro: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semFornecedor > 0) {
            LOG.warning("[LinkProPagarStep] " + semFornecedor
                + " titulo(s) sem contraparte na origem — nao migrados.");
        }
        if (naoMigrado > 0) {
            LOG.warning("[LinkProPagarStep] " + naoMigrado
                + " titulo(s) de fornecedor que nao veio na migracao — nao migrados.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> mapaFornecedor(MigracaoContext ctx) {
        Object o = ctx.get("mapaFornecedorLinkPro");
        return o instanceof Map ? (Map<Integer, Integer>) o : new HashMap<Integer, Integer>();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

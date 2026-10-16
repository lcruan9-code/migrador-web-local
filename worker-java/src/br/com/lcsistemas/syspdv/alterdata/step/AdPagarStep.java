package br.com.lcsistemas.syspdv.alterdata.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * ALTERDATA SHOP ({@code wshop.fluxo} com {@code tptitulo = 'P'}) &rarr;
 * {@code lc_sistemas.pagar} (títulos EM ABERTO).
 *
 * <p>Mesma tabela do contas a receber, outro {@code tptitulo} (ver {@link AdReceberStep}), e
 * o dono é o fornecedor em vez do cliente.
 *
 * <p>Na base de referência há <b>1 título a pagar em aberto</b> (R$ 164,21, de 2022) contra
 * 12 no total — o cliente não usa o módulo. O mapeamento está conferido contra a estrutura e
 * esse único título, e serve de norte para as próximas migrações do ALTERDATA.
 */
public class AdPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Object o = ctx.get(AdUtil.MAPA_FORNECEDOR);
        Map<String, Integer> mapaFor = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaFor == null || mapaFor.isEmpty()) {
            LOG.info("[AdPagarStep] nenhum fornecedor no cadastro — pagar fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_empresa, id_usuario, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, competencia, parcela, "
                + "valor_original, valor, valor_arec, historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', '00', "
                + "?,?,?,?, NULL, '1/1', ?,?,?,?,?)");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT f.idpessoa, f.nrtitulo, f.nmtitulo, f.dtemissao, f.dtvencimento, "
              + "f.vltitulo, f.vlpago, f.vldesconto, f.dshistorico, f.nmobservacao, n.dsnatlanc "
              + "FROM " + AdUtil.SCHEMA + ".fluxo f "
              + "LEFT JOIN " + AdUtil.SCHEMA + ".natlanc n ON n.idnatlanc = f.idnatlanc "
              + "WHERE f.tptitulo = 'P' AND f.dtbaixa IS NULL AND f.dtexclusao IS NULL "
              + "ORDER BY f.dtvencimento");

            while (rs.next()) {
                double saldo = AdReceberStep.saldo(rs);
                if (saldo <= 0) { ign++; continue; }

                String idpessoa = AdUtil.txt(rs, "idpessoa");
                Integer idFornecedor = idpessoa.isEmpty() ? null : mapaFor.get(idpessoa);
                if (idFornecedor == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor no cadastro (titulo="
                        + AdUtil.txt(rs, "nrtitulo") + ", nome=" + AdUtil.txt(rs, "nmtitulo") + ")");
                    ign++; continue;
                }

                String emissao = AdUtil.data(rs, "dtemissao");
                if (emissao == null) emissao = hoje;
                String vencimento = AdUtil.data(rs, "dtvencimento");
                if (vencimento == null) vencimento = emissao;

                try {
                    pst.setInt(1, idFornecedor.intValue());
                    pst.setString(2, fit(AdUtil.txt(rs, "nrtitulo"), 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setDouble(6, saldo);
                    pst.setDouble(7, saldo);
                    pst.setDouble(8, saldo);
                    pst.setString(9, fit(AdReceberStep.historico(rs), 100));
                    pst.setString(10, "MIGRADO DO SISTEMA ALTERDATA: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "pagar " + AdUtil.txt(rs, "nrtitulo")
                        + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando pagar: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

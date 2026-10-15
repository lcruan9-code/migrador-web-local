package br.com.lcsistemas.syspdv.sic.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Map;

/**
 * SIC ({@code TabCp1}) &rarr; {@code lc_sistemas.pagar} (títulos EM ABERTO).
 *
 * <p>Em aberto é {@code Valor > 0} com fornecedor cadastrado — o mesmo filtro do script
 * manual, que exige {@code LkFornec > 0} e descarta quem não casa.
 *
 * <p><b>Na base de referência há só 2 linhas, as duas com {@code LkFornec = 0}</b> ("nao
 * cadastrado", lançadas por entrada no estoque em 2018), então este step grava zero e conta
 * as duas como ignoradas. Não é falha do mapeamento: é loja que não usa o contas a pagar do
 * SIC. O step existe porque o módulo é usado em outras das 30 migrações.
 */
public class SicPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Object o = ctx.get(SicUtil.MAPA_FORNECEDOR);
        Map<String, Integer> mapaFor = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaFor == null || mapaFor.isEmpty()) {
            LOG.info("[SicPagarStep] nenhum fornecedor no cadastro — pagar fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_empresa, id_usuario, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, competencia, parcela, "
                + "valor_original, valor, historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', '00', "
                + "?,?,?,?, NULL, ?,?,?,?,?)");

            for (Map<String, Object> r : SicUtil.banco(ctx).ler(SicUtil.T_PAGAR)) {
                double valor = SicUtil.num(r, "Valor");
                if (valor <= 0) { ign++; continue; }

                String codFor = SicUtil.chave(r, "LkFornec");
                Integer idFornecedor = codFor.isEmpty() ? null : mapaFor.get(codFor);
                if (idFornecedor == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor no cadastro (LkFornec="
                        + (codFor.isEmpty() ? "0" : codFor) + ", credor="
                        + SicUtil.txt(r, "Credor") + ")");
                    ign++; continue;
                }

                String emissao = SicUtil.data(r, "Entrada");
                if (emissao == null) emissao = hoje;
                String vencimento = SicUtil.data(r, "Vencimento");
                if (vencimento == null) vencimento = emissao;

                try {
                    pst.setInt(1, idFornecedor.intValue());
                    pst.setString(2, fit(SicUtil.txt(r, "NUMDOC"), 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(SicReceberStep.parcela(SicUtil.txt(r, "Parcela")), 6));
                    pst.setDouble(7, valor);
                    pst.setDouble(8, valor);
                    pst.setString(9, fit(SicUtil.txt(r, "Origem"), 100));
                    pst.setString(10, "MIGRACAO SIC: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SicPagarStep] doc=" + SicUtil.txt(r, "NUMDOC")
                        + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar " + SicUtil.txt(r, "NUMDOC")
                        + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando pagar: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

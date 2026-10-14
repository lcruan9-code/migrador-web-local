package br.com.lcsistemas.syspdv.siac.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Map;

/**
 * SIAC ({@code SACDUPP}) &rarr; {@code lc_sistemas.pagar} (títulos EM ABERTO).
 *
 * <p>Mesma regra do a receber: em aberto é o que não tem {@code DATPAG} e cujo {@code PAGO}
 * não é {@code 'B'}/{@code 'S'}. O fornecedor vem do {@code FORNEC}, pelo mapa do
 * {@link SiacFornecedorStep}.
 *
 * <p><b>Sem gabarito de dados.</b> No banco de referência as 1.637 linhas estão <b>todas
 * baixadas</b> e a {@code SACFORN} veio vazia, então este step sai zerado ali e o mapeamento
 * vem da estrutura. Ao migrar o primeiro cliente que tenha título a pagar, confira o total
 * contra um relatório do próprio SIAC.
 */
public class SiacPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Object o = ctx.get(SiacUtil.MAPA_FORNECEDOR);
        Map<String, Integer> mapaForn = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaForn == null || mapaForn.isEmpty()) {
            LOG.info("[SiacPagarStep] nenhum fornecedor no cadastro — pagar fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_usuario, id_empresa, id_pagamento, "
                + "id_planocontas, id_fornecedor, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, parcela, valor_original, valor, "
                + "valor_desc, valor_pag, data_pag, juros_pag, multa_pag, multa, juros, "
                + "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, "
                + "valor_arec, obs) "
                + "VALUES (" + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", ?, " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', "
                + "?, NULL, ?,?,?,?, ?,?, 0.000, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, "
                + "'', '', NULL, '', '', ?, 0.000, ?)");

            for (Map<String, Object> r : SiacUtil.banco(ctx).ler("SACDUPP")) {
                if (!SiacReceberStep.emAberto(r)) continue;

                String codForn = SiacUtil.txt(r, "FORNEC");
                Integer idForn = mapaForn.get(codForn);
                if (idForn == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor no cadastro (cod=" + codForn
                        + ", duplicata=" + SiacUtil.txt(r, "DUPLICATA") + ")");
                    ign++; continue;
                }

                String emissao = SiacUtil.data(r, "EMISSAO");
                if (emissao == null) emissao = hoje;
                String vencimento = SiacUtil.data(r, "VENC");
                if (vencimento == null) vencimento = emissao;
                double valor = SiacReceberStep.valorEmAberto(r);

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(SiacUtil.txt(r, "DUPLICATA"), 20));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(SiacReceberStep.parcela(SiacUtil.txt(r, "DUPLICATA")), 6));
                    pst.setDouble(7, valor);
                    pst.setDouble(8, valor);
                    pst.setString(9, SiacUtil.txt(r, "OBS"));
                    pst.setString(10, "MIGRACAO SIAC: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SiacPagarStep] duplicata=" + SiacUtil.txt(r, "DUPLICATA")
                        + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar " + SiacUtil.txt(r, "DUPLICATA")
                        + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { } }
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

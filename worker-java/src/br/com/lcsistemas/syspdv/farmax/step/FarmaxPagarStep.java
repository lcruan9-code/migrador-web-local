package br.com.lcsistemas.syspdv.farmax.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * FARMAX ({@code CONTAS_PAGAR}) → {@code lc_sistemas.pagar}.
 *
 * <p>SCRIPT: {@code where status = 'A' and cd_filial in(0,1) and id_fornecedor is not null}, e o
 * valor migrado é o que <b>falta pagar</b>: {@code valor - (vl_pagamento + vl_desconto)}.
 *
 * <p>O de-para do fornecedor, que o script fazia com a coluna temporária {@code codigo} no
 * destino, vem do mapa que o FornecedorStep deixou no contexto.
 */
public class FarmaxPagarStep extends StepBase {

    private static final int ID_PAGAMENTO_FARMAX   = 46;
    private static final int ID_PLANOCONTAS_FARMAX = 108;
    private static final int ID_CONTAMOV_FARMAX    = 1;

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<Integer, Integer> mapaFornecedor = ctx.getMapaFornecedor();
        String historico = "Migracao: " + FarmaxUtil.hoje();

        int ins = 0, ign = 0, err = 0, semFornecedor = 0, semSaldo = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CD_DISTRIBUIDOR, NUMERO_NOTA, DT_LANCAMENTO, DT_VENCIMENTO, VALOR, "
                + "VL_PAGAMENTO, VL_DESCONTO, HISTORICO "
                + "FROM CONTAS_PAGAR WHERE STATUS = 'A' AND CD_FILIAL IN (0, 1)");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar("
                + "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, "
                + "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, "
                + "vencimento, competencia, parcela, valor_original, valor, valor_desc, valor_pag, "
                + "data_pag, juros_pag, multa_pag, multa, juros, agencia, conta, conciliado, "
                + "numero_cheque, numero_boleto, historico, valor_arec, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_FARMAX + ", "
                + ID_PLANOCONTAS_FARMAX + ", " + ID_CONTAMOV_FARMAX + ", "
                + "'FP', 'CA', '00', ?, ?, ?, ?, NULL, '1/1', ?, ?, 0.000, 0.000, NULL, "
                + "0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, 0.000, ?)");

            while (rs.next()) {
                Integer codigo = FarmaxUtil.codigoInt(rs.getString("CD_DISTRIBUIDOR"));
                Integer idFornecedor = codigo == null ? null : mapaFornecedor.get(codigo);
                if (idFornecedor == null) { semFornecedor++; ign++; continue; }

                // SCRIPT: valor - (vl_pagamento + vl_desconto) — o que falta pagar.
                double saldo = numBR(rs, "VALOR") - (numBR(rs, "VL_PAGAMENTO") + numBR(rs, "VL_DESCONTO"));
                if (saldo <= 0) { semSaldo++; ign++; continue; }

                String lancamento = FarmaxUtil.data(rs, "DT_LANCAMENTO");

                try {
                    pst.setInt(1, idFornecedor.intValue());
                    pst.setString(2, fit(FarmaxUtil.txt(rs.getString("NUMERO_NOTA")), 12));
                    pst.setString(3, lancamento);
                    // SCRIPT: emissao = concat(dt_lancamento,' ',time(now()))
                    pst.setString(4, lancamento == null ? FarmaxUtil.agora()
                                                        : lancamento + " " + FarmaxUtil.horaAgora());
                    pst.setString(5, FarmaxUtil.data(rs, "DT_VENCIMENTO"));
                    pst.setDouble(6, saldo);
                    pst.setDouble(7, saldo);
                    pst.setString(8, historico);
                    pst.setString(9, "HISTORICO: " + FarmaxUtil.txt(rs.getString("HISTORICO")));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[FarmaxPagarStep] fornecedor=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar fornecedor=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CONTAS_PAGAR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semFornecedor > 0) {
            LOG.warning("[FarmaxPagarStep] " + semFornecedor
                + " titulo(s) em aberto sem fornecedor correspondente — nao migrados (regra do script).");
        }
        if (semSaldo > 0) {
            LOG.info("[FarmaxPagarStep] " + semSaldo + " titulo(s) 'A' ja' quitados (saldo <= 0) — ignorados.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

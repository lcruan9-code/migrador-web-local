package br.com.lcsistemas.syspdv.ecocentauro.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Calendar;
import java.util.Map;

/**
 * ECO CENTAURO ({@code TPAGPARCELA}) → {@code lc_sistemas.pagar}.
 *
 * <p>SCRIPT: {@code where valorpendente > 0 and empresa = 1 and id_fornecedor is not null}; o
 * valor migrado é o <b>pendente</b>.
 *
 * <p><b>Emissão.</b> A origem não guarda a data de emissão do título, e o script a inventa com
 * {@code DATE_SUB(vencimento, INTERVAL 30 DAY)} — é o que fazemos aqui, com a mesma conta.
 */
public class EcoPagarStep extends StepBase {

    private static final int ID_PAGAMENTO_ECO   = 46;
    private static final int ID_PLANOCONTAS_ECO = 108;
    private static final int ID_CONTAMOV_ECO    = 1;

    /** SCRIPT: {@code emissao = vencimento - 30 dias}. */
    private static final int DIAS_ANTES_DO_VENCIMENTO = 30;

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<String, Integer> mapaFornecedor = EcoReceberStep.mapaTexto(ctx, EcoFornecedorStep.CHAVE_MAPA);
        String historico = "MIGRACAO ECO CENTAURO: " + EcoUtil.hoje();

        int ins = 0, ign = 0, err = 0, semFornecedor = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT FORNECEDOR, DOCUMENTO, VENCIMENTO, VALORPENDENTE FROM TPAGPARCELA "
                + "WHERE VALORPENDENTE > 0 AND EMPRESA = " + EcoUtil.EMPRESA_ORIGEM);

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar("
                + "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, "
                + "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor, valor_desc, valor_pag, data_pag, "
                + "juros_pag, multa_pag, multa, juros, agencia, conta, conciliado, numero_cheque, "
                + "numero_boleto, historico, valor_arec, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_ECO + ", "
                + ID_PLANOCONTAS_ECO + ", " + ID_CONTAMOV_ECO + ", "
                + "'FP', 'CA', ?, '', ?, ?, ?, '1/1', ?, ?, 0.000, 0.000, NULL, "
                + "0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, 0.000, ?)");

            while (rs.next()) {
                String codigo = EcoUtil.txt(rs.getString("FORNECEDOR"));
                Integer idFornecedor = codigo.isEmpty() ? null : mapaFornecedor.get(codigo);
                if (idFornecedor == null) { semFornecedor++; ign++; continue; }

                String vencimento = EcoUtil.data(rs, "VENCIMENTO");
                String emissao    = menos30(rs);
                double valor      = numBR(rs, "VALORPENDENTE");

                try {
                    pst.setInt(1, idFornecedor.intValue());
                    pst.setString(2, fit(EcoUtil.txt(rs.getString("DOCUMENTO")), 20));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao == null ? EcoUtil.agora() : emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setDouble(6, valor);
                    pst.setDouble(7, valor);
                    pst.setString(8, historico);
                    pst.setString(9, historico);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[EcoPagarStep] fornecedor=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar fornecedor=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TPAGPARCELA: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semFornecedor > 0) {
            LOG.warning("[EcoPagarStep] " + semFornecedor
                + " titulo(s) pendente(s) sem fornecedor correspondente — nao migrados.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** {@code vencimento - 30 dias}, em texto; null quando não há vencimento. */
    private static String menos30(ResultSet rs) {
        try {
            java.sql.Date v = rs.getDate("VENCIMENTO");
            if (v == null) return null;
            Calendar c = Calendar.getInstance();
            c.setTime(v);
            c.add(Calendar.DAY_OF_MONTH, -DIAS_ANTES_DO_VENCIMENTO);
            return new java.sql.Date(c.getTimeInMillis()).toString();
        } catch (SQLException e) {
            return null;
        }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

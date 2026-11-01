package br.com.lcsistemas.syspdv.suportewere.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.util.Map;

/**
 * SUPORTEWERE → {@code lc_sistemas.pagar} (só o que está em aberto).
 *
 * <p>Mesma regra provada no receber: {@code dup00_status = 0} coincide com
 * {@code dup00_datpag IS NULL} nos <b>1.052 títulos em aberto</b>, nos dois sentidos.
 * Total medido: <b>R$ 1.198.772,61</b>, de 129 fornecedores, sem nenhum título órfão.
 *
 * <p>Diferença em relação ao receber: aqui o sufixo de {@code dup00_codigo} <b>é</b> a
 * parcela de verdade ({@code 12627615/1}, {@code /2}, {@code /3}) — 4.770 títulos a usam.
 * E não há balcão a excluir: fornecedor é sempre fornecedor.
 */
public class SwPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<String, Integer> mForn = SwUtil.mapa(ctx, SwUtil.MAPA_FORNECEDOR);
        if (mForn.isEmpty()) {
            LOG.warning("[SwPagarStep] mapa de fornecedor vazio — nenhum título vai casar.");
        }

        int ins = 0, err = 0, ign = 0, semFornecedor = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT d.dup00_codfor, "
              + "       CAST(d.dup00_numfat AS VARCHAR(30))  AS documento, "
              + "       CAST(d.dup00_codigo AS VARCHAR(40))  AS codigo, "
              + "       d.dup00_datemi, d.dup00_datven, "
              + "       ISNULL(d.dup00_valor, 0)  AS valor, "
              + "       ISNULL(d.dup00_valpag, 0) AS valpag, "
              + "       CAST(d.dup00_observ AS VARCHAR(200)) AS observ "
              + "FROM " + SwUtil.DB_FINANCEIRO + "finpagdup00 d "
              + "WHERE d.dup00_status = 0 AND d.dup00_datpag IS NULL "
              + "ORDER BY d.dup00_codfor, d.dup00_datven");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar("
              + "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, "
              + "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, "
              + "vencimento, competencia, parcela, valor_original, valor, obs, historico) "
              + "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,NULL,?, ?,?,?,?)");

            while (rs.next()) {
                Integer idForn = mForn.get(String.valueOf(rs.getInt("dup00_codfor")));
                if (idForn == null) { semFornecedor++; ign++; continue; }

                // O pagar da origem não tem coluna de saldo pronta: o aberto é o que falta
                // pagar. Nos 1.052 medidos o valor pago é zero, então dá no mesmo — mas a
                // subtração protege o cliente que baixar parcialmente.
                double saldo = SwUtil.clamp(rs.getDouble("valor") - rs.getDouble("valpag"));
                if (saldo <= 0) { ign++; continue; }

                Date emissao = rs.getDate("dup00_datemi");
                Date venc    = rs.getDate("dup00_datven");
                // lancamento é DATE e emissao é DATETIME no destino — ver SwReceberStep.
                String emiStr = (emissao != null ? emissao.toString()
                    : new Date(System.currentTimeMillis()).toString());
                String emiDatetime = emiStr + " " + new Time(System.currentTimeMillis()).toString();
                String historico = SwUtil.s(rs.getString("observ"));

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setInt(2, ID_USUARIO);
                    pst.setInt(3, ID_EMPRESA);
                    pst.setInt(4, ID_PAGAMENTO_PAGAR);
                    pst.setInt(5, ID_PLANOCONTAS_PAGAR);
                    pst.setInt(6, ID_CONTAMOV_PAGAR);
                    pst.setString(7, "FD");
                    pst.setString(8, "CA");
                    pst.setString(9, "00");
                    pst.setString(10, fit(SwUtil.s(rs.getString("documento")), 15));
                    pst.setString(11, emiStr);        // lancamento → DATE
                    pst.setString(12, emiDatetime);   // emissao    → DATETIME
                    pst.setDate(13, venc);
                    pst.setString(14, fit(SwReceberStep.parcela(rs.getString("codigo")), 10));
                    pst.setDouble(15, saldo);
                    pst.setDouble(16, saldo);
                    pst.setString(17, fit(historico, 200));
                    pst.setString(18, fit(historico, 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "pagar doc=" + SwUtil.s(rs.getString("documento"))
                        + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo finpagdup00: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SwPagarStep] " + ins + " títulos em aberto; "
               + semFornecedor + " sem fornecedor no destino.");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback SwPagarStep");
    }
}

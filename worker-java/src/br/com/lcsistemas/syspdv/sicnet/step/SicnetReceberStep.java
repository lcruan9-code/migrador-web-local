package br.com.lcsistemas.syspdv.sicnet.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * SICNET (SQL Server dbo.tabcr1) → lc_sistemas.receber
 *
 * <p>SCRIPT.txt (linhas 198-218): só divida &gt; 0; id_cliente via
 * {@code cliente.numero_cartao = tabcr1.lkcliente}; n_documento←numdoc,
 * lancamento←date(data), emissao←date(data)+hora, vencimento←date(vencimento),
 * valor_original←valor; id_pagamento=6, id_planocontas=29, id_contamovimento=1,
 * tipo='FD', status='CA', documento='00', parcela='1/1'; historico='Migracao: ...',
 * obs='DIVIDA: {divida}'. Ignora registros sem cliente mapeado.
 */
@SuppressWarnings("unchecked")
public class SicnetReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaCli = (Map<String, Integer>) ctx.get("mapaClienteSicnet");
        if (mapaCli == null) {
            LOG.warning("[SicnetReceberStep] mapaClienteSicnet ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(lkcliente AS VARCHAR(30)) AS lkcliente, numdoc, data, vencimento, valor, divida " +
                "FROM dbo.tabcr1 WHERE divida > 0");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
                "tipo, status, documento, n_documento, " +
                "lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, data_rec, juros_rec, multa_rec, " +
                "retencao_rec, valor_arec, valor_desconto, " +
                "agencia, conta, conciliado, numero_cheque, numero_boleto, " +
                "historico, obs) " +
                "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,?, ?,?,?,?, ?,0.000,NULL,0.000,0.000, " +
                "        0.000,0.000,0.000, '','','','','', ?,?)");

            String stamp = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String lkcli = s(rs.getString("lkcliente"));
                String numdoc = s(rs.getString("numdoc"));
                Date   data   = safeGetDate(rs, "data");
                Date   vencto = safeGetDate(rs, "vencimento");
                double valor  = clamp(rs.getDouble("valor"));
                double divida = clamp(rs.getDouble("divida"));

                Integer idCli = mapaCli.get(lkcli);
                if (idCli == null) { ign++; continue; }
                if (divida <= 0) { ign++; continue; }

                String dataStr = (data != null ? data.toString() : new Date(System.currentTimeMillis()).toString());
                String lancEmissao = dataStr + " " + new Time(System.currentTimeMillis()).toString();

                try {
                    pst.setInt(1, idCli);
                    pst.setInt(2, ID_EMPRESA);
                    pst.setInt(3, ID_USUARIO);
                    pst.setInt(4, ID_COBRADOR);
                    pst.setInt(5, ID_VENDEDOR);
                    pst.setInt(6, ID_OPERADOR);
                    pst.setInt(7, ID_PAGAMENTO_REC);       // 6
                    pst.setInt(8, ID_PLANOCONTAS_REC);     // 29
                    pst.setInt(9, ID_CONTAMOV_REC);        // 1
                    pst.setInt(10, 0);                     // id_convenio (SCRIPT usa 0)
                    pst.setString(11, "FD");
                    pst.setString(12, "CA");
                    pst.setString(13, "00");
                    pst.setString(14, fit(numdoc, 15));    // n_documento varchar(15)
                    pst.setString(15, dataStr);            // lancamento (date)
                    pst.setString(16, lancEmissao);        // emissao (datetime)
                    if (vencto != null) pst.setDate(17, vencto); else pst.setNull(17, Types.DATE);
                    pst.setString(18, "1/1");              // parcela
                    pst.setDouble(19, valor);              // valor_original
                    pst.setString(20, "Migracao: " + stamp);                 // historico (longtext)
                    pst.setString(21, "DIVIDA: " + fmt(divida));             // obs (longtext)
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SicnetReceberStep] lkcliente=" + lkcli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber lkcliente=" + lkcli + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tabcr1: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String fmt(double v) {
        return String.format(java.util.Locale.US, "%.2f", v);
    }
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback SicnetReceberStep");
    }
}

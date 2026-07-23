package br.com.lcsistemas.syspdv.esystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * ESYSTEM (SQL Server dbo.titulo) → lc_sistemas.receber
 *
 * <p>SCRIPT.txt (linhas 322-372): saldo = round(total,2) − round(pago,2); só saldo &gt; 0
 * (resíduos 0,01/0,02 zerados). id_cliente via {@code cliente.numero_cartao = titulo.cdcliente}
 * (mapa em memória). n_documento←cdpedido, emissao←date(emissao)+hora, lancamento←date(emissao),
 * vencimento←date(vencimento), valor_original←saldo; id_pagamento=6, id_planocontas=29,
 * id_contamovimento=1, id_convenio=1, tipo='FD', status='CA', documento='00', parcela='1/1'.
 * Ignora títulos sem cliente mapeado.
 */
@SuppressWarnings("unchecked")
public class EsystemReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaCli = (Map<String, Integer>) ctx.get("mapaClienteEsystem");
        if (mapaCli == null) {
            LOG.warning("[EsystemReceberStep] mapaClienteEsystem ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(cdcliente AS VARCHAR(30)) AS cdcliente, CAST(cdpedido AS VARCHAR(30)) AS cdpedido, " +
                "total, pago, emissao, vencimento FROM dbo.titulo " +
                "WHERE (ISNULL(total,0) - ISNULL(pago,0)) > 0.02");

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
                String cdcli = s(rs.getString("cdcliente"));
                String cdped = s(rs.getString("cdpedido"));
                double total = clamp(rs.getDouble("total"));
                double pago  = clamp(rs.getDouble("pago"));
                double saldo = round2(total) - round2(pago);
                Date emissao = safeGetDate(rs, "emissao");
                Date vencto  = safeGetDate(rs, "vencimento");

                Integer idCli = mapaCli.get(cdcli);
                if (idCli == null) { ign++; continue; }
                if (saldo <= 0.02) { ign++; continue; }

                String emiStr = (emissao != null ? emissao.toString()
                    : new Date(System.currentTimeMillis()).toString());
                String emiDatetime = emiStr + " " + new Time(System.currentTimeMillis()).toString();

                try {
                    pst.setInt(1, idCli);
                    pst.setInt(2, ID_EMPRESA);
                    pst.setInt(3, ID_USUARIO);
                    pst.setInt(4, ID_COBRADOR);
                    pst.setInt(5, ID_VENDEDOR);
                    pst.setInt(6, ID_OPERADOR);
                    pst.setInt(7, ID_PAGAMENTO_REC);    // 6
                    pst.setInt(8, ID_PLANOCONTAS_REC);  // 29
                    pst.setInt(9, ID_CONTAMOV_REC);     // 1
                    pst.setInt(10, ID_CONVENIO);        // 1
                    pst.setString(11, "FD");
                    pst.setString(12, "CA");
                    pst.setString(13, "00");
                    pst.setString(14, fit(cdped, 15));  // n_documento ← cdpedido
                    pst.setString(15, emiStr);          // lancamento (date)
                    pst.setString(16, emiDatetime);     // emissao (datetime)
                    if (vencto != null) pst.setDate(17, vencto); else pst.setNull(17, Types.DATE);
                    pst.setString(18, "1/1");
                    pst.setDouble(19, clamp(saldo));    // valor_original ← saldo
                    pst.setString(20, "MIGRACAO AMAZON GERENCIADOR: " + stamp);
                    pst.setString(21, "");
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[EsystemReceberStep] cdcliente=" + cdcli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber cdcliente=" + cdcli + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo titulo: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static double round2(double v) { return Math.round(v * 100.0) / 100.0; }
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback EsystemReceberStep");
    }
}

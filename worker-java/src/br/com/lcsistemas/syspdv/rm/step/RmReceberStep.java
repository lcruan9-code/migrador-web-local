package br.com.lcsistemas.syspdv.rm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * RM SISTEMAS (SQL Server dbo.tab_receber) → lc_sistemas.receber
 *
 * <p>SCRIPT RM: source onde statusreceber='NÃO PAGO' e controleclientereceber resolve para
 * cliente (mapaClienteRm). id_operador/empresa/usuario/cobrador/vendedor/contamovimento/convenio=1,
 * id_pagamento=6, id_planocontas=30, tipo='FD', status='CA', documento='00',
 * n_documento=numerodocreceber, lancamento=date(dataemissao), emissao=date+hora,
 * vencimento=date(vencimento), parcela (regra de comprimento), valor_original=valordividareceber,
 * historico='MIGRACAO RM SISTEMAS: now()', obs=concat(VALOR ABERTO/PAGO/JUROS/TOTAL...).
 * Pula linha se id_cliente não resolver.
 *
 * <p><b>Nota:</b> id_planocontas=30 conforme SCRIPT RM (a constante padrão do worker é 29 —
 * sinalizado para confirmação). O filtro de status usa LIKE 'N%PAGO' + normalização em Java
 * para evitar problemas de acentuação do literal 'NÃO PAGO' no SQL Server.
 */
@SuppressWarnings("unchecked")
public class RmReceberStep extends StepBase {

    /** id_planocontas do RECEBER conforme SCRIPT RM (difere da constante padrão 29). */
    private static final int ID_PLANOCONTAS_REC_RM = 30;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaCli = (Map<String, Integer>) ctx.get("mapaClienteRm");
        if (mapaCli == null) {
            LOG.warning("[RmReceberStep] mapaClienteRm ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(controleclientereceber AS VARCHAR(30)) AS controlecli, " +
                "CAST(numerodocreceber AS VARCHAR(30)) AS numerodoc, statusreceber, " +
                "dataemissaoreceber, vencimentoreceber, CAST(parcelareceber AS VARCHAR(20)) AS parcela, " +
                "valordividareceber, valorreceber, totalpagoreceber, jurosreceber, valorapagarreceber " +
                "FROM dbo.tab_receber WHERE statusreceber LIKE 'N%PAGO'");

            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_operador, id_empresa, id_usuario, id_cobrador, id_vendedor, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
                "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, " +
                "valor_arec, valor_desconto, historico, obs) " +
                "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,?, ?,?,?,?, ?, " +
                "0.000, NULL, 0.000, 0.000, 0.000, 0.000, 0.000, ?, ?)");

            String stamp = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                if (!isNaoPago(rs.getString("statusreceber"))) { ign++; continue; }
                String controle = s(rs.getString("controlecli"));
                Integer idCli = mapaCli.get(controle);
                if (idCli == null) { ign++; continue; }

                String numeroDoc = s(rs.getString("numerodoc"));
                Date emissao = safeGetDate(rs, "dataemissaoreceber");
                Date vencto  = safeGetDate(rs, "vencimentoreceber");
                String parcelaRaw = s(rs.getString("parcela"));
                double valorDivida = clamp(numBR(rs, "valordividareceber"));
                double valor       = clamp(numBR(rs, "valorreceber"));
                double totalPago   = clamp(numBR(rs, "totalpagoreceber"));
                double juros       = clamp(numBR(rs, "jurosreceber"));
                double valorApagar = clamp(numBR(rs, "valorapagarreceber"));

                String emiStr = (emissao != null ? emissao.toString()
                    : new Date(System.currentTimeMillis()).toString());
                String emiDatetime = emiStr + " " + new Time(System.currentTimeMillis()).toString();
                String parcela = montarParcela(parcelaRaw);
                String obs = "VALOR ABERTO:  " + valor + "\nVALOR PAGO:  " + totalPago
                           + "\nJUROS:  " + juros + "\nTOTAL A PAGAR:  " + valorApagar;

                try {
                    pst.setInt(1, idCli);
                    pst.setInt(2, ID_OPERADOR);
                    pst.setInt(3, ID_EMPRESA);
                    pst.setInt(4, ID_USUARIO);
                    pst.setInt(5, ID_COBRADOR);
                    pst.setInt(6, ID_VENDEDOR);
                    pst.setInt(7, ID_PAGAMENTO_REC);          // 6
                    pst.setInt(8, ID_PLANOCONTAS_REC_RM);     // 30 (SCRIPT RM)
                    pst.setInt(9, ID_CONTAMOV_REC);           // 1
                    pst.setInt(10, ID_CONVENIO);              // 1
                    pst.setString(11, "FD");
                    pst.setString(12, "CA");
                    pst.setString(13, "00");
                    pst.setString(14, fit(numeroDoc, 15));
                    pst.setString(15, emiStr);                // lancamento (date)
                    pst.setString(16, emiDatetime);           // emissao (datetime)
                    if (vencto != null) pst.setDate(17, vencto); else pst.setNull(17, Types.DATE);
                    pst.setString(18, fit(parcela, 6));
                    pst.setDouble(19, valorDivida);           // valor_original
                    pst.setString(20, "MIGRACAO RM SISTEMAS: " + stamp);
                    pst.setString(21, obs);   // receber.obs é longtext — sem truncar (igual RmPagarStep)
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[RmReceberStep] controle=" + controle + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber controle=" + controle + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tab_receber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** parcela: len=1 → 'p/p'; len<=2 → '1/1'; senão o valor cru. */
    static String montarParcela(String raw) {
        String p = raw == null ? "" : raw.trim();
        if (p.length() == 1) return p + "/" + p;
        if (p.length() <= 2) return "1/1";
        return p;
    }

    /** true se o status normalizado (sem acento, upper) for "NAO PAGO". */
    static boolean isNaoPago(String status) {
        if (status == null) return false;
        String n = java.text.Normalizer.normalize(status.trim(), java.text.Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "").toUpperCase();
        return "NAO PAGO".equals(n);
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback RmReceberStep");
    }
}

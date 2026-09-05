package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * INTERAGE (Firebird TITULOR) → lc_sistemas.receber
 *
 * <p>"2 - SCRIPT MAIS COMPLETO.txt" (linhas 336-361): parcelas com {@code STTIT} 'E'
 * (em aberto) ou 'P' (parcial) viram um {@code receber} cada, ligadas por
 * {@code TITULOR.CODCLI = TABCLI.CODCLI} (mesmo código usado como {@code numero_cartao} no
 * {@link InterageClienteStep}). Cliente não encontrado → {@code id_cliente = 1} (consumidor
 * final padrão do schema — armadilha nº4 da skill: o .txt faz {@code UPDATE ... SET
 * id_cliente = 1 WHERE id_cliente IS NULL} antes do INSERT, nunca descarta a linha).
 * Defaults fixos do .txt: id_pagamento=6, id_planocontas=28 (literal do .txt — não é o 29
 * de {@code ID_PLANOCONTAS_REC}, mas bate com o gabarito), id_contamovimento=1,
 * id_convenio=0, tipo='FD', status='CA', documento='00', data_rec/juros_rec/multa_rec/
 * retencao_rec/valor_arec/valor_desconto=0 (parcela recém-migrada = sempre em aberto).
 */
public class InterageReceberStep extends StepBase {

    private static final int ID_PLANOCONTAS_INTERAGE = 28;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaCli = ctx.getMapaCliente();
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.warning("[InterageReceberStep] mapaCliente ausente/vazio — receber vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT r.CODTIT, r.DTEMITIT, r.DTVENTIT, r.PARCELA, r.VLABATIT, r.CODCLI, c.NOMCLI " +
                "FROM TITULOR r LEFT JOIN TABCLI c ON c.CODCLI = r.CODCLI " +
                "WHERE UPPER(TRIM(r.STTIT)) IN ('E', 'P')");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_usuario, id_cobrador, id_vendedor, id_operador, id_empresa, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, tipo, status, " +
                "documento, n_documento, lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, " +
                "valor_arec, valor_desconto, agencia, conta, conciliado, numero_cheque, " +
                "numero_boleto, historico, obs) " +
                "VALUES (?,1,1,1,1,1, 6," + ID_PLANOCONTAS_INTERAGE + ",1,0,'FD','CA', " +
                "        '00',?,?,?,?,?, " +
                "        ?,0.000,NULL,0.000,0.000,0.000, 0.000,0.000,'','','','', '',?,?)");

            while (rs.next()) {
                String codtit   = s(rs.getString("CODTIT"));
                Date   dtemitit = safeGetDate(rs, "DTEMITIT");
                Date   dtventit = safeGetDate(rs, "DTVENTIT");
                String parcela  = s(rs.getString("PARCELA"));
                double vlabatit = numBR(rs, "VLABATIT");
                int    codcli   = rs.getInt("CODCLI");
                String nomcli   = s(rs.getString("NOMCLI"));

                Integer idCliente = mapaCli.get(codcli);
                if (idCliente == null) idCliente = 1; // consumidor final padrão (.txt linha 354)

                String lancStr = dtemitit != null ? dtemitit.toString() : nowDate();
                String emissao = lancStr + " " + nowTime();
                String parcelaFmt = formatarParcela(parcela);
                String historico = "MIGRACAO INTERAGE: " + nowTs();
                String obs = "CLIENTE: " + nomcli;

                try {
                    int i = 1;
                    pst.setInt(i++, idCliente);
                    pst.setString(i++, fit(codtit, 15));      // n_documento
                    pst.setString(i++, lancStr);              // lancamento
                    pst.setString(i++, emissao);               // emissao
                    if (dtventit != null) pst.setDate(i++, dtventit); else pst.setNull(i++, Types.DATE);
                    pst.setString(i++, fit(parcelaFmt, 6));    // parcela
                    pst.setDouble(i++, vlabatit);              // valor_original
                    pst.setString(i++, historico);
                    pst.setString(i, obs);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[InterageReceberStep] codtit=" + codtit + " codcli=" + codcli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber codtit=" + codtit + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 1000 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TITULOR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** CONCAT(SUBSTRING_INDEX(trim(leading 0 from parcela),'/',1),'/',trim(leading 0 from SUBSTRING_INDEX(parcela,'/',-1))). */
    static String formatarParcela(String raw) {
        if (raw == null) return "1/1";
        String p = raw.trim();
        if (p.length() < 3 || p.indexOf('/') < 0) return "1/1";
        String semZeroTudo = p.replaceFirst("^0+", "");
        int idx = semZeroTudo.indexOf('/');
        if (idx < 0) return "1/1";
        String num = semZeroTudo.substring(0, idx);
        String denOrig = p.substring(p.lastIndexOf('/') + 1);
        String den = denOrig.replaceFirst("^0+", "");
        if (num.isEmpty()) num = "0";
        if (den.isEmpty()) den = "0";
        return num + "/" + den;
    }

    private static String nowTs()   { return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()); }
    private static String nowDate() { return new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date()); }
    private static String nowTime() { return new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date()); }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback InterageReceberStep");
    }
}

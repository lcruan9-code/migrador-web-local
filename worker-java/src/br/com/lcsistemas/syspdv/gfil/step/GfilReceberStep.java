package br.com.lcsistemas.syspdv.gfil.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * GFIL CONTASRECEBER (RESTANTE>0 e FILIAL=1) → lc_sistemas.receber.
 * CLIENTE → cliente.id via mapaClienteGfil; não mapeado é ignorado. Espelha o bloco
 * final de contas a receber do .txt (historico null, obs="MIGRACAO GFIL: <now>").
 */
@SuppressWarnings("unchecked")
public class GfilReceberStep extends GfilStepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaCli = (Map<Integer, Integer>) ctx.get("mapaClienteGfil");
        if (mapaCli == null) { LOG.warning("[GfilReceberStep] mapaClienteGfil ausente — receber vazio."); contarInseridos(ctx, 0); return; }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CLIENTE, EMISSAO, VENCIMENTO, PARCELA, QTDE_PARCELAS, RESTANTE FROM CONTASRECEBER " +
                "WHERE RESTANTE > 0 AND FILIAL = " + FILIAL_CONTAS);
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, " +
                "id_operador, id_pagamento, id_planocontas, id_contamovimento, id_convenio, tipo, status, documento, " +
                "n_documento, lancamento, emissao, vencimento, parcela, valor_original, " +
                "valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, " +
                "valor_arec, valor_desconto, historico, obs) " +
                "VALUES (?, 1, 1, 1, 1, 1, 6, 29, 1, 1, 'FD', 'CA', '00', '', ?, ?, ?, ?, ?, " +
                "0.000, NULL, 0.000, 0.000, 0.000, 0.000, 0.000, null, ?)");

            String hoje = new Date(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();
            String obs = "MIGRACAO GFIL: " + agora();

            while (rs.next()) {
                int cliCod = rs.getInt("CLIENTE");
                Integer idCli = mapaCli.get(cliCod);
                if (idCli == null) { ign++; continue; }

                Date dEmis = safeGetDate(rs, "EMISSAO");
                Date dVen  = safeGetDate(rs, "VENCIMENTO");
                int parcela = rs.getInt("PARCELA");
                int qtde = rs.getInt("QTDE_PARCELAS");
                double restante = clampD(rs.getDouble("RESTANTE"));
                String lancamento = dEmis != null ? dEmis.toString() : hoje;

                try {
                    pst.setInt(1, idCli);
                    pst.setString(2, lancamento);                       // lancamento
                    pst.setString(3, lancamento + " " + horaNow);       // emissao
                    if (dVen != null) pst.setDate(4, dVen); else pst.setNull(4, Types.DATE);
                    pst.setString(5, parcela + "/" + (qtde >= 1 ? qtde : 1)); // parcela
                    pst.setDouble(6, restante);                         // valor_original
                    pst.setString(7, obs);                              // obs
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    err++; guardarAmostraErro(ctx, "receber cli=" + cliCod + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CONTASRECEBER: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback GfilReceberStep");
    }
}

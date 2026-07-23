package br.com.lcsistemas.host_hotline.step;

import br.com.lcsistemas.host_hotline.core.MigracaoContext;
import br.com.lcsistemas.host_hotline.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * HOST-HOTLINE (MySQL host.contas_pagar WHERE situacao='ABERTO') -> lc_sistemas.pagar
 *
 * Le contas a pagar em aberto do host. Resolve id_fornecedor via mapaFornecedor
 * (preenchido pelo FornecedorStep: id_fornecedor_host -> id_fornecedor_lc).
 *
 * id_pagamento=1, id_planocontas=38, id_contamovimento=1.
 * Registros sem fornecedor mapeado sao ignorados.
 */
public class PagarStep extends StepBase {

    @Override
    public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<Integer, Integer> mapaFornecedor = ctx.getMapaFornecedor();

        int ins = 0, err = 0, ign = 0;
        PreparedStatement pst = null;
        Statement stFb = null;
        ResultSet rs = null;

        try {
            stFb = fb.createStatement();
            rs   = stFb.executeQuery(
                "SELECT id_fornecedor, numero_documento, dt_conta, dt_venc, " +
                "vlr_conta, vlr_quitacao, historico " +
                "FROM CONTAS_PAGAR " +
                "WHERE situacao = 'ABERTO'");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.pagar(" +
                "id_usuario,id_empresa,id_pagamento,id_planocontas," +
                "id_fornecedor,id_contamovimento," +
                "tipo,status,documento,numero_nf,lancamento,emissao,vencimento,parcela," +
                "valor_original,valor,valor_desc,valor_pag,data_pag," +
                "juros_pag,multa_pag,multa,juros," +
                "agencia,conta,conciliado,numero_cheque,numero_boleto," +
                "historico,valor_arec,obs) " +
                "VALUES (1,1,1,38,?,1,'FP','CA',?,''," +
                "?,?,?,?," +
                "?,?,0,0,NULL," +
                "0,0,0,0," +
                "'','',NULL,'',''," +
                "?,0,'')");

            while (rs.next()) {
                int    idFornHost  = rs.getInt(1);
                String numDoc      = rs.getString(2);
                Date   dtConta     = safeGetDate(rs, 3);
                Date   dtVenc      = safeGetDate(rs, 4);
                double vlrConta    = rs.getDouble(5);
                double vlrQuitacao = rs.getDouble(6);
                String historico   = rs.getString(7);

                Integer idFornLc = mapaFornecedor.get(idFornHost);
                if (idFornLc == null) { ign++; continue; }

                double valorOriginal = vlrConta - vlrQuitacao;
                if (valorOriginal < 0) valorOriginal = 0;

                String documento = (numDoc != null && numDoc.trim().length() >= 1)
                                 ? numDoc.trim() : "00";

                Timestamp emissao = (dtConta != null)
                                  ? new Timestamp(dtConta.getTime())
                                  : new Timestamp(System.currentTimeMillis());

                String hist = "MIGRAÇÃO HOST\n" + (historico != null ? historico : "");

                try {
                    pst.setInt(1, idFornLc);
                    pst.setString(2, documento);
                    if (dtConta != null) pst.setDate(3, dtConta); else pst.setNull(3, Types.DATE);
                    pst.setTimestamp(4, emissao);
                    if (dtVenc != null) pst.setDate(5, dtVenc); else pst.setNull(5, Types.DATE);
                    pst.setString(6, "1/1");
                    pst.setDouble(7, valorOriginal);
                    pst.setDouble(8, valorOriginal);
                    pst.setString(9, hist);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[PagarStep] Erro id_fornecedor=" + idFornHost + ": " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo contas_pagar do host: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback PagarStep");
    }
}

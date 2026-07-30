package br.com.lcsistemas.syspdv.resulth.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * RESULTH DOCUPAG (SITUACAO IN '1','3') → lc_sistemas.pagar. Espelha o bloco PAGAR do .txt.
 * FK id_fornecedor via {@code mapaFornResulth} (CODFORNEC → id); títulos sem fornecedor resolvido
 * são ignorados (o .txt filtra {@code id_fornecedor is not null}).
 * valor_original = valor = VALORDOCTO - (VALORPAGO + VALORDESC). id_pagamento=46, id_planocontas=108.
 */
public class ResulthPagarStep extends ResulthStepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");

        Object m = ctx.get("mapaFornResulth");
        Map<String, Integer> mapaForn = (m instanceof Map) ? (Map<String, Integer>) m : new HashMap<>();
        String hoje = new Date(System.currentTimeMillis()).toString();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODFORNEC, CODDOCTO, DT_EMISSAO, DT_VENCIMENTO, VALORDOCTO, VALORPAGO, VALORDESC, " +
                "HISTORICO FROM DOCUPAG WHERE SITUACAO IN ('1', '3')");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, " +
                "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, vencimento, competencia, " +
                "parcela, valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, multa, juros, " +
                "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, valor_arec, obs) " +
                "VALUES (?,1,1,46,108,1,'FP','CA','00','',?,?,?,null,'1/1',?,?,0,0,null,0,0,0,0,'','','','','',?,0,?)");

            while (rs.next()) {
                String codfornec = sCol(rs, "CODFORNEC");
                Integer idForn = mapaForn.get(codfornec);
                if (idForn == null) { ign++; continue; }

                Date emissao = safeGetDate(rs, "DT_EMISSAO");
                Date vencimento = safeGetDate(rs, "DT_VENCIMENTO");
                double valorOrig = clampD(rs.getDouble("VALORDOCTO"))
                    - (clampD(rs.getDouble("VALORPAGO")) + clampD(rs.getDouble("VALORDESC")));

                String obs = "DOC: " + sCol(rs, "CODDOCTO") + "\nHIST: " + sCol(rs, "HISTORICO");
                Timestamp lanc = emissao != null ? new Timestamp(emissao.getTime())
                                                  : new Timestamp(System.currentTimeMillis());
                try {
                    pst.setInt(1, idForn);
                    pst.setDate(2, emissao);              // lancamento
                    pst.setTimestamp(3, lanc);            // emissao
                    pst.setDate(4, vencimento);           // vencimento
                    pst.setDouble(5, valorOrig);          // valor_original
                    pst.setDouble(6, valorOrig);          // valor
                    pst.setString(7, "migracao: " + hoje);// historico
                    pst.setString(8, obs);                // obs
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    err++;
                    guardarAmostraErro(ctx, "pagar fornec=" + codfornec + " doc=" + sCol(rs, "CODDOCTO") + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo DOCUPAG: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback PagarStep");
    }
}

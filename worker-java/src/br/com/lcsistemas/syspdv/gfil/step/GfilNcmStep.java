package br.com.lcsistemas.syspdv.gfil.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * GFIL PRODUTOS.NCM (distinct, padronizado a 8 dígitos) → lc_sistemas.ncm.
 * Espelha o bloco NCM do .txt (CORRECAO de padding + insert dos NCM de 8 dígitos).
 */
public class GfilNcmStep extends GfilStepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        Set<String> ncms = new LinkedHashSet<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT NCM FROM PRODUTOS");
            while (rs.next()) {
                String n = padNcm(sCol(rs, "NCM"));
                if (n.length() == 8 && numVal(n) > 0) ncms.add(n);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.NCM: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, aliquota_internacional, " +
                "aliquota_estadual, aliquota_municipal, vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', '', 0, 0, 0, 0, null, null, '', '', 1)");
            for (String n : ncms) {
                try { pst.setString(1, n); pst.executeUpdate(); ins++; }
                catch (SQLException e) { err++; guardarAmostraErro(ctx, "ncm " + n + " → " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo ncm: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback NcmStep");
    }
}

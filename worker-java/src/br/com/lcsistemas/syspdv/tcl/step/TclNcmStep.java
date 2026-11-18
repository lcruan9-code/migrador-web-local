package br.com.lcsistemas.syspdv.tcl.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * TCL ERP ({@code tclerp.ncm}) → {@code lc_sistemas.ncm}.
 *
 * <p>A tabela da origem tem 10.028 NCMs (a tabela federal inteira), mas só interessa o que
 * algum produto usa — o script do setor já fazia esse recorte e ele se mantém: despejar 10 mil
 * NCMs no LC não ajuda ninguém e ainda atrasa o import do {@code .sql}.
 *
 * <p>O mapa sai por <b>id da origem</b> ({@code produto.ID_NCM}).
 */
public class TclNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = 2", "reset AI ncm");

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        Map<String, Integer> porCodigo = new HashMap<String, Integer>();
        int ins = 0, ign = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT n.ID, n.CODIGO FROM tclerp.ncm n "
                + "WHERE EXISTS (SELECT 1 FROM tclerp.produto p WHERE p.ID_NCM = n.ID) "
                + "ORDER BY n.ID");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                + "VALUES (?,'','',0,0,0,0,NULL,NULL,'','','1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int    id     = rs.getInt("ID");
                String codigo = fit(rs.getString("CODIGO"), 10).trim();
                if (codigo.isEmpty() || "0".equals(codigo)) { ign++; continue; }

                Integer jaTem = porCodigo.get(codigo);
                if (jaTem != null) { mapa.put(id, jaTem); ign++; continue; }

                pst.setString(1, codigo);
                pst.executeUpdate();
                ResultSet gk = pst.getGeneratedKeys();
                if (gk.next()) { int novo = gk.getInt(1); mapa.put(id, novo); porCodigo.put(codigo, novo); }
                close(gk);
                ins++;
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaNcmTcl", mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1",
            "rollback TclNcmStep");
    }
}

package br.com.lcsistemas.syspdv.sigecomplus.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SIGECOM PLUS ({@code produto.ncm} ou {@code pdvproduto.ncm}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>SCRIPT: o NCM vem com ponto e espaço; a limpeza está em {@link SgUtil#ncm(String)}.
 */
public class SgNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = 2", "reset AI ncm");

        String tabela = SgEsquema.ehPdv(ctx, pg) ? "pdvproduto" : "produto";
        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT DISTINCT ncm FROM " + tabela);

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', '', 0.000, 0.000, 0.000, 0.000, NULL, NULL, '', '', 1)");

            Set<String> vistos = new HashSet<String>();
            while (rs.next()) {
                String ncm = SgUtil.ncm(rs.getString(1));
                if (ncm.isEmpty() || !vistos.add(ncm)) continue;
                try {
                    pst.setString(1, ncm);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "ncm " + ncm + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + tabela + ".ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaNcm(carregarMapa(my));
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private Map<String, Integer> carregarMapa(Connection my) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rs.next()) {
                String c = SgUtil.txt(rs.getString(2));
                if (!c.isEmpty() && !mapa.containsKey(c)) mapa.put(c, Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback ncm");
    }
}

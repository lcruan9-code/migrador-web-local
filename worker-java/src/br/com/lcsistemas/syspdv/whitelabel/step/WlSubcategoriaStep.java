package br.com.lcsistemas.syspdv.whitelabel.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.whitelabel.EsquemaWhitelabel;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * C000018 (SUBGRUPO) → lc_sistemas.subcategoria.
 *
 * <p>Todas entram com {@code id_categoria = 1}, como no script legado: na origem o subgrupo é
 * uma lista plana, sem vínculo com o grupo, então qualquer hierarquia que inventássemos aqui
 * seria adivinhação. O vínculo real do produto continua correto — ele aponta para a categoria
 * e para a subcategoria separadamente.
 */
public class WlSubcategoriaStep extends WlStepBase {

    private static final int ID_CATEGORIA_PADRAO = 1;

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        EsquemaWhitelabel esq = esquema(ctx);

        if (!esq.temTabela(EsquemaWhitelabel.T_SUBGRUPO)) {
            LOG.warning("[Whitelabel] C000018 (SUBGRUPO) não existe nesta base — subcategoria não migrada.");
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");

        String sel = EsquemaWhitelabel.lista(
            esq.texto(EsquemaWhitelabel.T_SUBGRUPO, "nome_subgrupo", "subgrupo", "nome", "descricao"));

        Set<String> nomes = new LinkedHashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT " + sel + " FROM " + esq.tabela(EsquemaWhitelabel.T_SUBGRUPO));
            while (rs.next()) {
                String d = sCol(rs, "nome_subgrupo").toUpperCase();
                if (d.length() >= 1 && !d.equals("GERAL") && !d.equals("PADRAO")) nomes.add(d);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000018 (SUBGRUPO): " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) " +
                "VALUES (?, ?, ?, 1)");
            String agora = agora();
            for (String n : nomes) {
                try {
                    pst.setInt(1, ID_CATEGORIA_PADRAO);
                    pst.setString(2, fit(n, 45));
                    pst.setString(3, agora);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    err++; guardarAmostraErro(ctx, "subcategoria " + n + " → " + e.getMessage());
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo subcategoria: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "rollback SubcategoriaStep");
    }
}

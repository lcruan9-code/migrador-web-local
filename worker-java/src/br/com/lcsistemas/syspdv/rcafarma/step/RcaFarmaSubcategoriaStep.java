package br.com.lcsistemas.syspdv.rcafarma.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * RCA FARMA {@code dbo.ProdutoSubGrupo} -> {@code lc_sistemas.subcategoria}.
 *
 * <p>MEDIDO: 2 subgrupos, "GERAL" e "VELA" — os mesmos nomes dos grupos. Genericos sao
 * descartados pela mesma razao do {@link RcaFarmaCategoriaStep}.
 *
 * <p><b>Regra contraintuitiva:</b> {@code subcategoria.id_categoria} e' NOT NULL, mas
 * {@code ProdutoSubGrupo} da origem <b>nao aponta para grupo nenhum</b> — as duas hierarquias
 * sao independentes. Por isso a subcategoria e' ligada a' categoria de <b>mesmo nome</b>
 * quando existe uma, e a' categoria padrao (1) quando nao existe. Nao ha' outro caminho na
 * origem; inventar um seria pior.
 */
public class RcaFarmaSubcategoriaStep extends StepBase {

    private static final int SUBCATEGORIA_FIXAS = 1;
    private static final int CATEGORIA_PADRAO   = 1;
    static final String CHAVE_MAPA = "mapaSubcategoriaRcaFarma";

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > " + SUBCATEGORIA_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = " + (SUBCATEGORIA_FIXAS + 1),
                   "reset AI subcategoria");

        Map<String, Integer> categoriaPorNome = carregarCategoriasPorNome(my);
        Map<String, Integer> mapa = new HashMap<String, Integer>();

        int ins = 0, err = 0, descartados = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT idSubGrupo, Descricao FROM " + RcaUtil.SCHEMA
                + ".ProdutoSubGrupo ORDER BY Descricao");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) "
                + "VALUES (?, ?, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String id   = RcaUtil.txt(rs.getString("idSubGrupo"));
                String nome = RcaUtil.txt(rs.getString("Descricao")).toUpperCase();
                if (id.isEmpty() || nome.isEmpty() || RcaFarmaCategoriaStep.generico(nome)) {
                    descartados++; continue;
                }
                Integer idCat = categoriaPorNome.get(nome);
                try {
                    pst.setInt(1, idCat != null ? idCat.intValue() : CATEGORIA_PADRAO);
                    pst.setString(2, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "subcategoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.ProdutoSubGrupo: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[RcaFarmaSubcategoriaStep] " + ins + " subcategorias criadas, "
            + descartados + " generica(s) descartada(s).");
        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, descartados);
        contarErros(ctx, err);
    }

    private Map<String, Integer> carregarCategoriasPorNome(Connection my) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, nome FROM lc_sistemas.categoria ORDER BY id");
            while (rs.next()) {
                String nome = RcaUtil.txt(rs.getString(2)).toUpperCase();
                if (!nome.isEmpty() && !mapa.containsKey(nome)) {
                    mapa.put(nome, Integer.valueOf(rs.getInt(1)));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[RcaFarmaSubcategoriaStep] lendo categoria: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.subcategoria WHERE id > " + SUBCATEGORIA_FIXAS,
            "rollback RcaFarmaSubcategoriaStep");
    }
}

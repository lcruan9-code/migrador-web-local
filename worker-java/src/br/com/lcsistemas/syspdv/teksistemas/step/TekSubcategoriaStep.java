package br.com.lcsistemas.syspdv.teksistemas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * TEK Sistemas ({@code SUBCLASSE}) &rarr; {@code lc_sistemas.subcategoria}.
 *
 * <p>Não cabe no {@link TekCadastroStep} porque {@code subcategoria.id_categoria} é NOT NULL:
 * a linha precisa da categoria-mãe, que vem do mapa do {@link TekCategoriaStep}.
 *
 * <p><b>Na base de referência a {@code SUBCLASSE} está vazia</b> e o
 * {@code PRODUTO.FRK_SUBCLASSE} é 0 nos 13.872 produtos — a farmácia não usa o segundo nível.
 * O step existe porque a estrutura existe: numa base classificada ele traz tudo sem alteração.
 * Subclasse órfã (sem classe que case) cai na categoria 1, que o LC já traz.
 */
public class TekSubcategoriaStep extends StepBase {

    /** Subcategorias que o LC já traz na instalação. */
    private static final int SUBCATEGORIA_FIXAS = 1;
    /** A categoria do LC que recebe a subclasse sem mãe. */
    private static final int CATEGORIA_PADRAO = 1;

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > " + SUBCATEGORIA_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = "
                 + (SUBCATEGORIA_FIXAS + 1), "reset AI subcategoria");

        Map<String, Integer> categorias = mapaCategoria(ctx);
        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, "
                + "ativo) VALUES (?, ?, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT PRK, DESCRICAO, FRK_CLASSE FROM SUBCLASSE ORDER BY DESCRICAO");

            while (rs.next()) {
                String chave = TekUtil.txt(rs, "PRK");
                String nome = TekUtil.upper(rs, "DESCRICAO");
                if (chave.isEmpty() || nome.isEmpty()) { ign++; continue; }

                Integer idCategoria = categorias.get(TekUtil.txt(rs, "FRK_CLASSE"));
                if (idCategoria == null) idCategoria = Integer.valueOf(CATEGORIA_PADRAO);

                try {
                    pst.setInt(1, idCategoria.intValue());
                    pst.setString(2, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(chave, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[TekSubcategoriaStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "subcategoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro gravando subcategoria: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(TekUtil.MAPA_SUBCATEGORIA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaCategoria(MigracaoContext ctx) {
        Object o = ctx.get(TekUtil.MAPA_CATEGORIA);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.subcategoria WHERE id > " + SUBCATEGORIA_FIXAS,
            "rollback subcategoria");
    }
}

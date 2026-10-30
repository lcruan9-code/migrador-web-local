package br.com.lcsistemas.syspdv.i9amazon.step;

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
 * I9 ({@code cad_subcategoria}) → {@code lc_sistemas.subcategoria}.
 *
 * <p>Fora as que são lixo de cadastro ({@code 1}, {@code 9999}, {@code 0}), como o script
 * do setor já fazia.
 *
 * <p><b>A subcategoria fica na categoria certa.</b> O script punha todas na categoria 1,
 * mas {@code cad_subcategoria} tem {@code id_categoria} com chave estrangeira declarada
 * para {@code cad_categoria} — dá para respeitar a hierarquia da origem. Só cai na
 * categoria 1 quem tiver pai que não virou categoria (as "do sistema") ou nenhum pai.
 */
public class I9SubcategoriaStep extends StepBase {

    /** Linhas fixas do LC na tabela subcategoria (contrato, seção 2). */
    private static final int FIXAS = 1;

    /** A categoria de fábrica do LC, usada quando o pai não veio. */
    private static final int CATEGORIA_PADRAO = 1;

    /** Chave do mapa {@code cad_subcategoria.id → subcategoria.id}. */
    static final String MAPA = "mapaSubcategoriaI9";

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        Connection origem = ctx.getOrigemConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI subcategoria");

        Map<Integer, Integer> mapaCategoria = mapaInt(ctx, I9CategoriaStep.MAPA);
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0, deSistema = 0, semPai = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT id, nome, id_categoria FROM "
                               + I9Produtos.TABELA_SUBCAT + " ORDER BY id");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, "
              + "datahora_alteracao, ativo) VALUES (?, ?, CURRENT_TIMESTAMP, 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer id  = toIntOrNull(rs.getString("id"));
                String nome = I9Util.s(rs.getString("nome")).toUpperCase();
                if (id == null || nome.isEmpty()) { ign++; continue; }
                if (I9Util.ehSubcategoriaDeSistema(nome)) { deSistema++; ign++; continue; }

                Integer pai = toIntOrNull(rs.getString("id_categoria"));
                Integer idCategoria = pai == null ? null : mapaCategoria.get(pai);
                if (idCategoria == null) { idCategoria = Integer.valueOf(CATEGORIA_PADRAO); semPai++; }

                try {
                    pst.setInt(1, idCategoria.intValue());
                    pst.setString(2, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] subcategoria=" + id + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "subcategoria=" + id + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo " + I9Produtos.TABELA_SUBCAT + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        LOG.info("[" + getNome() + "] subcategorias=" + ins + " | do sistema (fora)=" + deSistema
               + " na categoria padrao=" + semPai);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @SuppressWarnings("unchecked")
    static Map<Integer, Integer> mapaInt(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<Integer, Integer>) o : new HashMap<Integer, Integer>();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > " + FIXAS,
                   "rollback I9SubcategoriaStep");
    }
}

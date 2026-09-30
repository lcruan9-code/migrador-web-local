package br.com.lcsistemas.syspdv.syson.step;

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
 * SYSON ({@code cadproduto.Subgrupo}) &rarr; {@code lc_sistemas.subcategoria}.
 *
 * <p>Texto dentro do produto, sem tabela própria e sem ligação com a categoria — por isso todas
 * entram sob a categoria 1, como no script. Na base de referência o campo só tem {@code PADRAO}
 * e nulo, então nada é criado; o step existe para as bases que usam o campo.
 *
 * <p>Deixa {@code ctx["mapaSubcategoriaSyson"]} (nome em maiúsculas → subcategoria.id).
 */
public class SysonSubcategoriaStep extends StepBase {

    private static final int SUBCATEGORIAS_FIXAS = 1;
    private static final int ID_CATEGORIA_PADRAO = 1;

    public static final String CHAVE_MAPA = "mapaSubcategoriaSyson";

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > " + SUBCATEGORIAS_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = "
                   + (SUBCATEGORIAS_FIXAS + 1), "reset AI subcategoria");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT DISTINCT Subgrupo FROM cadproduto");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, "
                + "ativo) VALUES (" + ID_CATEGORIA_PADRAO + ", ?, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = SysonUtil.txt(rs.getString(1));
                if (SysonUtil.generico(nome)) { ign++; continue; }
                String chave = SysonUtil.upper(nome);
                if (mapa.containsKey(chave)) continue;
                try {
                    pst.setString(1, fit(nome, 100));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(chave, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "subcategoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadproduto.Subgrupo: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.subcategoria WHERE id > " + SUBCATEGORIAS_FIXAS,
            "rollback subcategoria");
    }
}

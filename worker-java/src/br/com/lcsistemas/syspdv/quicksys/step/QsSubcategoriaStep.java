package br.com.lcsistemas.syspdv.quicksys.step;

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
 * QUICKSYS ({@code safcve}) &rarr; {@code lc_sistemas.subcategoria}.
 *
 * <p>SCRIPT: mesmo filtro da categoria, e todas as subcategorias entram sob a categoria 1 —
 * a origem não liga subgrupo a grupo, os dois são escolhidos soltos no produto
 * ({@code CODGPR} e {@code CODCVE}).
 *
 * <p>Deixa {@code ctx["mapaSubcategoriaQs"]} ({@code CODCVE → subcategoria.id}).
 */
public class QsSubcategoriaStep extends StepBase {

    public static final String CHAVE_MAPA = "mapaSubcategoriaQs";

    private static final int CATEGORIA_PADRAO = 1;

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = 2",
                   "reset AI subcategoria");

        Map<String, Integer> porNome = new HashMap<String, Integer>();
        Map<String, Integer> porCodigo = new HashMap<String, Integer>();

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT CODCVE, DESCVE FROM safcve");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) "
                + "VALUES (" + CATEGORIA_PADRAO + ", ?, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = QsUtil.txt(rs.getString("CODCVE"));
                String nome   = QsUtil.txt(rs.getString("DESCVE"));
                if (codigo.isEmpty() || nome.isEmpty()) { ign++; continue; }
                if (QsUtil.GENERICOS.contains(nome.toUpperCase())) { ign++; continue; }

                String chave = nome.toUpperCase();
                Integer id = porNome.get(chave);
                if (id == null) {
                    try {
                        pst.setString(1, fit(nome, 45));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) id = Integer.valueOf(gk.getInt(1));
                        close(gk);
                        if (id != null) porNome.put(chave, id);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "subcategoria " + nome + " -> " + e.getMessage());
                        err++;
                        continue;
                    }
                }
                if (id != null) porCodigo.put(codigo, id);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo safcve: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porCodigo);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1",
                   "rollback subcategoria");
    }
}

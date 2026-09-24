package br.com.lcsistemas.syspdv.ecocentauro.step;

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
 * ECO CENTAURO ({@code TESTSUBGRUPO}) → {@code lc_sistemas.subcategoria}.
 *
 * <p>SCRIPT: {@code insert into lc_sistemas.subcategoria(id_categoria, nome, ...) select 1,
 * descricao from testsubgrupo where descricao &lt;&gt; '' and empresa = 1} — todas penduradas
 * na categoria 1, e o produto casa pelo <b>GRUPO</b> ({@code testsubgrupo.grupo =
 * testproduto.grupo}), não pelo subgrupo: é o que o script faz.
 */
public class EcoSubcategoriaStep extends StepBase {

    /** SCRIPT: {@code select 1, descricao, ...} — categoria padrão do LC. */
    private static final int ID_CATEGORIA_PADRAO = 1;

    public static final String CHAVE_MAPA = "mapaSubcategoriaEco";

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = 2", "reset AI subcategoria");

        Map<String, Integer> porNome  = new HashMap<String, Integer>();
        Map<String, Integer> porGrupo = new HashMap<String, Integer>();

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT GRUPO, DESCRICAO FROM TESTSUBGRUPO WHERE EMPRESA = "
                + EcoUtil.EMPRESA_ORIGEM);

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) "
                + "VALUES (" + ID_CATEGORIA_PADRAO + ", ?, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String grupo = EcoUtil.txt(rs.getString(1));
                String nome  = EcoUtil.txt(rs.getString(2));
                if (grupo.isEmpty() || nome.isEmpty()) continue;

                String nomeChave = nome.toUpperCase();
                Integer id = porNome.get(nomeChave);
                if (id == null) {
                    try {
                        pst.setString(1, fit(nome, 45));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) id = Integer.valueOf(gk.getInt(1));
                        close(gk);
                        if (id != null) porNome.put(nomeChave, id);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "subcategoria " + nome + " -> " + e.getMessage());
                        err++;
                        continue;
                    }
                }
                // Um grupo pode ter vários subgrupos; o script casa pelo grupo, então vale o primeiro.
                if (id != null && !porGrupo.containsKey(grupo)) porGrupo.put(grupo, id);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TESTSUBGRUPO: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porGrupo);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1",
                   "rollback subcategoria");
    }
}

package br.com.lcsistemas.syspdv.farmax.step;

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
 * FARMAX ({@code GRUPOS}) → {@code lc_sistemas.subcategoria}.
 *
 * <p>SCRIPT: {@code insert into lc_sistemas.subcategoria(id_categoria, nome,
 * datahora_alteracao, ativo) select 1, descricao, now(), 1 from farmax.grupos ...} — todas as
 * subcategorias entram penduradas na categoria 1 (a padrão do LC), porque na origem grupo e
 * classe são cadastros independentes: um grupo não pertence a uma classe.
 */
public class FarmaxSubcategoriaStep extends StepBase {

    private static final String[] IGNORADOS = { "PADRAO", "GERAL", "DIVERSOS" };

    /** SCRIPT: {@code select 1, descricao, ...} — categoria padrão do LC. */
    private static final int ID_CATEGORIA_PADRAO = 1;

    public static final String CHAVE_MAPA = "mapaSubcategoriaFarmax";

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = 2", "reset AI subcategoria");

        Map<String, Integer> porNome = new HashMap<String, Integer>();
        Map<Integer, Integer> porCodigo = new HashMap<Integer, Integer>();

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CD_GRUPO, DESCRICAO FROM GRUPOS");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) "
                + "VALUES (" + ID_CATEGORIA_PADRAO + ", ?, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer codigo = FarmaxUtil.codigoInt(rs.getString(1));
                String nome = FarmaxUtil.txt(rs.getString(2));
                if (codigo == null || nome.isEmpty() || ignorado(nome)) continue;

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
            throw new MigracaoException(getNome(), "Erro lendo GRUPOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porCodigo);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static boolean ignorado(String nome) {
        for (String i : IGNORADOS) if (i.equalsIgnoreCase(nome)) return true;
        return false;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1",
                   "rollback subcategoria");
    }
}

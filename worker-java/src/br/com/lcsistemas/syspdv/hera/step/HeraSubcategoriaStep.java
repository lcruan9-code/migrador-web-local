package br.com.lcsistemas.syspdv.hera.step;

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
 * HERA ({@code subgrupos}) &rarr; {@code lc_sistemas.subcategoria}.
 *
 * <p>SCRIPT: todas entram sob a categoria 1. É o que dá para fazer — o {@code subgrupos} do
 * HERA é uma lista solta, sem coluna que diga a qual grupo cada subgrupo pertence.
 *
 * <p>Na base de referência o cliente só tem o subgrupo {@code PADRAO}, que é genérico e fica
 * de fora: o step termina com 0 inseridos, e isso não é erro.
 */
public class HeraSubcategoriaStep extends StepBase {

    private static final int SUBCATEGORIA_FIXAS = 1;
    /** Toda subcategoria nasce sob a categoria 1 — a origem não diz a qual grupo pertence. */
    private static final int CATEGORIA_PADRAO = 1;
    static final String CHAVE_MAPA = "mapaSubcategoriaHera";

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > " + SUBCATEGORIA_FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = "
                   + (SUBCATEGORIA_FIXAS + 1), "reset AI subcategoria");

        Map<Integer, Integer> porSubgrupo = new HashMap<Integer, Integer>();
        Map<String, Integer> porNome = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT id, nome FROM " + HeraUtil.SCHEMA + ".subgrupos");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) "
                + "VALUES (" + CATEGORIA_PADRAO + ", ?, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int idSub = rs.getInt("id");
                String nome = HeraUtil.txt(rs.getString("nome"));
                if (nome.isEmpty() || HeraUtil.generico(nome)) { ign++; continue; }

                Integer jaTem = porNome.get(nome.toUpperCase());
                if (jaTem != null) { porSubgrupo.put(Integer.valueOf(idSub), jaTem); continue; }
                try {
                    pst.setString(1, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        Integer id = Integer.valueOf(gk.getInt(1));
                        porNome.put(nome.toUpperCase(), id);
                        porSubgrupo.put(Integer.valueOf(idSub), id);
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "subcategoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo subgrupos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porSubgrupo);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.subcategoria WHERE id > " + SUBCATEGORIA_FIXAS,
            "rollback subcategoria");
    }
}

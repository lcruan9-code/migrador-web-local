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
 * SYSON ({@code cadproduto.marca}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>Marca é texto no produto. Na base de referência são 431 valores distintos, dos quais os
 * mais frequentes são o preenchimento automático do PDV ({@code PADRAO}, vazio,
 * {@code NÃO INFORMADO}) — esses ficam de fora.
 *
 * <p>Deixa {@code ctx["mapaFabricanteSyson"]} (marca em maiúsculas → fabricante.id).
 */
public class SysonFabricanteStep extends StepBase {

    private static final int FABRICANTES_FIXOS = 1;

    public static final String CHAVE_MAPA = "mapaFabricanteSyson";

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > " + FABRICANTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = " + (FABRICANTES_FIXOS + 1),
                   "reset AI fabricante");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT DISTINCT marca FROM cadproduto");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                + "VALUES (?, NOW(), 1)", Statement.RETURN_GENERATED_KEYS);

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
                    guardarAmostraErro(ctx, "fabricante " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadproduto.marca: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fabricante WHERE id > " + FABRICANTES_FIXOS,
            "rollback fabricante");
    }
}

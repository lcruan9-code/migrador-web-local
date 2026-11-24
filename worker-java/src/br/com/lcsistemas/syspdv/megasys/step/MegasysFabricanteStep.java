package br.com.lcsistemas.syspdv.megasys.step;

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
 * MEGASYS ({@code MARCA}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>No MEGASYS a marca é o fabricante: são 87 na base de referência, e
 * {@code PRODUTOS.PRO_MARCA} aponta para {@code MAR_CODIGO} — NULL ou 0 em 3.180 dos 10.825
 * produtos, que entram sem fabricante.
 *
 * <p>Deixa {@code ctx["mapaFabricanteMegasys"]} ({@code MAR_CODIGO → fabricante.id}).
 */
public class MegasysFabricanteStep extends StepBase {

    private static final int FABRICANTES_FIXOS = 1;

    public static final String CHAVE_MAPA = MegasysUtil.MAPA_FABRICANTE;

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > " + FABRICANTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = " + (FABRICANTES_FIXOS + 1),
                   "reset AI fabricante");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT MAR_CODIGO, MAR_DESCRI FROM MARCA");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                + "VALUES (?, NOW(), '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = MegasysUtil.txt(rs, "MAR_DESCRI");
                String codigo = MegasysUtil.txt(rs, "MAR_CODIGO");
                if (MegasysUtil.generico(nome)) { ign++; continue; }
                try {
                    pst.setString(1, fit(nome, 150));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "fabricante " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo MARCA: " + e.getMessage(), e);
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

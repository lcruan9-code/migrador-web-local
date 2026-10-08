package br.com.lcsistemas.syspdv.gestaoloja.step;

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
 * GESTÃO LOJA / GC ({@code marca}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>A {@code MARCA PADRAO} que o GC cria na instalação fica de fora — o LC já tem o
 * fabricante 1. No banco de referência sobra uma marca de verdade.
 *
 * <p>Deixa {@code ctx["mapaMarcaGc"]} (cod_marc &rarr; fabricante.id).
 */
public class GcMarcaStep extends StepBase {

    private static final int FABRICANTE_FIXOS = 1;
    static final String CHAVE_MAPA = "mapaMarcaGc";

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > " + FABRICANTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = "
                   + (FABRICANTE_FIXOS + 1), "reset AI fabricante");

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT cod_marc, nom_marc FROM " + GcUtil.SCHEMA + ".marca");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                + "VALUES (?, NOW(), 1)", Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("cod_marc");
                String nome = GcUtil.txt(rs.getString("nom_marc"));
                if (GcUtil.generico(nome)) { ign++; continue; }
                try {
                    pst.setString(1, fit(nome, 80));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(Integer.valueOf(cod), Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "fabricante " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo marca: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fabricante WHERE id > " + FABRICANTE_FIXOS,
            "rollback fabricante");
    }
}

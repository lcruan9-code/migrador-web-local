package br.com.lcsistemas.syspdv.hardclub.step;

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
 * HARDCLUB {@code cadprod.DES_FABRICANTE} (texto livre) → {@code lc_sistemas.fabricante}.
 *
 * <p>Não há tabela de fabricante na origem: o nome é digitado no produto. 2.167 valores
 * distintos; {@code "A Verificar"} (487) e {@code "A"} (330) são marcadores de "não sei" e
 * não viram fabricante (ver {@link HcUtil#fabricante}). A chave do mapa é o nome
 * normalizado (sem acento/maiúsculo), para "Ems" e "EMS" não virarem dois.
 */
public class HardclubFabricanteStep extends StepBase {

    private static final int FABRICANTE_FIXOS = 1;
    static final String CHAVE_MAPA = "mapaFabricanteHardclub";

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > " + FABRICANTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = "
            + (FABRICANTE_FIXOS + 1), "reset AI fabricante");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT DISTINCT TRIM(DES_FABRICANTE) AS NOME FROM "
                + HcUtil.schema(ctx, or) + ".cadprod ORDER BY NOME");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                + "VALUES (?, NOW(), 1)", Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = HcUtil.fabricante(rs.getString("NOME"));
                String chave = HcUtil.normalizar(nome);
                if (nome.isEmpty()) { ign++; continue; }
                if (mapa.containsKey(chave)) continue;
                try {
                    pst.setString(1, fit(nome.toUpperCase(), 150));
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
            throw new MigracaoException(getNome(), "Erro lendo DES_FABRICANTE: "
                + e.getMessage(), e);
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

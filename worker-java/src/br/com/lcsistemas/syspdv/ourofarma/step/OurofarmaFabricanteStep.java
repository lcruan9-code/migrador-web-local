package br.com.lcsistemas.syspdv.ourofarma.step;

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
 * VSM ({@code laboratorios}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>Numa farmácia o laboratório é o fabricante: 1.711 na base de referência. O cadastro traz
 * endereço, CNPJ e telefone do laboratório, mas a {@code fabricante} do LC só tem nome — o
 * resto fica para trás, como no script do setor.
 *
 * <p>Deixa {@code ctx["mapaFabricanteOurofarma"]} ligando {@code CODLAB} ao id do LC.
 */
public class OurofarmaFabricanteStep extends StepBase {

    private static final int FABRICANTE_FIXOS = 1;
    static final String CHAVE_MAPA = "mapaFabricanteOurofarma";

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > " + FABRICANTE_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = "
            + (FABRICANTE_FIXOS + 1), "reset AI fabricante");

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT CODLAB, " + OfUtil.txtSql("NOMELAB") + " AS NOMELAB "
                + "FROM " + OfUtil.SCHEMA + ".laboratorios ORDER BY CODLAB");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                + "VALUES (?, NOW(), 1)", Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("CODLAB");
                String nome = OfUtil.txt(rs.getString("NOMELAB"));
                if (nome.isEmpty()) { ign++; continue; }
                try {
                    pst.setString(1, fit(nome, 150));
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
            throw new MigracaoException(getNome(), "Erro lendo laboratorios: " + e.getMessage(), e);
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

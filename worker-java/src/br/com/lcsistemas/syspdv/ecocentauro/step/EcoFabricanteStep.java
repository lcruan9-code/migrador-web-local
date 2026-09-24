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
 * ECO CENTAURO ({@code TESTFABRICANTE}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>SCRIPT: {@code insert into lc_sistemas.fabricante(nome, datahora_alteracao, ativo)
 * select descricao from testfabricante where descricao &lt;&gt; '' group by descricao}, e o
 * produto casa por {@code TESTPRODUTOGERAL.FABRICANTE = TESTFABRICANTE.CODIGO}.
 */
public class EcoFabricanteStep extends StepBase {

    public static final String CHAVE_MAPA = "mapaFabricanteEco";

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

        Map<String, Integer> porNome  = new HashMap<String, Integer>();
        Map<String, Integer> porChave = new HashMap<String, Integer>();

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODIGO, DESCRICAO FROM TESTFABRICANTE");

            pst = prepararInsert(my, "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) VALUES (?, NOW(), 1)", Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String chave = EcoUtil.txt(rs.getString(1));
                String nome  = EcoUtil.txt(rs.getString(2));
                if (chave.isEmpty() || nome.isEmpty()) continue;

                String nomeChave = nome.toUpperCase();
                Integer id = porNome.get(nomeChave);
                if (id == null) {
                    try {
                        pst.setString(1, fit(nome, 150));
                        pst.executeUpdate();
                        ResultSet gk = pst.getGeneratedKeys();
                        if (gk.next()) id = Integer.valueOf(gk.getInt(1));
                        close(gk);
                        if (id != null) porNome.put(nomeChave, id);
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "fabricante " + nome + " -> " + e.getMessage());
                        err++;
                        continue;
                    }
                }
                if (id != null) porChave.put(chave, id);
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TESTFABRICANTE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porChave);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback fabricante");
    }
}

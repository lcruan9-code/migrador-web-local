package br.com.lcsistemas.syspdv.sgf.step;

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
 * SGF ({@code TABLAB}, os laboratórios) → {@code lc_sistemas.fabricante}.
 *
 * <p><b>Diferença medida em relação ao script SERVSIC.</b> Lá o fabricante vem do campo texto
 * {@code tabest1.fabricante}; neste banco essa coluna tem <b>um único valor distinto</b> em
 * 21.492 produtos — não serve de cadastro. Quem tem o fabricante de verdade é {@code TABLAB}
 * (802 laboratórios), ligado por {@code TABEST1.LKLAB = TABLAB.CONTROLE}, que casa com 15.618
 * produtos. É de lá que o fabricante sai.
 */
public class SgfFabricanteStep extends StepBase {

    public static final String CHAVE_MAPA = "mapaFabricanteSgf";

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
            rs = st.executeQuery("SELECT CONTROLE, LABORATORIO FROM TABLAB");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                + "VALUES (?, NOW(), 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String chave = SgfUtil.chave(rs.getString(1));
                String nome  = SgfUtil.txt(rs.getString(2));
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
            throw new MigracaoException(getNome(), "Erro lendo TABLAB: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA, porChave);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1",
                   "rollback fabricante");
    }
}

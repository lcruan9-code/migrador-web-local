package br.com.lcsistemas.syspdv.erpretaguarda.step;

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
 * ERP RETAGUARDA ({@code MARCA}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p><b>O script do setor não migra marca nenhuma</b> — e a origem tem: o
 * {@code PRODUTO.FK_MARCA} está preenchido nos <b>2.475</b> produtos da base de referência
 * (medido em 24/11/2026), apontando para {@code MARCA.CODIGO}. Deixar de fora jogaria fora um
 * cadastro que existe.
 *
 * <p>A marca 1 é "DIVERSOS", que {@link ErpRetUtil#generico(String)} descarta: o produto dela
 * entra sem fabricante, como acontece com a categoria.
 *
 * <p>Deixa {@code ctx["mapaFabricanteErpRet"]} ({@code MARCA.CODIGO → fabricante.id}).
 */
public class ErpRetFabricanteStep extends StepBase {

    private static final int FABRICANTES_FIXOS = 1;

    static final String CHAVE_MAPA = "mapaFabricanteErpRet";

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > " + FABRICANTES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = "
                   + (FABRICANTES_FIXOS + 1), "reset AI fabricante");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODIGO, DESCRICAO FROM MARCA");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                + "VALUES (?, NOW(), '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String nome = ErpRetUtil.txt(rs, "DESCRICAO");
                String codigo = ErpRetUtil.txt(rs, "CODIGO");
                if (ErpRetUtil.generico(nome)) { ign++; continue; }
                try {
                    pst.setString(1, fit(nome.toUpperCase(), 150));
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

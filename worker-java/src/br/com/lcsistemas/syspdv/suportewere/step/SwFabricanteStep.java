package br.com.lcsistemas.syspdv.suportewere.step;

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
 * SUPORTEWERE (sg01cadastro.dbo.cadmar00, <b>marca</b>) → lc_sistemas.fabricante.
 *
 * <p>A marca é o fabricante. {@code pro00_codfab} <b>não</b> serve para isto: ele aponta para
 * {@code cadfor00}, que é o fornecedor.
 *
 * <p>Publica {@link SwUtil#MAPA_FABRICANTE}: {@code mar00_codigo} (texto) → {@code fabricante.id}.
 */
public class SwFabricanteStep extends StepBase {

    /** Linha fixa do LC nesta tabela. */
    private static final int ID_FIXO_ULTIMO = 1;

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > " + ID_FIXO_ULTIMO);
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = " + (ID_FIXO_ULTIMO + 1),
                "reset AI fabricante");

        Map<String, Integer> mapa = new HashMap<>();
        int ins = 0, err = 0, lidas = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT mar00_codigo, mar00_descri FROM " + SwUtil.DB_CADASTRO + "cadmar00");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) " +
                "VALUES (?, CURRENT_TIMESTAMP, '1')", Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                lidas++;
                String codigo = SwUtil.s(rs.getString("mar00_codigo"));
                String nome   = fit(SwUtil.s(rs.getString("mar00_descri")), 150);
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                try {
                    pst.setString(1, nome);
                    pst.executeUpdate();
                    try (ResultSet gk = pst.getGeneratedKeys()) {
                        if (!gk.next()) throw new SQLException("fabricante sem id gerado para " + nome);
                        mapa.put(codigo, gk.getInt(1));
                    }
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SwFabricanteStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fabricante codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadmar00: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SwFabricanteStep] lidas=" + lidas + " inseridas=" + ins + " erros=" + err);
        ctx.put(SwUtil.MAPA_FABRICANTE, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
                "DELETE FROM lc_sistemas.fabricante WHERE id > " + ID_FIXO_ULTIMO, "rollback SwFabricanteStep");
    }
}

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
 * SUPORTEWERE (sg01cadastro.dbo.cadgru00, grupo do produto) → lc_sistemas.categoria.
 *
 * <p>Publica {@link SwUtil#MAPA_CATEGORIA}: {@code gru00_codigo} (texto) → {@code categoria.id}.
 * O {@link SwSubcategoriaStep} pendura a subcategoria neste mapa.
 */
public class SwCategoriaStep extends StepBase {

    /** Linha fixa do LC nesta tabela. */
    private static final int ID_FIXO_ULTIMO = 1;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + ID_FIXO_ULTIMO);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (ID_FIXO_ULTIMO + 1),
                "reset AI categoria");

        Map<String, Integer> mapa = new HashMap<>();
        int ins = 0, err = 0, lidas = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT gru00_codigo, gru00_descri FROM " + SwUtil.DB_CADASTRO + "cadgru00");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, 0, 'SIM', CURRENT_TIMESTAMP, 1)", Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                lidas++;
                String codigo = SwUtil.s(rs.getString("gru00_codigo"));
                String nome   = fit(SwUtil.s(rs.getString("gru00_descri")), 45);
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                try {
                    pst.setString(1, nome);
                    pst.executeUpdate();
                    try (ResultSet gk = pst.getGeneratedKeys()) {
                        if (!gk.next()) throw new SQLException("categoria sem id gerado para " + nome);
                        mapa.put(codigo, gk.getInt(1));
                    }
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SwCategoriaStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "categoria codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadgru00: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SwCategoriaStep] lidas=" + lidas + " inseridas=" + ins + " erros=" + err);
        ctx.put(SwUtil.MAPA_CATEGORIA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
                "DELETE FROM lc_sistemas.categoria WHERE id > " + ID_FIXO_ULTIMO, "rollback SwCategoriaStep");
    }
}

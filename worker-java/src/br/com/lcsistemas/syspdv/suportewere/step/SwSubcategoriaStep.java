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
 * SUPORTEWERE (sg01cadastro.dbo.cadsgr00, subgrupo do produto) → lc_sistemas.subcategoria.
 *
 * <p>Pendura cada subcategoria na categoria pelo pai: {@code sgr00_codgru} → cadgru00, que já
 * está em {@link SwUtil#MAPA_CATEGORIA} (por isso este step roda depois do
 * {@link SwCategoriaStep}). Pai que não está no mapa vira erro com amostra, não entra com
 * categoria inventada.
 *
 * <p>Publica {@link SwUtil#MAPA_SUBCATEGORIA}: {@code sgr00_codigo} (texto) → {@code subcategoria.id}.
 *
 * <p><b>Coluna a conferir:</b> a descrição de {@code cadsgr00} não está no brief. Usei
 * {@code sgr00_descri} pelo padrão de {@code cadgru00.gru00_descri}. Não consegui conferir
 * na base, porque ela não está no disco. Se o nome estiver errado, o SELECT falha alto na
 * primeira execução.
 */
public class SwSubcategoriaStep extends StepBase {

    /** Linha fixa do LC nesta tabela. */
    private static final int ID_FIXO_ULTIMO = 1;

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        Map<String, Integer> mapaCategoria = ctx.get(SwUtil.MAPA_CATEGORIA);
        if (mapaCategoria == null) {
            throw new MigracaoException(getNome(),
                    "Mapa de categorias ausente: o SwCategoriaStep precisa rodar antes.");
        }

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > " + ID_FIXO_ULTIMO);
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = " + (ID_FIXO_ULTIMO + 1),
                "reset AI subcategoria");

        Map<String, Integer> mapa = new HashMap<>();
        int ins = 0, err = 0, lidas = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT sgr00_codigo, sgr00_codgru, sgr00_descri FROM "
                    + SwUtil.DB_CADASTRO + "cadsgr00");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) " +
                "VALUES (?, ?, CURRENT_TIMESTAMP, 1)", Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                lidas++;
                String codigo = SwUtil.s(rs.getString("sgr00_codigo"));
                String codgru = SwUtil.s(rs.getString("sgr00_codgru"));
                String nome   = fit(SwUtil.s(rs.getString("sgr00_descri")), 45);
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                Integer idCategoria = mapaCategoria.get(codgru);
                if (idCategoria == null) {
                    LOG.warning("[SwSubcategoriaStep] codigo=" + codigo + " sem categoria codgru=" + codgru);
                    guardarAmostraErro(ctx, "subcategoria codigo=" + codigo + " sem categoria codgru=" + codgru);
                    err++;
                    continue;
                }
                try {
                    pst.setInt(1, idCategoria);
                    pst.setString(2, nome);
                    pst.executeUpdate();
                    try (ResultSet gk = pst.getGeneratedKeys()) {
                        if (!gk.next()) throw new SQLException("subcategoria sem id gerado para " + nome);
                        mapa.put(codigo, gk.getInt(1));
                    }
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SwSubcategoriaStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "subcategoria codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadsgr00: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SwSubcategoriaStep] lidas=" + lidas + " inseridas=" + ins + " erros=" + err);
        ctx.put(SwUtil.MAPA_SUBCATEGORIA, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
                "DELETE FROM lc_sistemas.subcategoria WHERE id > " + ID_FIXO_ULTIMO, "rollback SwSubcategoriaStep");
    }
}

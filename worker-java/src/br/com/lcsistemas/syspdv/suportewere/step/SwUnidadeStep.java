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
 * SUPORTEWERE (sg01cadastro.dbo.cadund00) → lc_sistemas.unidade.
 *
 * <p>A <b>sigla</b> é o que vale: {@code und00_sigla} vai para {@code unidade.descricao}, e
 * {@code und00_descri} para {@code unidade.nome}. As 36 unidades fixas do LC continuam
 * existindo: sigla que já está lá é reaproveitada, não duplicada.
 *
 * <p>Publica {@link SwUtil#MAPA_UNIDADE}: {@code und00_codigo} (texto) → {@code unidade.id}.
 */
public class SwUnidadeStep extends StepBase {

    /** Últimas linhas fixas do LC nesta tabela; o reset do AUTO_INCREMENT começa depois delas. */
    private static final int ID_FIXO_ULTIMO = 36;

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + ID_FIXO_ULTIMO);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (ID_FIXO_ULTIMO + 1),
                "reset AI unidade");

        Map<String, Integer> porSigla = carregarExistentes(my);
        Map<String, Integer> mapa = new HashMap<>();
        int ins = 0, reaproveitadas = 0, err = 0, lidas = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT und00_codigo, und00_sigla, und00_descri FROM "
                    + SwUtil.DB_CADASTRO + "cadund00");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, ?, 1, CURRENT_TIMESTAMP, 1)", Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                lidas++;
                String codigo = SwUtil.s(rs.getString("und00_codigo"));
                String sigla  = fit(SwUtil.s(rs.getString("und00_sigla")).toUpperCase(), 10);
                String descri = SwUtil.s(rs.getString("und00_descri"));
                if (sigla.isEmpty()) { contarIgnorados(ctx, 1); continue; }
                try {
                    Integer id = porSigla.get(sigla);
                    if (id != null) {
                        reaproveitadas++;
                    } else {
                        id = inserir(pst, sigla, descri);
                        porSigla.put(sigla, id);
                        ins++;
                    }
                    mapa.put(codigo, id);
                } catch (SQLException e) {
                    LOG.warning("[SwUnidadeStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "unidade codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadund00: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SwUnidadeStep] lidas=" + lidas + " reaproveitadas=" + reaproveitadas
                + " inseridas=" + ins + " erros=" + err);
        ctx.put(SwUtil.MAPA_UNIDADE, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static int inserir(PreparedStatement pst, String sigla, String descri) throws SQLException {
        pst.setString(1, sigla);
        pst.setString(2, fit(descri, 30));
        pst.executeUpdate();
        try (ResultSet gk = pst.getGeneratedKeys()) {
            if (!gk.next()) throw new SQLException("unidade sem id gerado para sigla " + sigla);
            return gk.getInt(1);
        }
    }

    /** Siglas já existentes no destino (as fixas), em maiúsculo, → id. */
    private Map<String, Integer> carregarExistentes(Connection my) throws MigracaoException {
        Map<String, Integer> porSigla = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = SwUtil.s(rs.getString(2)).toUpperCase();
                if (!d.isEmpty()) porSigla.putIfAbsent(d, rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidades fixas: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return porSigla;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
                "DELETE FROM lc_sistemas.unidade WHERE id > " + ID_FIXO_ULTIMO, "rollback SwUnidadeStep");
    }
}

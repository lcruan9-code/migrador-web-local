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
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * SUPORTEWERE → lc_sistemas.cest.
 *
 * <p>O CEST vem da <b>união</b> de dois lados: {@code cadces01.ces01_codcest} (801 códigos) e
 * os valores <b>distintos</b> de {@code cadpro00.pro00_codces}. Só a tabela não basta: 7.862
 * linhas de produto têm um CEST que não está em {@code cadces01} (88 códigos). Se o CEST do
 * produto não existisse aqui, o produto ficaria sem o pai.
 *
 * <p>Normalizado: só dígitos, 7 posições. Publica {@link SwUtil#MAPA_CEST}: CEST de 7 dígitos → {@code cest.id}.
 */
public class SwCestStep extends StepBase {

    /** Linha fixa do LC nesta tabela. */
    private static final int ID_FIXO_ULTIMO = 1;

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > " + ID_FIXO_ULTIMO);
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = " + (ID_FIXO_ULTIMO + 1), "reset AI cest");

        Map<String, Integer> mapa = new HashMap<>();
        Set<String> vistos = new HashSet<>();
        int ins = 0, err = 0, lidas = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(ces01_codcest AS VARCHAR(30)) AS cest FROM " + SwUtil.DB_CADASTRO + "cadces01 " +
                "UNION " +
                "SELECT CAST(pro00_codces AS VARCHAR(30)) AS cest FROM " + SwUtil.DB_CADASTRO + "cadpro00 " +
                "WHERE pro00_codces IS NOT NULL");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                lidas++;
                String cest = SwUtil.soDigitos(rs.getString(1));
                if (cest.replace("0", "").isEmpty()) { contarIgnorados(ctx, 1); continue; }
                if (!vistos.add(cest)) continue;
                try {
                    pst.setString(1, fit(cest, 9));
                    pst.executeUpdate();
                    try (ResultSet gk = pst.getGeneratedKeys()) {
                        if (!gk.next()) throw new SQLException("cest sem id gerado para " + cest);
                        mapa.put(cest, gk.getInt(1));
                    }
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SwCestStep] cest=" + cest + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cest " + cest + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CEST: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SwCestStep] distintos lidos=" + lidas + " inseridos=" + ins + " erros=" + err);
        ctx.put(SwUtil.MAPA_CEST, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
                "DELETE FROM lc_sistemas.cest WHERE id > " + ID_FIXO_ULTIMO, "rollback SwCestStep");
    }
}

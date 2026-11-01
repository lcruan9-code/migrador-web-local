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
 * SUPORTEWERE (sg01cadastro.dbo.cadncm00) → lc_sistemas.ncm, <b>só os NCM usados por produto</b>.
 *
 * <p>A tabela de origem tem ~15 mil NCM; o destino não precisa de todos. Entram os códigos
 * distintos de {@code cadpro00.pro00_codncm} que existem em {@code cadncm00}. Produto cujo NCM
 * não está em {@code cadncm00} (10 produtos medidos) fica sem este mapa e cai no {@code ncm}
 * padrão, pelo AjusteGeral.
 *
 * <p>NCM normalizado: só dígitos. Publica {@link SwUtil#MAPA_NCM}: NCM de 8 dígitos → {@code ncm.id}.
 */
public class SwNcmStep extends StepBase {

    /** Linha fixa do LC nesta tabela. */
    private static final int ID_FIXO_ULTIMO = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > " + ID_FIXO_ULTIMO);
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = " + (ID_FIXO_ULTIMO + 1), "reset AI ncm");

        Map<String, Integer> mapa = new HashMap<>();
        Set<String> vistos = new HashSet<>();
        int ins = 0, err = 0, lidas = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT CAST(p.pro00_codncm AS VARCHAR(30)) AS ncm " +
                "FROM " + SwUtil.DB_CADASTRO + "cadpro00 p " +
                "INNER JOIN " + SwUtil.DB_CADASTRO + "cadncm00 n " +
                "  ON LTRIM(RTRIM(CAST(n.ncm00_ncmcod AS VARCHAR(30)))) = LTRIM(RTRIM(CAST(p.pro00_codncm AS VARCHAR(30)))) " +
                "WHERE p.pro00_codncm IS NOT NULL");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, " +
                "aliquota_internacional, aliquota_estadual, aliquota_municipal, " +
                "vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)", Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                lidas++;
                String ncm = SwUtil.soDigitos(rs.getString(1));
                if (ncm.replace("0", "").isEmpty()) { contarIgnorados(ctx, 1); continue; }
                if (!vistos.add(ncm)) continue;
                try {
                    pst.setString(1, fit(ncm, 10));
                    pst.executeUpdate();
                    try (ResultSet gk = pst.getGeneratedKeys()) {
                        if (!gk.next()) throw new SQLException("ncm sem id gerado para " + ncm);
                        mapa.put(ncm, gk.getInt(1));
                    }
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SwNcmStep] ncm=" + ncm + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "ncm " + ncm + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo NCM de produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SwNcmStep] distintos lidos=" + lidas + " inseridos=" + ins + " erros=" + err);
        ctx.put(SwUtil.MAPA_NCM, mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
                "DELETE FROM lc_sistemas.ncm WHERE id > " + ID_FIXO_ULTIMO, "rollback SwNcmStep");
    }
}

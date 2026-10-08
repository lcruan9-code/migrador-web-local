package br.com.lcsistemas.syspdv.gestaoloja.step;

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
 * GESTÃO LOJA / GC ({@code produto.ncm_prod} e {@code produto.cest_prod})
 * &rarr; {@code lc_sistemas.ncm} e {@code lc_sistemas.cest}.
 *
 * <p>NCM e CEST moram no próprio produto, não em tabela de apoio. O script do setor não os
 * migra — o produto chegava ao LC sem classificação fiscal nenhuma, e sem NCM o
 * {@code GrupoTributacaoStep} também não gera grupo (ele faz {@code INNER JOIN} em
 * {@code ncm}). Na base de referência <b>todos</b> os 990 produtos têm NCM e 345 têm CEST.
 *
 * <p>Deixa {@code ctx["mapaNcmGc"]} e {@code ctx["mapaCestGc"]} para o {@link GcProdutoStep}.
 */
public class GcFiscalStep extends StepBase {

    private static final int NCM_FIXOS = 1;
    private static final int CEST_FIXOS = 1;
    static final String CHAVE_MAPA_NCM = "mapaNcmGc";
    static final String CHAVE_MAPA_CEST = "mapaCestGc";
    /** CEST entra sem NCM amarrado, como nos demais sistemas. */
    private static final String NCM_VAZIO = "00000000";

    @Override public String getNome() { return "NcmCestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS);
        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > " + CEST_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = " + (NCM_FIXOS + 1), "AI ncm");
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = " + (CEST_FIXOS + 1), "AI cest");

        Map<String, Integer> mNcm = new HashMap<String, Integer>();
        Map<String, Integer> mCest = new HashMap<String, Integer>();
        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();

            rs = st.executeQuery("SELECT DISTINCT ncm_prod FROM " + GcUtil.SCHEMA + ".produto");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, "
                + "aliquota_internacional, aliquota_estadual, aliquota_municipal, "
                + "vigenciainicio, vigenciafim, chave, versao, ativo) "
                + "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)",
                Statement.RETURN_GENERATED_KEYS);
            while (rs.next()) {
                String ncm = normNcm(rs.getString(1));
                if (ncm.isEmpty() || mNcm.containsKey(ncm)) continue;
                try {
                    pst.setString(1, ncm);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mNcm.put(ncm, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "ncm " + ncm + " -> " + e.getMessage());
                    err++;
                }
            }
            close(rs); close(pst);

            rs = st.executeQuery("SELECT DISTINCT cest_prod FROM " + GcUtil.SCHEMA + ".produto");
            pst = prepararInsert(my, "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) "
                + "VALUES (?, '" + NCM_VAZIO + "', '')", Statement.RETURN_GENERATED_KEYS);
            while (rs.next()) {
                String cest = normCest(rs.getString(1));
                if (cest.isEmpty() || mCest.containsKey(cest)) continue;
                try {
                    pst.setString(1, cest);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mCest.put(cest, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "cest " + cest + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo NCM/CEST de produto: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(CHAVE_MAPA_NCM, mNcm);
        ctx.put(CHAVE_MAPA_CEST, mCest);
        LOG.info("[GcFiscalStep] " + mNcm.size() + " NCM(s) e " + mCest.size() + " CEST(s).");
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** NCM só vale com 8 dígitos e diferente de zero. */
    static String normNcm(String raw) {
        String v = raw == null ? "" : raw.trim().replaceAll("[^0-9]", "");
        return (v.length() == 8 && !"00000000".equals(v)) ? v : "";
    }

    /** CEST só vale com 7 dígitos e diferente de zero. */
    static String normCest(String raw) {
        String v = raw == null ? "" : raw.trim().replaceAll("[^0-9]", "");
        return (v.length() == 7 && !"0000000".equals(v)) ? v : "";
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > " + CEST_FIXOS,
                   "rollback cest");
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > " + NCM_FIXOS,
                   "rollback ncm");
    }
}

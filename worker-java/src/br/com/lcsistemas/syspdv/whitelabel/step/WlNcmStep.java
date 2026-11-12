package br.com.lcsistemas.syspdv.whitelabel.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.whitelabel.EsquemaWhitelabel;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * C000025 → lc_sistemas.ncm.
 *
 * <p><b>Qual coluna guarda o NCM muda por marca.</b> Parte das bases usa
 * {@code classificacao_fiscal} (20 dos 27 scripts), parte usa {@code ncm} (7), e há bases com as
 * DUAS — uma preenchida e a outra abandonada. O script do Mastersys nem decide: manda
 * "VERIFICAR QUAL TEM MENOS null NA COLUNA" e deixa a escolha para quem roda.
 *
 * <p>Aqui essa verificação é feita no lugar certo, contando. Quando as duas colunas existem, o
 * step conta quantos NCMs válidos (8 dígitos, não zerados) há em cada uma e fica com a que tem
 * mais. A coluna vencedora é publicada no contexto ({@link #CHAVE_COLUNA}) para o ProdutoStep
 * resolver o {@code id_ncm} pela MESMA coluna — se cada step escolhesse por conta própria, o
 * produto apontaria para um NCM que não foi o inserido.
 *
 * <p>A tabela {@code ncm} do destino não tem {@code datahora_alteracao} (conferido em
 * banco_novo.sql) — por isso ela não entra no INSERT.
 */
public class WlNcmStep extends WlStepBase {

    /** Coluna de NCM escolhida por esta base; o ProdutoStep lê daqui. */
    public static final String CHAVE_COLUNA = "wlColunaNcm";

    /** Candidatas, na ordem em que os scripts as usam. */
    static final String[] CANDIDATAS = { "classificacao_fiscal", "ncm", "cod_ncm", "ncm_produto" };

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        EsquemaWhitelabel esq = esquema(ctx);

        String coluna = escolherColuna(fb, esq);
        if (coluna == null) {
            LOG.warning("[Whitelabel] nenhuma coluna de NCM encontrada em C000025 "
                + "(procurei: classificacao_fiscal, ncm, cod_ncm, ncm_produto) — produto fica sem NCM.");
            ctx.put(CHAVE_COLUNA, null);
            contarInseridos(ctx, 0);
            return;
        }
        ctx.put(CHAVE_COLUNA, coluna);
        LOG.info("[Whitelabel] NCM lido de C000025." + coluna);

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        Set<String> ncms = new LinkedHashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            // Lido como VARCHAR: comparar coluna de texto com número quebra no Firebird (22018).
            rs = st.executeQuery("SELECT DISTINCT " + esq.coluna(EsquemaWhitelabel.T_PRODUTO, coluna)
                + " AS ncm_origem FROM " + esq.tabela(EsquemaWhitelabel.T_PRODUTO));
            while (rs.next()) {
                String n = digits(sCol(rs, "ncm_origem"));
                if (n.length() == 8 && numVal(n) > 0) ncms.add(n);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000025." + coluna + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, aliquota_internacional, " +
                "aliquota_estadual, aliquota_municipal, vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', '', 0, 0, 0, 0, null, null, '', '', 1)");
            for (String n : ncms) {
                try { pst.setString(1, fit(n, 10)); pst.executeUpdate(); ins++; }
                catch (SQLException e) { err++; guardarAmostraErro(ctx, "ncm " + n + " → " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo ncm: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    /**
     * A candidata com mais NCMs válidos. Com só uma presente, devolve ela sem contar; com
     * nenhuma, null.
     */
    private String escolherColuna(Connection fb, EsquemaWhitelabel esq) {
        java.util.List<String> presentes = new java.util.ArrayList<String>();
        for (String c : CANDIDATAS) if (esq.tem(EsquemaWhitelabel.T_PRODUTO, c)) presentes.add(c);
        if (presentes.isEmpty()) return null;
        if (presentes.size() == 1) return presentes.get(0);

        String melhor = presentes.get(0);
        int melhorQtd = -1;
        for (String c : presentes) {
            int q = contarValidos(fb, esq, c);
            LOG.info("[Whitelabel] C000025." + c + ": " + q + " NCM(s) de 8 dígitos");
            if (q > melhorQtd) { melhorQtd = q; melhor = c; }
        }
        return melhor;
    }

    /** Conta valores de 8 dígitos não zerados; erro de leitura conta como zero. */
    private int contarValidos(Connection fb, EsquemaWhitelabel esq, String coluna) {
        int n = 0;
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT " + esq.coluna(EsquemaWhitelabel.T_PRODUTO, coluna)
                + " AS v FROM " + esq.tabela(EsquemaWhitelabel.T_PRODUTO));
            while (rs.next()) {
                String d = digits(sCol(rs, "v"));
                if (d.length() == 8 && numVal(d) > 0) n++;
            }
        } catch (SQLException e) {
            LOG.warning("[Whitelabel] não consegui contar " + coluna + ": " + e.getMessage());
        } finally { close(rs); close(st); }
        return n;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback NcmStep");
    }
}

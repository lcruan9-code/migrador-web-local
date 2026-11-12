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
 * C000025.cest → lc_sistemas.cest.
 *
 * <p><b>Step novo neste motor.</b> 21 dos 27 scripts do padrão migram o CEST; o do ATHENAS não
 * migrava, e por isso as bases que rodaram por ali entregaram produto sem CEST mesmo tendo o
 * dado na origem. Como a coluna é a mesma {@code C000025.cest}, agora quem decide é a base.
 *
 * <p>Só entram os CESTs de <b>7 dígitos</b> não zerados, como no script. O {@code ncm} do
 * registro vai como '00000000': a tabela de destino exige o campo, e nessas origens o CEST não
 * vem amarrado a um NCM — inventar o vínculo seria pior que deixá-lo neutro.
 */
public class WlCestStep extends WlStepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        EsquemaWhitelabel esq = esquema(ctx);

        String coluna = esq.qual(EsquemaWhitelabel.T_PRODUTO, "cest", "cod_cest", "cest_produto");
        if (coluna == null) {
            LOG.info("[Whitelabel] C000025 não tem coluna de CEST nesta base — produto fica sem CEST.");
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");

        Set<String> cests = new LinkedHashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT " + coluna + " AS cest_origem FROM " + esq.tabela(EsquemaWhitelabel.T_PRODUTO));
            while (rs.next()) {
                String c = digits(sCol(rs, "cest_origem"));
                if (c.length() == 7 && numVal(c) > 0) cests.add(c);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000025." + coluna + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, '00000000', '')");
            for (String c : cests) {
                try { pst.setString(1, fit(c, 9)); pst.executeUpdate(); ins++; }
                catch (SQLException e) { err++; guardarAmostraErro(ctx, "cest " + c + " → " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo cest: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback CestStep");
    }
}

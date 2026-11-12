package br.com.lcsistemas.syspdv.whitelabel.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.whitelabel.EsquemaWhitelabel;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * C000025.unidade (distinct) → lc_sistemas.unidade.
 *
 * <p>Insere só o que ainda não existe no seed do destino. {@code descricao} sempre truncada a 6
 * caracteres — regra do worker, e é por ela que o ProdutoStep resolve {@code id_unidade}.
 *
 * <p><b>Os valores-lixo.</b> Nessas bases a coluna unidade acumulou restos de digitação: '%',
 * '78', '3K', números soltos. Eles não são unidade de medida nenhuma; entrando, virariam opção
 * no cadastro do cliente para sempre. O script legado os zera um a um; a lista abaixo é a união
 * do que os scripts do padrão tratam.
 */
public class WlUnidadeStep extends WlStepBase {

    /** Restos de digitação que os scripts do padrão descartam. */
    private static final Set<String> LIXO = new HashSet<String>(Arrays.asList(
        "%", "01", "1", "11", "13", "15", "16", "18", "19", "20",
        "21", "22", "23", "24", "28", "30", "3K", "60", "78", "79", "]", ","));

    /** Valores-lixo viram "" (descarte); o resto sobe em maiúsculas. */
    static String limparUnidade(String raw) {
        String u = s(raw).toUpperCase();
        if (u.isEmpty() || LIXO.contains(u)) return "";
        return u;
    }

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        EsquemaWhitelabel esq = esquema(ctx);

        String coluna = esq.qual(EsquemaWhitelabel.T_PRODUTO, "unidade", "unidade_medida", "und", "sigla_unidade");
        if (coluna == null) {
            LOG.warning("[Whitelabel] C000025 não tem coluna de unidade nesta base — produto fica sem unidade.");
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");

        // O que já existe no seed — comparação em maiúsculas e já truncada a 6.
        Set<String> existentes = new HashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rs.next()) existentes.add(fit(s(rs.getString(1)).toUpperCase(), 6));
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidade destino: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        Set<String> unidades = new LinkedHashSet<String>();
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT " + coluna + " AS unidade_origem FROM " + esq.tabela(EsquemaWhitelabel.T_PRODUTO));
            while (rs.next()) {
                String u = limparUnidade(sCol(rs, "unidade_origem"));
                if (u.length() >= 1) unidades.add(fit(u, 6));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000025." + coluna + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, '', 1, ?, 1)");
            String agora = agora();
            for (String u : unidades) {
                if (existentes.contains(u)) { ign++; continue; }
                try { pst.setString(1, u); pst.setString(2, agora); pst.executeUpdate(); ins++; }
                catch (SQLException ex) { err++; guardarAmostraErro(ctx, "unidade " + u + " → " + ex.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo unidade: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback UnidadeStep");
    }
}

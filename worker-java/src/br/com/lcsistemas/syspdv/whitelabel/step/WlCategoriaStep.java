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
 * C000017 (GRUPO) → lc_sistemas.categoria.
 *
 * <p>Insere os nomes distintos em maiúsculas, descartando 'GERAL' e 'PADRAO' — que nessas bases
 * são o grupo-curinga de quem nunca classificou nada, e virariam uma categoria sem significado
 * no destino.
 *
 * <p>Não grava mapa: o ProdutoStep resolve a categoria pelo NOME do grupo, lendo o lookup
 * nome→id direto do destino. É o que permite a origem continuar somente-leitura.
 */
public class WlCategoriaStep extends WlStepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        EsquemaWhitelabel esq = esquema(ctx);

        if (!esq.temTabela(EsquemaWhitelabel.T_GRUPO)) {
            LOG.warning("[Whitelabel] C000017 (GRUPO) não existe nesta base — categoria não migrada.");
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");

        String sel = EsquemaWhitelabel.lista(
            esq.texto(EsquemaWhitelabel.T_GRUPO, "nome_grupo", "grupo", "nome", "descricao"));

        Set<String> nomes = new LinkedHashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT " + sel + " FROM " + esq.tabela(EsquemaWhitelabel.T_GRUPO));
            while (rs.next()) {
                String d = sCol(rs, "nome_grupo").toUpperCase();
                if (d.length() >= 1 && !d.equals("GERAL") && !d.equals("PADRAO")) nomes.add(d);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000017 (GRUPO): " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, datahora_alteracao, ativo) " +
                "VALUES (?, 0, ?, 1)");
            String agora = agora();
            for (String n : nomes) {
                try {
                    pst.setString(1, fit(n, 45));
                    pst.setString(2, agora);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    err++; guardarAmostraErro(ctx, "categoria " + n + " → " + e.getMessage());
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo categoria: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback CategoriaStep");
    }
}

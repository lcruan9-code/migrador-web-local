package br.com.lcsistemas.syspdv.controlaestoque.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * CONTROLA ESTOQUE ({@code tbProduto.categoria}) → {@code lc_sistemas.categoria}
 *
 * <p><b>A {@code tbCategoria} da origem está vazia</b> (0 linhas) — MEDIDO em 04/12/2026.
 * A categoria mora como texto solto no produto, e só <b>1 dos 658</b> tem alguma coisa lá.
 * Vale o mesmo para a {@code tbDepartamento}, também vazia.
 *
 * <p>O que existe migra assim mesmo, com o texto que o cliente digitou. Deduzir categoria
 * a partir do nome do produto seria adivinhação; os outros 657 ficam na categoria fixa
 * PADRAO (id 1) do LC, e o cliente classifica lá quando quiser.
 */
public class ControlaEstoqueCategoriaStep extends StepBase {

    static final String CHAVE_MAPA = "mapaCategoriaControlaEstoque";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        Set<String> nomes = new LinkedHashSet<String>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT categoria FROM tbProduto "
                + "WHERE LEN(LTRIM(RTRIM(ISNULL(categoria, '')))) >= 1");
            while (rs.next()) {
                String nome = fit(ControlaEstoqueUtil.txt(rs, "categoria"), 45);
                if (!nome.isEmpty()) nomes.add(nome);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tbProduto.categoria: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) "
                + "VALUES (?, 0.000, 'SIM', CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new LinkedHashSet<String>();
            for (String nome : nomes) {
                if (!vistos.add(ControlaEstoqueUtil.chaveNome(nome))) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo categoria: " + e.getMessage(), e);
        } finally { close(pst); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rm.next()) {
                String n = rm.getString(2);
                if (n != null) mapa.put(ControlaEstoqueUtil.chaveNome(n), rm.getInt(1));
            }
        } catch (SQLException e) { LOG.warning("[ControlaEstoqueCategoriaStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[ControlaEstoqueCategoriaStep] categorias novas=" + ins);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
            "rollback ControlaEstoqueCategoriaStep");
    }
}

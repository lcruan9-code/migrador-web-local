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
 * CONTROLA ESTOQUE ({@code tbProduto.marca}) → {@code lc_sistemas.fabricante}
 *
 * <p>Mesma história da categoria: a {@code tbMarca} da origem está <b>vazia</b> (0 linhas) e
 * a marca é texto solto no produto, preenchido em <b>1 dos 658</b> ("realce") — MEDIDO em
 * 04/12/2026.
 *
 * <p>O step existe mesmo assim porque o operador pediu tudo que a origem tivesse, e porque
 * outro cliente do CONTROLA ESTOQUE pode usar o campo de verdade. Os produtos sem marca
 * ficam no fabricante fixo PADRAO (id 1) do LC.
 */
public class ControlaEstoqueFabricanteStep extends StepBase {

    static final String CHAVE_MAPA = "mapaFabricanteControlaEstoque";

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

        Set<String> nomes = new LinkedHashSet<String>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT marca FROM tbProduto "
                + "WHERE LEN(LTRIM(RTRIM(ISNULL(marca, '')))) >= 1");
            while (rs.next()) {
                String nome = fit(ControlaEstoqueUtil.txt(rs, "marca"), 150);
                if (!nome.isEmpty()) nomes.add(nome);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tbProduto.marca: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
                + "VALUES (?, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new LinkedHashSet<String>();
            for (String nome : nomes) {
                if (!vistos.add(ControlaEstoqueUtil.chaveNome(nome))) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo fabricante: " + e.getMessage(), e);
        } finally { close(pst); }

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rm.next()) {
                String n = rm.getString(2);
                if (n != null) mapa.put(ControlaEstoqueUtil.chaveNome(n), rm.getInt(1));
            }
        } catch (SQLException e) { LOG.warning("[ControlaEstoqueFabricanteStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.put(CHAVE_MAPA, mapa);
        LOG.info("[ControlaEstoqueFabricanteStep] fabricantes novos=" + ins);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1",
            "rollback ControlaEstoqueFabricanteStep");
    }
}

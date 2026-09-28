package br.com.lcsistemas.syspdv.sigecomplus.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Qual SIGECOM PLUS chegou — o do servidor ou o do PDV.
 *
 * <p>O sistema é migrado de duas formas, e o setor tem um script para cada uma:
 *
 * <ul>
 *   <li><b>Servidor</b>: o banco inteiro — {@code produto} (o cadastro) com {@code produtoi}
 *       (preço, estoque e localização POR LOJA), {@code grupo}, {@code icms}, {@code cliente},
 *       {@code fornecedor}, {@code contapag} e {@code venda}.</li>
 *   <li><b>PDV</b>: a máquina da frente de caixa, que guarda o catálogo achatado numa tabela
 *       só, {@code pdvproduto} — sem cliente, sem financeiro e sem tabela de tributação.</li>
 * </ul>
 *
 * <p>O operador não precisa dizer qual é: aqui a gente olha as tabelas que vieram. E uma
 * instalação de PDV mais antiga tem as mesmas tabelas do servidor sem o financeiro — por isso
 * cada step confere a sua tabela em vez de confiar no "modo".
 */
public final class SgEsquema {

    private static final Logger LOG = Logger.getLogger(SgEsquema.class.getName());

    private static final String CHAVE = "tabelasSigecom";

    private SgEsquema() { }

    /** Nomes de tabela do schema public, em minúscula. */
    @SuppressWarnings("unchecked")
    public static Set<String> tabelas(MigracaoContext ctx, Connection pg) {
        Object o = ctx.get(CHAVE);
        if (o instanceof Set) return (Set<String>) o;

        Set<String> nomes = new HashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT table_name FROM information_schema.tables "
                + "WHERE table_schema = 'public'");
            while (rs.next()) {
                String n = rs.getString(1);
                if (n != null) nomes.add(n.trim().toLowerCase());
            }
        } catch (SQLException e) {
            LOG.warning("[SgEsquema] nao consegui listar as tabelas: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { }
            if (st != null) try { st.close(); } catch (SQLException ignored) { }
        }
        ctx.put(CHAVE, nomes);
        LOG.info("[SgEsquema] " + nomes.size() + " tabela(s) no banco de origem | modo="
            + (nomes.contains("pdvproduto") ? "PDV" : "SERVIDOR"));
        return nomes;
    }

    /** A tabela existe no banco que chegou? */
    public static boolean tem(MigracaoContext ctx, Connection pg, String tabela) {
        return tabelas(ctx, pg).contains(tabela.toLowerCase());
    }

    /** Banco do PDV: o catálogo está achatado em {@code pdvproduto}. */
    public static boolean ehPdv(MigracaoContext ctx, Connection pg) {
        return tem(ctx, pg, "pdvproduto");
    }
}

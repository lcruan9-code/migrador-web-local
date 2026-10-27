package br.com.lcsistemas.syspdv.ssrestro.step;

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
import java.util.Set;

/**
 * SS RESTRO ({@code dbo.Categorias}) → {@code lc_sistemas.categoria}.
 *
 * <p>É o primeiro nível do cardápio: na base de referência são 4 — PRODUTOS (201 produtos),
 * BEBIDAS (64), SUCOS (7) e PIZZAS (4). O {@code Produtos.Categoria} aponta para o
 * {@code Código} daqui, então o mapa do contexto é por código, não por nome.
 *
 * <p>A linha 1 da {@code categoria} é de fábrica no LC e fica intacta (contrato, seção 2).
 */
public class SsrestroCategoriaStep extends StepBase {

    static final String TABELA = "Categorias";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;

        if (!SsrestroUtil.temTabela(origem, TABELA)) {
            LOG.warning("[" + getNome() + "] " + TABELA + " nao existe nesta base; produto fica sem categoria.");
            ctx.put("mapaCategoriaSsrestro", mapa);
            contarInseridos(ctx, 0);
            return;
        }

        Set<String> cols = probeColumns(origem, SsrestroUtil.ORIGEM + "." + SsrestroUtil.id(TABELA));

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT " + SsrestroUtil.txt(cols, "c", "Código", "codigo", 20)
              + ", "      + SsrestroUtil.txt(cols, "c", "Descrição", "descricao", 40)
              + " FROM "  + SsrestroUtil.ORIGEM + "." + SsrestroUtil.id(TABELA) + " c"
              + " ORDER BY c." + SsrestroUtil.id("Código"));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, datahora_alteracao, ativo) "
              + "VALUES (?, 0, CURRENT_TIMESTAMP, 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codigo = SsrestroUtil.chave(SsrestroUtil.txt(rs, "codigo"));
                String nome   = SsrestroUtil.txt(rs, "descricao").toUpperCase();
                if (!SsrestroUtil.temNome(nome)) { ign++; continue; }

                try {
                    pst.setString(1, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !codigo.isEmpty()) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] categoria codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "categoria codigo=" + codigo + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaCategoriaSsrestro", mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
                   "rollback SsrestroCategoriaStep");
    }
}

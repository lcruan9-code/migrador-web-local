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
 * SS RESTRO ({@code dbo.Setores}) → {@code lc_sistemas.subcategoria}.
 *
 * <p><b>Por que Setores e não Grupos.</b> A origem tem as duas tabelas, mas só o
 * {@code Produtos.Setor} aponta para uma delas — a {@code Grupos} (1 linha) serve ao cadastro
 * de clientes, não ao de produtos. O setor é onde o item é preparado: na base de referência
 * são 7 (COZINHA 124 produtos, BAR 100, LOJINHA 18, ADMINISTRACAO 5, CAIXA 3, FRITURA 2, e 24
 * produtos sem setor). É o segundo nível natural abaixo da categoria.
 *
 * <p>Toda subcategoria entra pendurada na categoria 1, a de fábrica: o setor da origem é
 * ortogonal à categoria (COZINHA tem item de PRODUTOS e de PIZZAS), então não há par
 * categoria→setor para herdar. Mesma decisão do BST.
 */
public class SsrestroSubcategoriaStep extends StepBase {

    static final String TABELA = "Setores";

    /** Categoria de fábrica do LC: o setor da origem não pertence a uma categoria só. */
    private static final int CATEGORIA_PADRAO = 1;

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = 2",
                   "reset AI subcategoria");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;

        if (!SsrestroUtil.temTabela(origem, TABELA)) {
            LOG.warning("[" + getNome() + "] " + TABELA + " nao existe nesta base; produto fica sem subcategoria.");
            ctx.put("mapaSubcategoriaSsrestro", mapa);
            contarInseridos(ctx, 0);
            return;
        }

        Set<String> cols = probeColumns(origem, SsrestroUtil.ORIGEM + "." + SsrestroUtil.id(TABELA));

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT " + SsrestroUtil.txt(cols, "s", "Código", "codigo", 20)
              + ", "      + SsrestroUtil.txt(cols, "s", "Descrição", "descricao", 40)
              + " FROM "  + SsrestroUtil.ORIGEM + "." + SsrestroUtil.id(TABELA) + " s"
              + " ORDER BY s." + SsrestroUtil.id("Código"));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(nome, id_categoria, datahora_alteracao, ativo) "
              + "VALUES (?, " + CATEGORIA_PADRAO + ", CURRENT_TIMESTAMP, 1)",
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
                    LOG.warning("[" + getNome() + "] setor codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "subcategoria codigo=" + codigo + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaSubcategoriaSsrestro", mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1",
                   "rollback SsrestroSubcategoriaStep");
    }
}

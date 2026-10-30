package br.com.lcsistemas.syspdv.i9amazon.step;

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
 * I9 ({@code cad_categoria}) → {@code lc_sistemas.categoria}.
 *
 * <p>Ficam de fora as categorias que o próprio I9 cria — "Geral", "Diversos", "padrao" —,
 * como o script do setor já fazia. O produto que cair numa delas vai para a categoria 1 do
 * LC, que é a de fábrica.
 *
 * <p>Na base de referência há <b>uma</b> categoria só, então este step insere zero.
 */
public class I9CategoriaStep extends StepBase {

    /** Linhas fixas do LC na tabela categoria (contrato, seção 2). */
    private static final int FIXAS = 1;

    /** Chave do mapa {@code cad_categoria.id → categoria.id}. */
    static final String MAPA = "mapaCategoriaI9";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        Connection origem = ctx.getOrigemConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI categoria");

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0, deSistema = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT id, nome, comissao FROM "
                               + I9Produtos.TABELA_CATEGORIA + " ORDER BY id");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
              + "datahora_alteracao, ativo) VALUES (?, ?, 'NAO', CURRENT_TIMESTAMP, 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer id  = toIntOrNull(rs.getString("id"));
                String nome = I9Util.s(rs.getString("nome")).toUpperCase();
                if (id == null || nome.isEmpty()) { ign++; continue; }
                if (I9Util.ehCategoriaDeSistema(nome)) { deSistema++; ign++; continue; }

                try {
                    pst.setString(1, fit(nome, 45));
                    pst.setDouble(2, I9Util.clamp(numBR(rs, "comissao")));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] categoria=" + id + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "categoria=" + id + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo " + I9Produtos.TABELA_CATEGORIA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        LOG.info("[" + getNome() + "] categorias=" + ins + " | do sistema (fora)=" + deSistema);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > " + FIXAS,
                   "rollback I9CategoriaStep");
    }
}

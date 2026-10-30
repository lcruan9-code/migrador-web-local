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
 * I9 ({@code cad_cliente} com {@code isFabricante = 1}) → {@code lc_sistemas.fabricante}.
 *
 * <p>Nesta origem cliente, fornecedor, fabricante e transportadora são o <b>mesmo
 * cadastro</b>, separados por quatro flags — e a mesma pessoa pode ser mais de um. Na base
 * de referência há 12 pessoas, e uma delas (id 14) acumula os quatro papéis.
 *
 * <p>O produto aponta para o fabricante por {@code cad_produto.fabricante}, que tem chave
 * estrangeira declarada para {@code cad_cliente.id}.
 */
public class I9FabricanteStep extends StepBase {

    /** Linhas fixas do LC na tabela fabricante (contrato, seção 2). */
    private static final int FIXAS = 1;

    /** Chave do mapa {@code cad_cliente.id → fabricante.id}. */
    static final String MAPA = "mapaFabricanteI9";

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI fabricante");

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT id, razao_social, nome_fantasia FROM "
                               + I9Produtos.TABELA_CLIENTE + " WHERE isFabricante = 1 ORDER BY id");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) "
              + "VALUES (?, CURRENT_TIMESTAMP, 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer id = toIntOrNull(rs.getString("id"));
                String razao    = I9Util.s(rs.getString("razao_social"));
                String fantasia = I9Util.s(rs.getString("nome_fantasia"));
                String nome = (razao.isEmpty() ? fantasia : razao).toUpperCase();
                if (id == null || nome.isEmpty() || I9Util.ehClienteDeSistema(nome)) { ign++; continue; }

                try {
                    pst.setString(1, fit(nome, 80));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] fabricante=" + id + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fabricante=" + id + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fabricante: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        LOG.info("[" + getNome() + "] fabricantes=" + ins);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > " + FIXAS,
                   "rollback I9FabricanteStep");
    }
}

package br.com.lcsistemas.syspdv.nex.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NEX ({@code Categoria.nx1}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p><b>No banco de referência esta tabela tem um registro só</b>: a loja não usa categoria,
 * e o produto chega ao LC sem ela. O step existe porque outras instalações usam.
 *
 * <p>O produto aponta para este cadastro pelo <b>GUID</b> ({@code uid_categoria}), não pelo id —
 * é assim que o NexusDB liga as tabelas. O mapa deixado no contexto é {@code GUID → id do LC}.
 */
public class NexCategoriaStep extends StepBase {

    private static final int FIXOS = 1;

    public static final String CHAVE_MAPA = NexUtil.MAPA_CATEGORIA;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, Object>> linhas = NexUtil.banco(ctx).ler("Categoria");

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (FIXOS + 1),
                   "reset AI categoria");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my, "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
                + "datahora_alteracao, ativo) VALUES (?, 0.000, 'SIM', NOW(), 1)", Statement.RETURN_GENERATED_KEYS);
            for (Map<String, Object> r : linhas) {
                String nome = NexUtil.txt(r, "Descricao");
                String uid  = NexUtil.txt(r, "UID");
                if (NexUtil.generico(nome)) { ign++; continue; }
                try {
                    pst.setString(1, fit(nome, 100));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && !uid.isEmpty()) mapa.put(uid, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo categoria: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(CHAVE_MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.categoria WHERE id > " + FIXOS, "rollback categoria");
    }
}

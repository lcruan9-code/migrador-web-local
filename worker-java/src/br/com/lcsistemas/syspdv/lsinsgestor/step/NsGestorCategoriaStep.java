package br.com.lcsistemas.syspdv.lsinsgestor.step;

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
 * LSI NS GESTOR ({@code GRUPO_PRODUTO}) → {@code lc_sistemas.categoria}.
 *
 * <p>O grupo de id 1 é o "PADRÃO" que o próprio NS GESTOR cria e não vira categoria: o
 * produto dele cai na categoria 1 do LC, que já é a de fábrica. Na base de referência esse
 * é o <b>único</b> grupo — os 116 produtos estão todos nele — então este step insere zero,
 * e isso está certo.
 */
public class NsGestorCategoriaStep extends StepBase {

    static final String TABELA = "GRUPO_PRODUTO";

    /** Linhas fixas do LC na tabela categoria (contrato, seção 2). */
    private static final int FIXAS = 1;

    /** Chave do mapa ID_GRUPO_PRODUTO → categoria.id. */
    static final String MAPA = "mapaCategoriaNsGestor";

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI categoria");

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT ID, NOME FROM " + TABELA
                               + " WHERE ID <> " + NsGestorUtil.GRUPO_PADRAO + " ORDER BY ID");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, "
              + "datahora_alteracao, ativo) VALUES (?, 0, 'SIM', CURRENT_TIMESTAMP, 1)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer id   = toIntOrNull(rs.getString("ID"));
                String  nome = NsGestorUtil.txt(rs, "NOME").toUpperCase();
                if (id == null || nome.isEmpty()) { ign++; continue; }

                try {
                    pst.setString(1, fit(nome, 45));
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(id, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] grupo=" + id + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "categoria grupo=" + id + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        LOG.info("[" + getNome() + "] grupos mapeados: " + mapa.size()
               + " (o grupo " + NsGestorUtil.GRUPO_PADRAO + " e' o PADRAO do sistema e fica na categoria 1)");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > " + FIXAS,
                   "rollback NsGestorCategoriaStep");
    }
}

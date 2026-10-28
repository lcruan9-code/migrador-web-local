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
 * LSI NS GESTOR ({@code SUBGRUPO_PRODUTO}) → {@code lc_sistemas.subcategoria}.
 *
 * <p>Igual ao grupo, o subgrupo de id 1 é o "SUBGRUPO PADRAO" do sistema e não vira
 * subcategoria. Na base de referência ele é o único.
 *
 * <p><b>A origem não liga subgrupo a grupo:</b> {@code SUBGRUPO_PRODUTO} não tem nenhuma
 * coluna de pai. Por isso toda subcategoria entra na categoria 1 — é o que o script do
 * setor também faz, e aqui não é escolha, é o que a origem permite.
 */
public class NsGestorSubcategoriaStep extends StepBase {

    static final String TABELA = "SUBGRUPO_PRODUTO";

    /** Linhas fixas do LC na tabela subcategoria (contrato, seção 2). */
    private static final int FIXAS = 1;

    /** A categoria de fábrica do LC, usada como pai por falta de hierarquia na origem. */
    private static final int CATEGORIA_PADRAO = 1;

    /** Chave do mapa ID_SUBGRUPO_PRODUTO → subcategoria.id. */
    static final String MAPA = "mapaSubcategoriaNsGestor";

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI subcategoria");

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT ID, NOME FROM " + TABELA
                               + " WHERE ID <> " + NsGestorUtil.GRUPO_PADRAO + " ORDER BY ID");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, "
              + "datahora_alteracao, ativo) VALUES (" + CATEGORIA_PADRAO + ", ?, CURRENT_TIMESTAMP, 1)",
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
                    LOG.warning("[" + getNome() + "] subgrupo=" + id + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "subcategoria subgrupo=" + id + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put(MAPA, mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > " + FIXAS,
                   "rollback NsGestorSubcategoriaStep");
    }
}

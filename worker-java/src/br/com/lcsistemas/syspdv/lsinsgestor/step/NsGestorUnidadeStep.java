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
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * LSI NS GESTOR ({@code UNIDADE_PRODUTO}) → {@code lc_sistemas.unidade}.
 *
 * <p><b>Só entra a unidade que algum produto usa.</b> A tabela tem 70 linhas, mas é o
 * catálogo de unidades SI que o NS GESTOR já traz de fábrica — mmHg, rad, lux, mol,
 * candela. Migrar as 70 encheria o LC de unidade que ninguém vai usar; por isso o SELECT
 * passa por {@code PRODUTO}.
 *
 * <p>Na origem o {@code NOME} é o símbolo ("UN", "kg") e a {@code DESCRICAO} é o nome por
 * extenso — o contrário do LC, onde {@code descricao} é a sigla curta
 * ({@code varchar(10)}) e {@code nome} é o texto. A troca é de propósito.
 *
 * <p>As 36 primeiras unidades do LC são seed e ficam intactas (contrato, seção 2).
 */
public class NsGestorUnidadeStep extends StepBase {

    static final String TABELA = "UNIDADE_PRODUTO";

    /** Linhas fixas do LC na tabela unidade (contrato, seção 2). */
    private static final int FIXAS = 36;

    /** Unidade assumida quando o produto não tem nenhuma. */
    static final String PADRAO = "UN";

    /** Chave do mapa ID_UNIDADE_PRODUTO → unidade.id. */
    static final String MAPA = "mapaUnidadeNsGestor";

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXAS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (FIXAS + 1),
                   "reset AI unidade");

        Map<String, Integer> jaExistem = descricoesDoDestino(my);
        Map<Integer, String> siglaPorId = new HashMap<Integer, String>();
        Set<String> novas = new HashSet<String>();
        int ins = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT u.ID, u.NOME, u.DESCRICAO FROM " + TABELA + " u"
              + " INNER JOIN " + NsGestorProdutoStep.TABELA + " p"
              + " ON p.ID_UNIDADE_PRODUTO = u.ID");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
              + "datahora_alteracao, ativo) VALUES (?, ?, 1, CURRENT_TIMESTAMP, '1')");

            while (rs.next()) {
                Integer id    = toIntOrNull(rs.getString("ID"));
                String  sigla = NsGestorUtil.txt(rs, "NOME").toUpperCase();
                String  texto = NsGestorUtil.txt(rs, "DESCRICAO").toUpperCase();
                if (id == null || sigla.isEmpty()) continue;

                String desc = fit(sigla, 10);
                siglaPorId.put(id, desc);

                if (jaExistem.containsKey(desc) || !novas.add(desc)) continue;

                pst.setString(1, desc);
                pst.setString(2, fit(texto.isEmpty() ? sigla : texto, 30));
                try { pst.executeUpdate(); ins++; } catch (SQLException ignored) { /* duplicada */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // ID_UNIDADE_PRODUTO → unidade.id, relendo o destino para que o seed também case.
        Map<String, Integer> porDescricao = descricoesDoDestino(my);
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        for (Map.Entry<Integer, String> e : siglaPorId.entrySet()) {
            Integer idDestino = porDescricao.get(e.getValue());
            if (idDestino != null) mapa.put(e.getKey(), idDestino);
        }

        ctx.put(MAPA, mapa);
        ctx.put(MAPA + "PorSigla", porDescricao);
        LOG.info("[" + getNome() + "] unidades usadas por produto: " + siglaPorId.size()
               + ", novas no destino: " + ins);
        contarInseridos(ctx, ins);
    }

    private Map<String, Integer> descricoesDoDestino(Connection my) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rs.next()) {
                String d = rs.getString(2);
                if (d != null) mapa.put(d.trim().toUpperCase(), Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[" + getNome() + "] unidades do destino: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXAS,
                   "rollback NsGestorUnidadeStep");
    }
}

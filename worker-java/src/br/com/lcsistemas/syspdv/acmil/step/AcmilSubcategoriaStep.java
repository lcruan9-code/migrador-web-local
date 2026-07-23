package br.com.lcsistemas.syspdv.acmil.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ACMIL (Firebird TB_SUBGRUPO) → lc_sistemas.subcategoria — nível 2 da hierarquia.
 *
 * <p>Roda DEPOIS do {@link AcmilCategoriaStep}: consome ctx["mapaGrupoCatAcmil"]
 * (TB_GRUPO.COD → categoria.id) para resolver o {@code id_categoria} (NOT NULL) de cada
 * subgrupo via {@code TB_SUBGRUPO.CODGRU}. Subgrupo cujo grupo pai não mapeou é contado como
 * erro e NÃO é inserido (evita subcategoria órfã).
 *
 * <p>DESTINO: colunas conferidas em banco_novo.sql — {@code subcategoria(id_categoria, nome,
 * datahora_alteracao, ativo)}.
 *
 * <p>Monta:
 * <ul>
 *   <li>ctx["mapaSubcatAcmil"]: TB_SUBGRUPO.COD (String) → subcategoria.id.</li>
 *   <li>ctx["mapaSubToCatAcmil"]: TB_SUBGRUPO.COD (String) → categoria.id (grupo pai).</li>
 * </ul>
 */
public class AcmilSubcategoriaStep extends StepBase {

    /** Linha de subgrupo já resolvida ao grupo pai. */
    private static final class SubRow {
        final String cod;      // TB_SUBGRUPO.COD
        final int catId;       // categoria.id do grupo pai
        final String nomeFit;  // nome como gravado em subcategoria (fit 45)
        SubRow(String cod, int catId, String nomeFit) { this.cod = cod; this.catId = catId; this.nomeFit = nomeFit; }
    }

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaGrupoCat = mapaStr(ctx, "mapaGrupoCatAcmil");

        execIgnore(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "limpa subcategoria");
        execIgnore(my, "ALTER TABLE lc_sistemas.subcategoria AUTO_INCREMENT = 2", "reset AI subcategoria");

        // TB_SUBGRUPO: COD, CODGRU, SUBGRUPO → resolve categoria pai.
        List<SubRow> rows = new ArrayList<>();
        Statement ssub = null; ResultSet rsub = null;
        try {
            ssub = fb.createStatement();
            rsub = ssub.executeQuery("SELECT COD, CODGRU, SUBGRUPO FROM TB_SUBGRUPO WHERE SUBGRUPO IS NOT NULL");
            while (rsub.next()) {
                String sub = rsub.getString("SUBGRUPO");
                if (sub == null || sub.trim().isEmpty()) continue;
                String cod = String.valueOf(rsub.getInt("COD"));
                Integer catId = mapaGrupoCat.get(String.valueOf(rsub.getInt("CODGRU")));
                if (catId == null) { // grupo pai não mapeou: id_categoria é NOT NULL, não insere órfã
                    guardarAmostraErro(ctx, "subgrupo COD=" + cod + " (" + sub.trim()
                        + ") sem categoria pai (CODGRU=" + rsub.getInt("CODGRU") + ")");
                    contarErros(ctx, 1);
                    continue;
                }
                rows.add(new SubRow(cod, catId, fit(sub.trim(), 45)));
            }
        } catch (SQLException e) { LOG.warning("[AcmilSubcategoriaStep] TB_SUBGRUPO: " + e.getMessage()); }
        finally { close(rsub); close(ssub); }

        // Insere subcategorias (per-row try/catch, dup silencioso).
        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, datahora_alteracao, ativo) " +
                "VALUES (?, ?, CURRENT_TIMESTAMP, 1)");
            for (SubRow r : rows) {
                pst.setInt(1, r.catId);
                pst.setString(2, r.nomeFit);
                try {
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    String m = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
                    boolean dup = m.contains("duplicat") || m.contains("unique")
                        || m.contains("primary key") || m.contains("violation of primary");
                    if (!dup) {
                        LOG.warning("[AcmilSubcategoriaStep] COD=" + r.cod + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "subcategoria COD=" + r.cod + " -> " + e.getMessage());
                        contarErros(ctx, 1);
                    }
                    /* duplicado: ignora silenciosamente */
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo subcategoria: " + e.getMessage(), e);
        } finally { close(pst); }

        // Relê subcategoria e casa por (id_categoria + nome UPPER) → subcategoria.id
        // (robusto a duplicados/nomes homônimos em grupos distintos).
        Map<String, Integer> subByKey = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, id_categoria, nome FROM lc_sistemas.subcategoria");
            while (rm.next()) {
                String n = rm.getString("nome");
                if (n == null) continue;
                subByKey.put(rm.getInt("id_categoria") + "|" + n.trim().toUpperCase(), rm.getInt("id"));
            }
        } catch (SQLException e) { LOG.warning("[AcmilSubcategoriaStep] releitura subcategoria: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        Map<String, Integer> mapaSubcat  = new HashMap<>(); // COD(sub) → subcategoria.id
        Map<String, Integer> mapaSubToCat = new HashMap<>(); // COD(sub) → categoria.id (grupo pai)
        for (SubRow r : rows) {
            Integer subId = subByKey.get(r.catId + "|" + r.nomeFit.trim().toUpperCase());
            if (subId != null) mapaSubcat.put(r.cod, subId);
            mapaSubToCat.put(r.cod, r.catId);
        }

        ctx.put("mapaSubcatAcmil", mapaSubcat);
        ctx.put("mapaSubToCatAcmil", mapaSubToCat);
        contarInseridos(ctx, ins);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaStr(MigracaoContext ctx, String chave) {
        Map<String, Integer> m = (Map<String, Integer>) ctx.get(chave);
        return m != null ? m : new HashMap<>();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "rollback AcmilSubcategoriaStep");
    }
}

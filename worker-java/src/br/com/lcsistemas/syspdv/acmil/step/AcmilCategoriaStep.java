package br.com.lcsistemas.syspdv.acmil.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * ACMIL (Firebird TB_GRUPO) → lc_sistemas.categoria — nível 1 da hierarquia.
 *
 * <p>DECISÃO (dois níveis): a origem ACMIL tem GRUPO (TB_GRUPO) e SUBGRUPO (TB_SUBGRUPO,
 * ligado ao grupo via CODGRU); o produto liga-se ao SUBGRUPO ({@code TB_PRODUTO.CODSUB =
 * TB_SUBGRUPO.COD}). O destino LC possui AMBAS as FKs em {@code produto} ({@code id_categoria}
 * e {@code id_subcategoria}). Portanto mapeamos <b>GRUPO → categoria</b> aqui e
 * <b>SUBGRUPO → subcategoria</b> no {@link AcmilSubcategoriaStep}.
 *
 * <p>DESTINO: colunas conferidas em banco_novo.sql — {@code categoria(nome, comissao,
 * pode_gourmet, datahora_alteracao, ativo)}.
 *
 * <p>Monta ctx["mapaGrupoCatAcmil"]: TB_GRUPO.COD (String) → categoria.id.
 */
public class AcmilCategoriaStep extends StepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        // TB_GRUPO: COD → GRUPO (nome do grupo). NÃO filtra nomes genéricos ("GERAL"/"OUTROS"):
        // o grupo GERAL é válido e tem produtos.
        Map<String, String> grupoNome = new HashMap<>(); // COD(grupo) → nome UPPER fit(45)
        Statement sgru = null; ResultSet rgru = null;
        try {
            sgru = fb.createStatement();
            rgru = sgru.executeQuery("SELECT COD, GRUPO FROM TB_GRUPO WHERE GRUPO IS NOT NULL");
            while (rgru.next()) {
                String g = rgru.getString("GRUPO");
                if (g == null || g.trim().isEmpty()) continue;
                grupoNome.put(String.valueOf(rgru.getInt("COD")), fit(g.trim(), 45).toUpperCase());
            }
        } catch (SQLException e) { LOG.warning("[AcmilCategoriaStep] TB_GRUPO: " + e.getMessage()); }
        finally { close(rgru); close(sgru); }

        // Insere nomes distintos.
        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, 0.000, 'SIM', CURRENT_TIMESTAMP, 1)");
            java.util.Set<String> vistos = new java.util.HashSet<>();
            for (String nome : grupoNome.values()) {
                if (nome.isEmpty() || !vistos.add(nome)) continue;
                pst.setString(1, nome);
                try {
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    String m = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
                    boolean dup = m.contains("duplicat") || m.contains("unique")
                        || m.contains("primary key") || m.contains("violation of primary");
                    if (!dup) { // erro inesperado: não some com a FK do produto silenciosamente
                        LOG.warning("[AcmilCategoriaStep] nome=" + nome + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "categoria " + nome + " -> " + e.getMessage());
                        contarErros(ctx, 1);
                    }
                    /* duplicado: ignora silenciosamente (comportamento atual) */
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo categoria: " + e.getMessage(), e);
        } finally { close(pst); }

        // nome(upper) → categoria.id
        Map<String, Integer> catByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rm.next()) { String n = rm.getString(2); if (n != null) catByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[AcmilCategoriaStep] catByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // TB_GRUPO.COD → categoria.id
        Map<String, Integer> mapa = new HashMap<>();
        for (Map.Entry<String, String> e : grupoNome.entrySet()) {
            Integer catId = catByNome.get(e.getValue());
            if (catId != null) mapa.put(e.getKey(), catId);
        }

        ctx.put("mapaGrupoCatAcmil", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback AcmilCategoriaStep");
    }
}

package br.com.lcsistemas.syspdv.excel.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.excel.ExcelValores;

import java.sql.*;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * EXCEL (campo "subcategoria" dos registros) &rarr; {@code lc_sistemas.subcategoria}.
 *
 * <p>O relatório que o cliente exporta costuma ter grupo <b>e</b> subgrupo (no cadastro de
 * referência, 27 grupos e 53 subgrupos). Até aqui a subcategoria era descartada e o produto
 * chegava ao LC sem ela.
 *
 * <p>Todas entram sob a categoria 1: a planilha não diz a que grupo cada subgrupo pertence —
 * cada linha traz os dois nomes soltos, e inventar a hierarquia a partir da primeira ocorrência
 * inverteria a árvore no primeiro produto fora do padrão.
 *
 * <p>Deixa o mapa nome(UPPER) &rarr; subcategoria.id em {@code ctx["mapaSubcategoriaExcel"]}.
 */
public class ExcelSubcategoriaStep extends StepBase {

    @Override public String getNome() { return "SubcategoriaStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, String>> regs = ctx.get("excelRegistros");
        if (regs == null) regs = Collections.emptyList();

        exec(my, "DELETE FROM lc_sistemas.subcategoria WHERE id > 1");

        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.subcategoria(id_categoria, nome, " +
                "datahora_alteracao, ativo) VALUES (1, ?, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            for (Map<String, String> r : regs) {
                String nome = fit(ExcelValores.campo(r, "subcategoria"), 45);
                if (nome.isEmpty()) continue;
                String key = nome.toUpperCase();
                if (!vistos.add(key)) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo subcategoria: " + e.getMessage(), e);
        } finally { close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.subcategoria");
            while (rm.next()) {
                String n = rm.getString(2);
                if (n != null) mapa.put(n.trim().toUpperCase(), rm.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[ExcelSubcategoriaStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put("mapaSubcategoriaExcel", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.subcategoria WHERE id > 1", "rollback ExcelSubcategoriaStep");
    }
}

package br.com.lcsistemas.syspdv.digisat.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * DIGISAT — pré-carrega os mapas de CST/CSOSN e CFOP do destino (lookups nacionais).
 *
 * <p>Não insere dados. Constrói em ctx (consumidos pelo {@link DigisatProdutoStep}):
 * <ul>
 *   <li>{@code mapaCstA}: codigotributario → id (tabela='A', Regime Normal)</li>
 *   <li>{@code mapaCstB}: codigotributario → id (tabela='B', Simples Nacional ⇒ CSOSN)</li>
 *   <li>{@code mapaCfopDigisat}: codigocfop → id</li>
 * </ul>
 *
 * <p>Decisão aprovada (Simples Nacional / UF=PA): o produto usa o CSOSN do perfil
 * {@code contribuinte_simples_nacional_*}, resolvido contra a tabela B.
 */
public class DigisatCstCfopStep extends StepBase {

    @Override public String getNome() { return "CstCfopStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaCstA = new HashMap<>();
        Map<String, Integer> mapaCstB = new HashMap<>();
        Map<String, Integer> mapaCfop = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                int id = rs.getInt(1);
                String cod = rs.getString(2);
                String tab = rs.getString(3);
                if (cod == null) continue;
                cod = cod.trim();
                if ("A".equalsIgnoreCase(tab))      mapaCstA.put(cod, id);
                else if ("B".equalsIgnoreCase(tab)) mapaCstB.put(cod, id);
            }
            close(rs);

            rs = st.executeQuery("SELECT id, codigocfop FROM lc_sistemas.cfop");
            while (rs.next()) {
                String cod = rs.getString(2);
                if (cod != null) mapaCfop.put(cod.trim().replaceAll("[^0-9]", ""), rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst/cfop: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        ctx.put("mapaCstA", mapaCstA);
        ctx.put("mapaCstB", mapaCstB);
        ctx.put("mapaCfopDigisat", mapaCfop);
        LOG.info("[DigisatCstCfopStep] CST-A=" + mapaCstA.size()
            + " CST-B=" + mapaCstB.size() + " CFOP=" + mapaCfop.size());
        contarInseridos(ctx, 0);
    }
}

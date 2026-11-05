package br.com.lcsistemas.syspdv.supernet.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * SUPERNET — pré-carrega as tabelas de CST e de CFOP do destino. Não insere nada.
 *
 * <p>Deixa em ctx, para o {@link SupernetProdutoStep}:
 * <ul>
 *   <li>{@code mapaCstASupernet}: codigotributario &rarr; id, tabela 'A' (CST / Regime Normal)</li>
 *   <li>{@code mapaCstBSupernet}: codigotributario &rarr; id, tabela 'B' (CSOSN / Simples)</li>
 *   <li>{@code mapaCfopSupernet}: id do CFOP &rarr; ele mesmo, só para conferir que o
 *       {@link SupernetTributacao#CFOP_PADRAO} existe neste banco antes de amarrar 6 mil
 *       produtos nele</li>
 * </ul>
 */
public class SupernetCstCfopStep extends StepBase {

    static final String CHAVE_A    = "mapaCstASupernet";
    static final String CHAVE_B    = "mapaCstBSupernet";
    static final String CHAVE_CFOP = "cfopValidoSupernet";

    @Override public String getNome() { return "CstCfopStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaA = new HashMap<String, Integer>();
        Map<String, Integer> mapaB = new HashMap<String, Integer>();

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
                if ("A".equalsIgnoreCase(tab))      mapaA.put(cod, Integer.valueOf(id));
                else if ("B".equalsIgnoreCase(tab)) mapaB.put(cod, Integer.valueOf(id));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        boolean cfopOk = false;
        Statement sc = null; ResultSet rc = null;
        try {
            sc = my.createStatement();
            rc = sc.executeQuery("SELECT id FROM lc_sistemas.cfop WHERE id = "
                + SupernetTributacao.CFOP_PADRAO);
            cfopOk = rc.next();
        } catch (SQLException e) {
            LOG.warning("[SupernetCstCfopStep] erro lendo lc_sistemas.cfop: " + e.getMessage());
        } finally { close(rc); close(sc); }

        if (!cfopOk) {
            LOG.warning("[SupernetCstCfopStep] CFOP " + SupernetTributacao.CFOP_PADRAO
                + " nao existe no destino — o produto vai sair sem CFOP.");
        }

        ctx.put(CHAVE_A, mapaA);
        ctx.put(CHAVE_B, mapaB);
        ctx.put(CHAVE_CFOP, Boolean.valueOf(cfopOk));
        LOG.info("[SupernetCstCfopStep] CST-A=" + mapaA.size() + " CST-B=" + mapaB.size()
            + " cfop" + SupernetTributacao.CFOP_PADRAO + "=" + cfopOk);
        contarInseridos(ctx, 0);
    }
}

package br.com.lcsistemas.syspdv.lestore.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * LE STORE — pré-carrega as tabelas de CST do destino. Não insere nada.
 *
 * <p>Deixa em ctx, para o {@link LestoreProdutoStep}:
 * <ul>
 *   <li>{@code mapaCstALestore}: codigotributario &rarr; id, tabela 'A' (CST / Regime Normal)</li>
 *   <li>{@code mapaCstBLestore}: codigotributario &rarr; id, tabela 'B' (CSOSN / Simples)</li>
 *   <li>{@code codigosCstLestore}: todo codigotributario das DUAS tabelas — é contra esse
 *       conjunto que o de-para pergunta se o código da origem existe (ver
 *       {@link LestoreTributacao})</li>
 * </ul>
 */
public class LestoreCstCfopStep extends StepBase {

    static final String CHAVE_A      = "mapaCstALestore";
    static final String CHAVE_B      = "mapaCstBLestore";
    static final String CHAVE_TODOS  = "codigosCstLestore";

    @Override public String getNome() { return "CstCfopStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaA = new HashMap<String, Integer>();
        Map<String, Integer> mapaB = new HashMap<String, Integer>();
        Set<String> todos = new HashSet<String>();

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
                todos.add(cod);
                if ("A".equalsIgnoreCase(tab))      mapaA.put(cod, Integer.valueOf(id));
                else if ("B".equalsIgnoreCase(tab)) mapaB.put(cod, Integer.valueOf(id));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        ctx.put(CHAVE_A, mapaA);
        ctx.put(CHAVE_B, mapaB);
        ctx.put(CHAVE_TODOS, todos);
        LOG.info("[LestoreCstCfopStep] CST-A=" + mapaA.size() + " CST-B=" + mapaB.size()
            + " codigos=" + todos.size());
        contarInseridos(ctx, 0);
    }
}

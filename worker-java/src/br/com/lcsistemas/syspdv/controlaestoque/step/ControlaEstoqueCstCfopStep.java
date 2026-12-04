package br.com.lcsistemas.syspdv.controlaestoque.step;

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
 * CONTROLA ESTOQUE — pré-carrega os mapas de CST do destino ({@code lc_sistemas.cst}).
 *
 * <p>A escolha da tabela ('A' para NORMAL, 'B' para SIMPLES) e a resolução por produto
 * ficam no {@link ControlaEstoqueProdutoStep}, que lê o regime de
 * {@code ctx.getConfig().getRegimeTributario()}.
 */
public class ControlaEstoqueCstCfopStep extends StepBase {

    static final String CHAVE_CST_A = "mapaCstAControlaEstoque";
    static final String CHAVE_CST_B = "mapaCstBControlaEstoque";

    @Override public String getNome() { return "CstCfopStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaCstA = new HashMap<String, Integer>();
        Map<String, Integer> mapaCstB = new HashMap<String, Integer>();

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
                if ("A".equals(tab))      mapaCstA.put(cod, id);
                else if ("B".equals(tab)) mapaCstB.put(cod, id);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        ctx.put(CHAVE_CST_A, mapaCstA);
        ctx.put(CHAVE_CST_B, mapaCstB);
        LOG.info("[ControlaEstoqueCstCfopStep] CST-A=" + mapaCstA.size() + " CST-B=" + mapaCstB.size());
        contarInseridos(ctx, 0);
    }
}

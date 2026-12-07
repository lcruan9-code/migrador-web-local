package br.com.lcsistemas.syspdv.facile.step;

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
 * FACILE — pré-carrega os mapas de CST e de CFOP do <b>destino</b>
 * ({@code lc_sistemas.cst} e {@code lc_sistemas.cfop}).
 *
 * <p>A escolha da tabela ('A' para NORMAL, 'B' para SIMPLES) e a decisão por produto ficam
 * no {@link FacileProdutoStep}, que lê o regime de
 * {@code ctx.getConfig().getRegimeTributario()} (CONTRATO §5).
 *
 * <p>Só o CST precisa de mapa. O CFOP não: 289 (venda) e 355 (ST) já são os <b>ids</b> das
 * linhas correspondentes em {@code lc_sistemas.cfop}, e vão direto para {@code id_cfop} —
 * é como o GDOOR, o HOST/HOTLINE e o AGILIZE fazem. Diferente da maioria, porém, aqui o
 * CFOP <b>não é constante</b>: o Facile tem substituição tributária de verdade (CSOSN 500
 * em 434 produtos), então os dois valores aparecem na mesma migração.
 */
public class FacileCstCfopStep extends StepBase {

    /** Código do CST/CSOSN (tabela 'A', regime NORMAL) → id. */
    static final String CHAVE_CST_A  = "mapaCstAFacile";
    /** Código do CSOSN (tabela 'B', regime SIMPLES) → id. */
    static final String CHAVE_CST_B  = "mapaCstBFacile";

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
                if      ("A".equals(tab)) mapaCstA.put(cod, Integer.valueOf(id));
                else if ("B".equals(tab)) mapaCstB.put(cod, Integer.valueOf(id));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        ctx.put(CHAVE_CST_A, mapaCstA);
        ctx.put(CHAVE_CST_B, mapaCstB);
        LOG.info("[FacileCstCfopStep] CST-A=" + mapaCstA.size()
            + " CST-B=" + mapaCstB.size());
        contarInseridos(ctx, 0);
    }
}

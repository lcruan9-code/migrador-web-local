package br.com.lcsistemas.syspdv.suportewere.step;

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
 * Carrega os dois dicionários de CST do destino: {@code codigotributario → id}.
 *
 * <p>Não insere nada — a tabela {@code lc_sistemas.cst} já vem pronta no schema. O step
 * existe porque {@code produto.id_cst} é <b>chave estrangeira</b>, não o número do CST:
 * gravar o 60 da origem direto apontaria para um CST qualquer de id 60.
 *
 * <p>A tabela 'A' é o CST (regime NORMAL) e a 'B' é o CSOSN (SIMPLES). Qual das duas vale
 * é decisão do <b>regime informado no portal</b>, nunca heurística — quem resolve por linha
 * é o {@link SwProdutoStep}.
 */
public class SwCstCfopStep extends StepBase {

    @Override public String getNome() { return "CstCfopStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        Map<String, Integer> a = new HashMap<String, Integer>();
        Map<String, Integer> b = new HashMap<String, Integer>();

        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = SwUtil.s(rs.getString("codigotributario"));
                String tab = SwUtil.s(rs.getString("tabela")).toUpperCase();
                Integer id = Integer.valueOf(rs.getInt("id"));
                if (cod.isEmpty()) continue;
                if ("A".equals(tab))      a.put(cod, id);
                else if ("B".equals(tab)) b.put(cod, id);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        ctx.put(SwUtil.MAPA_CST_A, a);
        ctx.put(SwUtil.MAPA_CST_B, b);
        LOG.info("[SwCstCfopStep] CST-A=" + a.size() + " CSOSN-B=" + b.size());
        contarInseridos(ctx, 0);
    }
}

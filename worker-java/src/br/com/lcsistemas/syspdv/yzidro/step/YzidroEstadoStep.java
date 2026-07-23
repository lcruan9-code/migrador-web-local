package br.com.lcsistemas.syspdv.yzidro.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;

/**
 * YZIDRO (Postgres) — PECULIARIDADE ##1: resolve o ESTADO da empresa para a tributação.
 *
 * <p>A tributação fica em {@code classificacao_fiscal} filtrada por {@code es_codigo}.
 * O {@code es_codigo} é resolvido a partir da <b>UF selecionada na tela</b>
 * (config.clienteUf) casando com {@code public.estado.descricao} (que guarda a sigla da UF).
 * Resultado guardado em ctx["esCodigoYzidro"] e usado pelo YzidroProdutoStep.
 */
public class YzidroEstadoStep extends StepBase {

    @Override public String getNome() { return "EstadoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        String uf = ctx.getConfig().getClienteUf();
        if (uf == null) uf = "";
        uf = uf.trim().toUpperCase();

        int esCodigo = -1;
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT es_codigo, trim(descricao) AS uf FROM public.estado");
            while (rs.next()) {
                String d = rs.getString("uf");
                if (d != null && d.trim().toUpperCase().equals(uf)) { esCodigo = rs.getInt("es_codigo"); break; }
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo public.estado: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        ctx.put("esCodigoYzidro", esCodigo);
        if (esCodigo > 0) {
            LOG.info("[YzidroEstadoStep] Estado da tributação: UF=" + uf + " → es_codigo=" + esCodigo);
        } else {
            LOG.warning("[YzidroEstadoStep] UF '" + uf + "' não encontrada em public.estado — tributação ficará vazia.");
            guardarAmostraErro(ctx, "UF '" + uf + "' não encontrada em estado.descricao — escolha a UF correta na tela.");
        }
        contarInseridos(ctx, 0);
    }
}

package br.com.lcsistemas.syspdv.digisat.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * DIGISAT (MySQL produtos_servicos_empresa.codigo_especificador_substituicao_tributaria)
 * → lookup lc_sistemas.cest.
 *
 * <p>A tabela {@code cest} do destino é nacional e já vem pré-carregada (1.254 linhas).
 * NÃO se insere CEST; este step apenas monta o mapa {@code cest → id} em
 * {@code ctx.put("mapaCestDigisat", …)}, consumido pelo {@link DigisatProdutoStep}.
 *
 * <p>Decisão aprovada: CEST ausente no destino ⇒ fallback id_cest = NULL (não falha).
 */
public class DigisatCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rs.next()) {
                String cest = rs.getString(2);
                if (cest != null) mapa.put(cest.trim().replaceAll("[^0-9]", ""), rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        ctx.put("mapaCestDigisat", mapa);
        LOG.info("[DigisatCestStep] CEST=" + mapa.size());
        contarInseridos(ctx, 0);
    }
}

package br.com.lcsistemas.syspdv.digisat.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * DIGISAT (MySQL produtos_servicos_empresa.ncm_nbs_codigo) → lookup lc_sistemas.ncm.
 *
 * <p>A tabela {@code ncm} do destino é nacional e já vem pré-carregada (10.451 linhas).
 * NÃO se insere NCM; este step apenas monta o mapa {@code codigo → id} em
 * {@code ctx.put("mapaNcmDigisat", …)}, consumido pelo {@link DigisatProdutoStep}
 * para preencher {@code produto.id_ncm}.
 *
 * <p>Helpers herdados de StepBase: fit, guardarAmostraErro, contarInseridos/Erros.
 */
public class DigisatNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rs.next()) {
                String cod = rs.getString(2);
                if (cod != null) mapa.put(cod.trim().replaceAll("[^0-9]", ""), rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        ctx.put("mapaNcmDigisat", mapa);
        LOG.info("[DigisatNcmStep] NCM=" + mapa.size());
        contarInseridos(ctx, 0);
    }
}

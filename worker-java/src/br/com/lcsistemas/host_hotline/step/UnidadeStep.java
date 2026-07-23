package br.com.lcsistemas.host_hotline.step;

import br.com.lcsistemas.host_hotline.core.MigracaoContext;
import br.com.lcsistemas.host_hotline.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * HOST-HOTLINE (MySQL host.produtos) -> lc_sistemas.unidade
 *
 * Le unidades unicas de produtos.unidade_comecial. Nao remove as 36 pre-existentes.
 * Insere apenas as que nao existem. Usa fator_conversao = IF(fator=0, 1, fator).
 * Salva mapaUnidade: descricao(upper) -> id em ctx para uso no ProdutoStep.
 */
public class UnidadeStep extends StepBase {

    @Override
    public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");

        // Unidades ja existentes no destino
        Set<String> existentes = new HashSet<String>();
        Statement stMy0 = null; ResultSet rsMy0 = null;
        try {
            stMy0 = my.createStatement();
            rsMy0 = stMy0.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rsMy0.next()) {
                String d = rsMy0.getString(1);
                if (d != null) existentes.add(d.trim().toUpperCase());
            }
        } catch (SQLException e) {
            LOG.warning("[UnidadeStep] Erro lendo unidades existentes: " + e.getMessage());
        } finally { close(rsMy0); close(stMy0); }

        int ins = 0;
        PreparedStatement pst = null;
        Statement stFb = null;
        ResultSet rs = null;

        try {
            stFb = fb.createStatement();
            // Pega unidade e fator mais comum (primeiro nao-nulo por unidade)
            rs   = stFb.executeQuery(
                "SELECT unidade_comecial, " +
                "MIN(CASE WHEN fator = 0 OR fator IS NULL THEN 1 ELSE fator END) AS fator_val " +
                "FROM PRODUTOS WHERE CHAR_LENGTH(TRIM(unidade_comecial)) >= 1 " +
                "GROUP BY unidade_comecial");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, '', ?, NOW(), 1)");

            while (rs.next()) {
                String und   = rs.getString(1);
                double fator = rs.getDouble(2);
                if (und == null || und.trim().isEmpty()) continue;
                String undT = und.trim();
                if (existentes.contains(undT.toUpperCase())) continue;

                // descricao limitada a 6 — >6 quebra a tela de produtos (não alterar o schema)
                pst.setString(1, undT.length() > 6 ? undT.substring(0, 6) : undT);
                pst.setDouble(2, fator == 0 ? 1.0 : fator);
                try {
                    pst.executeUpdate();
                    ins++;
                    existentes.add(undT.toUpperCase());
                } catch (SQLException e) {
                    LOG.warning("[UnidadeStep] Erro inserindo unidade '" + undT + "': " + e.getMessage());
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidades do host: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        // Mapa completo descricao(upper) -> id_unidade
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement stMy = null; ResultSet rsMy = null;
        try {
            stMy = my.createStatement();
            rsMy = stMy.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rsMy.next()) {
                String desc = rsMy.getString(2);
                if (desc != null) mapa.put(desc.trim().toUpperCase(), rsMy.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[UnidadeStep] Erro lendo mapa unidade: " + e.getMessage());
        } finally { close(rsMy); close(stMy); }

        ctx.setMapaUnidade(mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback UnidadeStep");
    }
}

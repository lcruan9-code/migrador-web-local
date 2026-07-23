package br.com.lcsistemas.syspdv.sgbr.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * SGBR (Firebird TESTOQUE.unidade) → lc_sistemas.unidade
 * Salva mapaUnidade: descricao_upper → id
 */
public class SgbrUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = 1", "reset AI unidade");

        Map<String, Integer> mapa = new HashMap<String, Integer>();
        int ins = 0;
        Statement stFb = null; ResultSet rs = null;
        PreparedStatement pst = null;

        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(
                "SELECT DISTINCT unidade FROM TESTOQUE " +
                "WHERE unidade IS NOT NULL AND CHAR_LENGTH(TRIM(unidade)) >= 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String und = rs.getString(1);
                if (und == null || und.trim().isEmpty()) continue;
                und = und.trim();
                String key = und.toUpperCase();
                if (mapa.containsKey(key)) continue;

                try {
                    // descricao limitada a 6 — >6 quebra a tela de produtos (não alterar o schema)
                    pst.setString(1, fit(und, 6));
                    pst.setString(2, "");
                    pst.setDouble(3, 1.0);
                    pst.setTimestamp(4, new Timestamp(System.currentTimeMillis()));
                    pst.setInt(5, 1);
                    pst.executeUpdate();
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) mapa.put(key, gk.getInt(1));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    // pode duplicar se já existia (id <= 36) — tenta buscar o existente
                    try {
                        PreparedStatement ps2 = my.prepareStatement(
                            "SELECT id FROM lc_sistemas.unidade WHERE descricao = ? LIMIT 1");
                        ps2.setString(1, fit(und, 6));
                        ResultSet rs2 = ps2.executeQuery();
                        if (rs2.next()) mapa.put(key, rs2.getInt(1));
                        close(rs2); close(ps2);
                    } catch (SQLException ignored) {}
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TESTOQUE.unidade: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        ctx.setMapaUnidade(mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback SgbrUnidadeStep");
    }
}

package br.com.lcsistemas.syspdv.moderniza.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * MODERNIZA (SQL Server dbo.unidade_medida) → lc_sistemas.unidade
 *
 * <p>SCRIPT MODERNIZA (linhas 9-24 do .txt): insere {@code sigla} (upper, para casar por
 * collation case-insensitive do MySQL) como {@code descricao}, {@code nome} = nome da
 * unidade_medida, {@code fator_conversao} = 1, só para siglas ainda não cadastradas nas
 * unidades fixas (id&lt;=36). Depois resolve {@code produto.id_unidade_medida →
 * unidade_medida.id_unidade_medida → unidade_medida.sigla → unidade.id} (join por
 * descricao=sigla). Aqui o mapa é direto: {@code id_unidade_medida (origem) → unidade.id}.
 */
public class ModernizaUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = 37", "reset AI unidade");

        Set<String> jaExistem = new HashSet<>();
        Statement sf = null; ResultSet rf = null;
        try {
            sf = my.createStatement();
            rf = sf.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rf.next()) { String d = rf.getString(1); if (d != null) jaExistem.add(d.trim().toUpperCase()); }
        } catch (SQLException e) { LOG.warning("[ModernizaUnidadeStep] fixas: " + e.getMessage()); }
        finally { close(rf); close(sf); }

        // id_unidade_medida (origem) → sigla (upper, fit 10)
        Map<Integer, String> siglaPorId = new HashMap<>();
        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT id_unidade_medida, sigla, nome FROM dbo.unidade_medida");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, ?, 1, CURRENT_TIMESTAMP, 1)");

            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                int idUnidadeMedida = rs.getInt("id_unidade_medida");
                String sigla = s(rs.getString("sigla"));
                String nome  = s(rs.getString("nome"));
                if (sigla.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                String desc = fit(sigla.toUpperCase(), 10);
                siglaPorId.put(idUnidadeMedida, desc);

                if (jaExistem.contains(desc) || !vistos.add(desc)) continue;
                pst.setString(1, desc);
                pst.setString(2, fit(nome, 30));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.unidade_medida: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // descricao(upper) → unidade.id
        Map<String, Integer> uniByDesc = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) { String d = rm.getString(2); if (d != null) uniByDesc.put(d.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[ModernizaUnidadeStep] uniByDesc: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // id_unidade_medida (origem) → unidade.id (via sigla)
        Map<Integer, Integer> mapa = new HashMap<>();
        for (Map.Entry<Integer, String> e : siglaPorId.entrySet()) {
            Integer uniId = uniByDesc.get(e.getValue());
            if (uniId != null) mapa.put(e.getKey(), uniId);
        }

        ctx.put("mapaUnidadeModerniza", mapa);
        contarInseridos(ctx, ins);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback ModernizaUnidadeStep");
    }
}

package br.com.lcsistemas.syspdv.hiper.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * HIPER (SQL Server dbo.unidade_medida) → lc_sistemas.unidade
 *
 * <p>SCRIPT.txt (linhas 116-131): descricao=sigla, nome=nome, length(sigla)&gt;=1, NÃO
 * duplicar as fixas (id&lt;=36). O produto resolve id_unidade via
 * {@code unidade_medida.id_unidade_medida = produto.id_unidade_medida} depois
 * {@code unidade.descricao = unidade_medida.sigla}. Monta ctx["mapaUnidadeHiper"]:
 * id_unidade_medida (String) → unidade.id.
 */
public class HiperUnidadeStep extends StepBase {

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
        } catch (SQLException e) { LOG.warning("[HiperUnidadeStep] fixas: " + e.getMessage()); }
        finally { close(rf); close(sf); }

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT LTRIM(RTRIM(sigla)) AS sigla, LTRIM(RTRIM(nome)) AS nome FROM dbo.unidade_medida " +
                "WHERE LEN(LTRIM(RTRIM(ISNULL(sigla,'')))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, ?, 1.000, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String sigla = fit(rs.getString("sigla"), 10).toUpperCase();
                String nome  = fit(rs.getString("nome"), 30);
                if (sigla.isEmpty() || jaExistem.contains(sigla) || !vistos.add(sigla)) continue;
                pst.setString(1, sigla);
                pst.setString(2, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidade_medida: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // descricao(upper) → unidade.id
        Map<String, Integer> uniByDesc = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) { String d = rm.getString(2); if (d != null) uniByDesc.put(d.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[HiperUnidadeStep] uniByDesc: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // id_unidade_medida → unidade.id (via sigla)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = ms.createStatement();
            rg = sg.executeQuery(
                "SELECT CAST(id_unidade_medida AS VARCHAR(30)) AS id, sigla FROM dbo.unidade_medida WHERE sigla IS NOT NULL");
            while (rg.next()) {
                String id = rg.getString(1);
                String sigla = fit(rg.getString(2), 10).toUpperCase();
                Integer uniId = uniByDesc.get(sigla);
                if (id != null && uniId != null) mapa.put(id.trim(), uniId);
            }
        } catch (SQLException e) { LOG.warning("[HiperUnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaUnidadeHiper", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback HiperUnidadeStep");
    }
}

package br.com.lcsistemas.syspdv.rm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * RM SISTEMAS (SQL Server dbo.tab_estoque.unidadeestoque) → lc_sistemas.unidade
 *
 * <p>SCRIPT RM: CORREÇÃO primeiro — unidadeestoque em uma lista de valores-lixo
 * ('45','6','90','U','UN1','w',',','.','%','1]O65','3','1','5','7    ','7898061700136')
 * vira 'UN'. Depois insere distinct(descricao corrigida) para as que ainda não existem
 * na unidade (preserva as fixas id&lt;=36), fator_conversao=1. Monta ctx["mapaUnidadeRm"]:
 * unidadeestoque (valor ORIGINAL) → unidade.id (da descricao corrigida).
 */
public class RmUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    /** Lista de valores-lixo do SCRIPT que devem virar 'UN'. */
    private static final Set<String> LIXO = new HashSet<>(java.util.Arrays.asList(
        "45", "6", "90", "U", "UN1", "W", ",", ".", "%", "1]O65", "3", "1", "5", "7", "7898061700136"));

    /** Aplica a correção do SCRIPT: valores-lixo → 'UN'; senão upper/trim. */
    static String corrigir(String raw) {
        if (raw == null) return "UN";
        String d = raw.trim().toUpperCase();
        if (d.isEmpty()) return "UN";
        if (LIXO.contains(d)) return "UN";
        return d;
    }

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
        } catch (SQLException e) { LOG.warning("[RmUnidadeStep] fixas: " + e.getMessage()); }
        finally { close(rf); close(sf); }

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT DISTINCT CAST(unidadeestoque AS VARCHAR(30)) AS u FROM dbo.tab_estoque WHERE unidadeestoque IS NOT NULL");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, '', 1, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String desc = fit(corrigir(rs.getString("u")), 10);
                if (desc.isEmpty() || jaExistem.contains(desc) || !vistos.add(desc)) continue;
                pst.setString(1, desc);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tab_estoque.unidadeestoque: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // descricao(upper) → unidade.id
        Map<String, Integer> uniByDesc = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) { String d = rm.getString(2); if (d != null) uniByDesc.put(d.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[RmUnidadeStep] uniByDesc: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // unidadeestoque ORIGINAL → unidade.id (via descricao corrigida)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = ms.createStatement();
            rg = sg.executeQuery("SELECT DISTINCT CAST(unidadeestoque AS VARCHAR(30)) AS u FROM dbo.tab_estoque WHERE unidadeestoque IS NOT NULL");
            while (rg.next()) {
                String orig = rg.getString("u");
                if (orig == null) continue;
                String desc = fit(corrigir(orig), 10);
                Integer uniId = uniByDesc.get(desc);
                if (uniId != null) mapa.put(orig.trim(), uniId);
            }
        } catch (SQLException e) { LOG.warning("[RmUnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaUnidadeRm", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback RmUnidadeStep");
    }
}

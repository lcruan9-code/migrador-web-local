package br.com.lcsistemas.syspdv.esystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * ESYSTEM (SQL Server dbo.unidade) → lc_sistemas.unidade
 *
 * <p>SCRIPT.txt (linhas 50-84): sanea descricao (remove ´; lixo/tamanho grande → 'UN'),
 * insere upper(descricao) com fator_conversao=IF(fator=0,1,fator), NÃO duplica as fixas
 * (id&lt;=36). O produto resolve id_unidade via {@code unidade.cdund = produto.unvenda} depois
 * {@code lc.unidade.descricao = unidade.descricao}. Monta ctx["mapaUnidadeEsystem"]:
 * cdund (String) → unidade.id.
 */
public class EsystemUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    /** Sanea a unidade: remove acento agudo; vazio, muito longa ou sem letras → 'UN'. */
    static String saneia(String raw) {
        if (raw == null) return "UN";
        String d = raw.replace("´", "").trim().toUpperCase();
        if (d.isEmpty() || d.length() > 6 || !d.matches(".*[A-Z].*")) return "UN";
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
        } catch (SQLException e) { LOG.warning("[EsystemUnidadeStep] fixas: " + e.getMessage()); }
        finally { close(rf); close(sf); }

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT descricao, fator FROM dbo.unidade");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, '', ?, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String desc = fit(saneia(rs.getString("descricao")), 10);
                double fator = rs.getDouble("fator");
                if (fator == 0 || Double.isNaN(fator)) fator = 1.0;
                if (desc.isEmpty() || jaExistem.contains(desc) || !vistos.add(desc)) continue;
                pst.setString(1, desc);
                pst.setDouble(2, fator);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // descricao(upper) → unidade.id
        Map<String, Integer> uniByDesc = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) { String d = rm.getString(2); if (d != null) uniByDesc.put(d.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[EsystemUnidadeStep] uniByDesc: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // cdund → unidade.id (via descricao saneada)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = ms.createStatement();
            rg = sg.executeQuery("SELECT CAST(cdund AS VARCHAR(30)) AS cdund, descricao FROM dbo.unidade");
            while (rg.next()) {
                String cdund = rg.getString(1);
                String desc = fit(saneia(rg.getString(2)), 10);
                Integer uniId = uniByDesc.get(desc);
                if (cdund != null && uniId != null) mapa.put(cdund.trim(), uniId);
            }
        } catch (SQLException e) { LOG.warning("[EsystemUnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaUnidadeEsystem", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback EsystemUnidadeStep");
    }
}

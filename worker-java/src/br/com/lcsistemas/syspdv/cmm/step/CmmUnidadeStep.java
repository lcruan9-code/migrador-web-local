package br.com.lcsistemas.syspdv.cmm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * CMM SISTEMAS (SQL Server dbo.Unidades) → lc_sistemas.unidade
 *
 * <p>SCRIPT (linhas 39-58): descricao = CodUni, exceto quando CodUni in ('002','003'),
 * caso em que descricao = primeiros 2 caracteres de Unidades.Unidade. nome = Unidade
 * (descrição completa). fator_conversao=1 fixo. Insere só o que ainda não existe em
 * lc_sistemas.unidade (preserva as 36 fixas). Também deriva {@code pode_fracionado} do
 * produto: 'S' quando {@code Unidades.decfracao > 0} (consumido pelo {@link CmmProdutoStep}).
 *
 * <p>Monta ctx["mapaUnidadeCmm"]: CodUni (original) → unidade.id, e
 * ctx["mapaDecfracaoCmm"]: CodUni → decfracao.
 */
public class CmmUnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    /** Descrição efetiva conforme SCRIPT: CodUni normalmente, exceto '002'/'003' → 2 primeiros chars de Unidade. */
    static String descricaoEfetiva(String coduni, String unidade) {
        String cu = coduni == null ? "" : coduni.trim();
        if ("002".equals(cu) || "003".equals(cu)) {
            String u = unidade == null ? "" : unidade.trim();
            return u.length() > 2 ? u.substring(0, 2) : u;
        }
        return cu;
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
        } catch (SQLException e) { LOG.warning("[CmmUnidadeStep] fixas: " + e.getMessage()); }
        finally { close(rf); close(sf); }

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT CodUni, Unidade FROM dbo.Unidades");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, ?, 1, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String coduni = rs.getString("CodUni");
                String unidade = rs.getString("Unidade");
                String desc = fit(descricaoEfetiva(coduni, unidade), 10).toUpperCase();
                if (desc.isEmpty() || jaExistem.contains(desc) || !vistos.add(desc)) continue;
                pst.setString(1, desc);
                pst.setString(2, fit(unidade, 45));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Unidades: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // descricao(upper) → unidade.id
        Map<String, Integer> uniByDesc = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) { String d = rm.getString(2); if (d != null) uniByDesc.put(d.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[CmmUnidadeStep] uniByDesc: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // CodUni ORIGINAL → unidade.id (via descricao efetiva) + CodUni → decfracao
        Map<String, Integer> mapa = new HashMap<>();
        Map<String, Integer> mapaDecfracao = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = ms.createStatement();
            rg = sg.executeQuery("SELECT CodUni, Unidade, decfracao FROM dbo.Unidades");
            while (rg.next()) {
                String coduni = rg.getString("CodUni");
                if (coduni == null) continue;
                String orig = coduni.trim();
                String desc = fit(descricaoEfetiva(coduni, rg.getString("Unidade")), 10).toUpperCase();
                Integer uniId = uniByDesc.get(desc);
                if (uniId != null) mapa.put(orig, uniId);
                mapaDecfracao.put(orig, rg.getInt("decfracao"));
            }
        } catch (SQLException e) { LOG.warning("[CmmUnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaUnidadeCmm", mapa);
        ctx.put("mapaDecfracaoCmm", mapaDecfracao);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback CmmUnidadeStep");
    }
}

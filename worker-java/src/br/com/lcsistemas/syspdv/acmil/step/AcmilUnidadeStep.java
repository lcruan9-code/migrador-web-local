package br.com.lcsistemas.syspdv.acmil.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * ACMIL (Firebird TB_UNIDADE) → lc_sistemas.unidade
 *
 * <p>ORIGEM: {@code TB_UNIDADE(COD, UNIDADE char40, SIGLA char2)}. Regra do mapeamento:
 * {@code descricao} = SIGLA (ou UNIDADE se sigla vazia), <b>SEMPRE truncada a 6 chars</b>;
 * {@code nome} = UNIDADE. NÃO duplica as fixas (id&lt;=36).
 *
 * <p>DESTINO: colunas conferidas em banco_novo.sql — {@code unidade(descricao, nome,
 * fator_conversao, datahora_alteracao, ativo)}.
 *
 * <p>Monta ctx["mapaUnidadeAcmil"]: TB_UNIDADE.COD (String) → unidade.id (via descricao).
 * O produto resolve id_unidade via {@code TB_PRODUTO.CODUNID = TB_UNIDADE.COD}.
 */
public class AcmilUnidadeStep extends StepBase {

    private static final int MAX_DESCRICAO = 6; // regra LC: truncar SEMPRE a 6 chars

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = 37", "reset AI unidade");

        Set<String> jaExistem = new HashSet<>();
        Statement sf = null; ResultSet rf = null;
        try {
            sf = my.createStatement();
            rf = sf.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rf.next()) { String d = rf.getString(1); if (d != null) jaExistem.add(d.trim().toUpperCase()); }
        } catch (SQLException e) { LOG.warning("[AcmilUnidadeStep] fixas: " + e.getMessage()); }
        finally { close(rf); close(sf); }

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT COD, UNIDADE, SIGLA FROM TB_UNIDADE");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, ?, 1.000, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String descricao = descricaoDe(rs.getString("SIGLA"), rs.getString("UNIDADE"));
                if (descricao.isEmpty() || jaExistem.contains(descricao) || !vistos.add(descricao)) continue;
                String nome = fit(rs.getString("UNIDADE"), 30);
                pst.setString(1, descricao);
                pst.setString(2, nome);
                try {
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    String m = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
                    boolean dup = m.contains("duplicat") || m.contains("unique")
                        || m.contains("primary key") || m.contains("violation of primary");
                    if (!dup) { // erro inesperado: não some com a FK do produto silenciosamente
                        LOG.warning("[AcmilUnidadeStep] descricao=" + descricao + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "unidade " + descricao + " -> " + e.getMessage());
                        contarErros(ctx, 1);
                    }
                    /* duplicado: ignora silenciosamente (comportamento atual) */
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TB_UNIDADE: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // descricao(upper) → unidade.id
        Map<String, Integer> uniByDesc = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) { String d = rm.getString(2); if (d != null) uniByDesc.put(d.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[AcmilUnidadeStep] uniByDesc: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // TB_UNIDADE.COD → unidade.id (via descricao)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = fb.createStatement();
            rg = sg.executeQuery("SELECT COD, UNIDADE, SIGLA FROM TB_UNIDADE");
            while (rg.next()) {
                String cod = String.valueOf(rg.getInt("COD"));
                String descricao = descricaoDe(rg.getString("SIGLA"), rg.getString("UNIDADE"));
                Integer uniId = uniByDesc.get(descricao);
                if (uniId != null) mapa.put(cod, uniId);
            }
        } catch (SQLException e) { LOG.warning("[AcmilUnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaUnidadeAcmil", mapa);
        contarInseridos(ctx, ins);
    }

    /** descricao = SIGLA (fallback UNIDADE), UPPER, truncada SEMPRE a 6 chars. */
    private static String descricaoDe(String sigla, String unidade) {
        String base = sigla != null ? sigla.trim() : "";
        if (base.isEmpty() && unidade != null) base = unidade.trim();
        return fit(base, MAX_DESCRICAO).toUpperCase();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback AcmilUnidadeStep");
    }
}

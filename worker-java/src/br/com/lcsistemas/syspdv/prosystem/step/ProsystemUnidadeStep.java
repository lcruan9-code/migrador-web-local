package br.com.lcsistemas.syspdv.prosystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * PROSYSTEM (MySQL prosystem.produto.unidade) → lc_sistemas.unidade
 *
 * <p>1 - SCRIPT.txt (linhas 39-55): CORREÇÃO primeiro — valores de unidade claramente
 * inválidos ('UN½','UN]','UNI','UUN','...','0','01','1','2','20','3','340','6','8') viram
 * 'UN'. Depois insere as descrições distintas que ainda não existem nas 36 unidades fixas
 * do LC (fator_conversao=1). O produto resolve id_unidade via
 * {@code unidade.descricao = produto.unidade(corrigido)}. Aqui montamos
 * {@code ctx.mapaUnidade}: DESCRICAO(upper) → unidade.id.
 */
public class ProsystemUnidadeStep extends StepBase {

    private static final Set<String> INVALIDAS = new HashSet<>(java.util.Arrays.asList(
        "UN½", "UN]", "UNI", "UUN", "...", "0", "01", "1", "2", "20", "3", "340", "6", "8"));

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = 37", "reset AI unidade");

        Set<String> jaExistem = new HashSet<>();
        Statement sf = null; ResultSet rf = null;
        try {
            sf = my.createStatement();
            rf = sf.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rf.next()) { String d = rf.getString(1); if (d != null) jaExistem.add(d.trim().toUpperCase()); }
        } catch (SQLException e) { LOG.warning("[ProsystemUnidadeStep] fixas: " + e.getMessage()); }
        finally { close(rf); close(sf); }

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT DISTINCT unidade FROM prosystem.produto WHERE unidade IS NOT NULL");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, '', 1.000, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String desc = corrigir(rs.getString(1));
                if (desc.isEmpty() || jaExistem.contains(desc) || !vistos.add(desc)) continue;
                pst.setString(1, fit(desc, 10));
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto.unidade: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) { String d = rm.getString(2); if (d != null) mapa.put(d.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[ProsystemUnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.setMapaUnidade(mapa);
        contarInseridos(ctx, ins);
    }

    /** replica a UPDATE de correção do .txt: valores da lista inválida → 'UN'; senão trim/upper. */
    static String corrigir(String raw) {
        if (raw == null) return "";
        String v = raw.trim();
        if (v.isEmpty()) return "";
        if (INVALIDAS.contains(v.toUpperCase())) return "UN";
        return v.toUpperCase();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback ProsystemUnidadeStep");
    }
}

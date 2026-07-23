package br.com.lcsistemas.syspdv.sti3.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * STI3 (MySQL sti3database.unidades_medidas) → lc_sistemas.unidade
 *
 * <p>SCRIPT.txt (linhas 39-53): insere upper(un_medida) como descricao e descricao (do
 * origem) como nome, fator_conversao=1, para as unidades que NÃO existem nas fixas
 * (id&lt;=36 — não duplicar descricao). Depois o produto resolve id_unidade via
 * {@code unidade.descricao = produtos.unidade}. Aqui montamos {@code ctx.mapaUnidade}:
 * DESCRICAO(upper) → unidade.id (para o produto casar por {@code produtos.unidade}).
 */
public class Sti3UnidadeStep extends StepBase {

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > 36");
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = 37", "reset AI unidade");

        // Descricoes fixas já existentes (id<=36) — não duplicar (SCRIPT: not in(select descricao ...))
        Set<String> jaExistem = new HashSet<>();
        Statement sf = null; ResultSet rf = null;
        try {
            sf = my.createStatement();
            rf = sf.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rf.next()) { String d = rf.getString(1); if (d != null) jaExistem.add(d.trim().toUpperCase()); }
        } catch (SQLException e) { LOG.warning("[Sti3UnidadeStep] fixas: " + e.getMessage()); }
        finally { close(rf); close(sf); }

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT un_medida, descricao FROM sti3database.unidades_medidas " +
                "WHERE un_medida IS NOT NULL AND TRIM(un_medida) <> ''");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, datahora_alteracao, ativo) " +
                "VALUES (?, ?, 1.000, CURRENT_TIMESTAMP, '1')");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String desc = fit(rs.getString(1), 10).toUpperCase();
                String nome = fit(rs.getString(2), 30);
                if (desc.isEmpty() || jaExistem.contains(desc) || !vistos.add(desc)) continue;
                pst.setString(1, desc);
                pst.setString(2, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo unidades_medidas: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // DESCRICAO(upper) → id (para o ProdutoStep casar por produtos.unidade)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) { String d = rm.getString(2); if (d != null) mapa.put(d.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[Sti3UnidadeStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.setMapaUnidade(mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > 36", "rollback Sti3UnidadeStep");
    }
}

package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * INTERAGE (Firebird TABGRU) → lc_sistemas.categoria
 *
 * <p>"2 - SCRIPT MAIS COMPLETO.txt" (linhas 69-85): insere distinct {@code nomgru} não vazio
 * (comprimento &gt; 1), excluindo placeholders 'DIVERSOS'/'PADRAO'/'GERAL', com
 * comissao=0.000 e pode_gourmet='SIM' fixos. Monta {@code ctx["mapaCategoriaInterage"]}:
 * TABGRU.codgru(int) → categoria.id, consumido pelo {@link InterageProdutoStep}
 * (produto.grupro → tabgru.codgru → categoria.nome).
 */
public class InterageCategoriaStep extends StepBase {

    private static final Set<String> PLACEHOLDERS = new HashSet<>(
        java.util.Arrays.asList("DIVERSOS", "PADRAO", "GERAL"));

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT NOMGRU FROM TABGRU WHERE CHAR_LENGTH(TRIM(NOMGRU)) > 1");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, 0.000, 'SIM', CURRENT_TIMESTAMP, 1)",
                Statement.RETURN_GENERATED_KEYS);

            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String nomeRaw = rs.getString(1);
                if (nomeRaw == null) continue;
                String nomeTrim = nomeRaw.trim();
                if (nomeTrim.isEmpty() || PLACEHOLDERS.contains(nomeTrim.toUpperCase())) continue;
                String nome = fit(nomeTrim, 45);
                if (!vistos.add(nome.toUpperCase())) continue;
                try {
                    pst.setString(1, nome);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[InterageCategoriaStep] nomgru=" + nomeTrim + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "categoria nomgru=" + nomeTrim + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABGRU: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        Map<String, Integer> catByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rm.next()) { String n = rm.getString(2); if (n != null) catByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[InterageCategoriaStep] catByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        Map<Integer, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = fb.createStatement();
            rg = sg.executeQuery("SELECT CODGRU, NOMGRU FROM TABGRU");
            while (rg.next()) {
                int codigo = rg.getInt(1);
                String nome = rg.getString(2);
                if (nome == null) continue;
                Integer id = catByNome.get(fit(nome.trim(), 45).toUpperCase());
                if (id != null) mapa.put(codigo, id);
            }
        } catch (SQLException e) { LOG.warning("[InterageCategoriaStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaCategoriaInterage", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1", "rollback InterageCategoriaStep");
    }
}

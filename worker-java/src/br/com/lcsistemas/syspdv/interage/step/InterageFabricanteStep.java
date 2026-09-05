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
 * INTERAGE (Firebird TABFAB) → lc_sistemas.fabricante
 *
 * <p>"2 - SCRIPT MAIS COMPLETO.txt" (linhas 53-65): insere distinct {@code nomfab} não vazio,
 * excluindo os placeholders 'Padrao'/'Diversos'/'Geral' (comparação traduzida para
 * {@code UPPER(TRIM(x))} — Firebird é sensível a maiúsculas, o .txt foi escrito para MySQL).
 * Monta {@code ctx["mapaFabricanteInterage"]}: TABFAB.codfab(int) → fabricante.id, consumido
 * pelo {@link InterageProdutoStep} (produto.fabpro → tabfab.codfab → fabricante.nome).
 */
public class InterageFabricanteStep extends StepBase {

    private static final Set<String> PLACEHOLDERS = new HashSet<>(
        java.util.Arrays.asList("PADRAO", "DIVERSOS", "GERAL"));

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT DISTINCT NOMFAB FROM TABFAB WHERE CHAR_LENGTH(TRIM(NOMFAB)) >= 1");
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) " +
                "VALUES (?, CURRENT_TIMESTAMP, '1')",
                Statement.RETURN_GENERATED_KEYS);

            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String nomeRaw = rs.getString(1);
                if (nomeRaw == null) continue;
                String nomeTrim = nomeRaw.trim();
                if (nomeTrim.isEmpty() || PLACEHOLDERS.contains(nomeTrim.toUpperCase())) continue;
                String nome = fit(nomeTrim, 150);
                if (!vistos.add(nome.toUpperCase())) continue;
                try {
                    pst.setString(1, nome);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[InterageFabricanteStep] nomfab=" + nomeTrim + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fabricante nomfab=" + nomeTrim + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABFAB: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // fabricante: NOME(upper) → id
        Map<String, Integer> fabByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rm.next()) { String n = rm.getString(2); if (n != null) fabByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[InterageFabricanteStep] fabByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // TABFAB.codfab → fabricante.id (via nomfab)
        Map<Integer, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = fb.createStatement();
            rg = sg.executeQuery("SELECT CODFAB, NOMFAB FROM TABFAB");
            while (rg.next()) {
                int codigo = rg.getInt(1);
                String nome = rg.getString(2);
                if (nome == null) continue;
                Integer id = fabByNome.get(fit(nome.trim(), 150).toUpperCase());
                if (id != null) mapa.put(codigo, id);
            }
        } catch (SQLException e) { LOG.warning("[InterageFabricanteStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("mapaFabricanteInterage", mapa);
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback InterageFabricanteStep");
    }
}

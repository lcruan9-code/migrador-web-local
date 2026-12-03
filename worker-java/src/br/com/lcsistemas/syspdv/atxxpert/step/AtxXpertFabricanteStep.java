package br.com.lcsistemas.syspdv.atxxpert.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * ATX XPERT (SQL Server dbo.MARCAS) → lc_sistemas.fabricante
 *
 * <p><b>Na base de referência a MARCAS está VAZIA</b> e {@code PRODUTOS.ID_MARCAS} é NULL nos
 * 534 produtos (MEDIDO em 03/12/2026) — este step insere 0 e todo produto fica sem fabricante,
 * que depois o {@code AjusteGeralStep} resolve apontando para o fabricante fixo nº 1.
 *
 * <p>O step existe mesmo assim porque o <b>script do setor cria a coluna
 * {@code produtos.id_fabricante} e nunca a preenche</b>: num cliente ATX que use marcas, aquele
 * script mandaria todo o cadastro para o destino sem fabricante, em silêncio. Aqui o caminho
 * está pronto e medido.
 */
public class AtxXpertFabricanteStep extends StepBase {

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.fabricante AUTO_INCREMENT = 2", "reset AI fabricante");

        Set<String> cols = probeColumns(ms, "dbo.MARCAS");
        String colNome = pick(cols, "nomemarcas", "nomemarca", "descricao", "nome");
        String colId   = pick(cols, "id_marcas", "idmarcas", "codigo");
        if (colNome == null || colId == null) {
            LOG.warning("[AtxXpertFabricanteStep] dbo.MARCAS sem id/nome reconhecido (colunas: "
                + cols + ") — produtos ficam sem fabricante.");
            ctx.put("mapaFabricanteAtxXpert", new HashMap<String, Integer>());
            contarInseridos(ctx, 0);
            return;
        }

        Map<String, String> marcaParaNome = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(" + colId + " AS VARCHAR(30)) AS mid, " + colNome + " AS mnome " +
                "FROM dbo.MARCAS WHERE LEN(LTRIM(RTRIM(ISNULL(" + colNome + ",'')))) >= 1");
            while (rs.next()) {
                String mid  = s(rs.getString("mid"));
                String nome = fit(s(rs.getString("mnome")), 45);
                if (!mid.isEmpty() && !nome.isEmpty()) marcaParaNome.put(mid, nome);
            }
        } catch (SQLException e) {
            LOG.warning("[AtxXpertFabricanteStep] erro lendo MARCAS: " + e.getMessage());
        } finally { close(rs); close(st); }

        int ins = 0;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) " +
                "VALUES (?, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            for (String nome : marcaParaNome.values()) {
                if (!vistos.add(nome.toUpperCase())) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo fabricante: " + e.getMessage(), e);
        } finally { close(pst); }

        Map<String, Integer> fabByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rm.next()) {
                String n = rm.getString(2);
                if (n != null) fabByNome.put(n.trim().toUpperCase(), rm.getInt(1));
            }
        } catch (SQLException e) { LOG.warning("[AtxXpertFabricanteStep] fabByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        Map<String, Integer> mapa = new HashMap<>();
        for (Map.Entry<String, String> e : marcaParaNome.entrySet()) {
            Integer fabId = fabByNome.get(e.getValue().toUpperCase());
            if (fabId != null) mapa.put(e.getKey(), fabId);
        }

        ctx.put("mapaFabricanteAtxXpert", mapa);
        contarInseridos(ctx, ins);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1",
            "rollback AtxXpertFabricanteStep");
    }
}

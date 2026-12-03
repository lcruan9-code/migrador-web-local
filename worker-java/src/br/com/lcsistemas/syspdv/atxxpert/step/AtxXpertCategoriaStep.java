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
 * ATX XPERT (SQL Server dbo.GRUPOPRODUTOS) → lc_sistemas.categoria
 *
 * <p>MEDIDO em 03/12/2026: 26 grupos, 21 usados por produto, nenhum produto sem grupo válido.
 * Monta {@code ctx["mapaCategoriaAtxXpert"]}: ID_GRUPOPRODUTOS (String) → categoria.id.
 */
public class AtxXpertCategoriaStep extends StepBase {

    @Override public String getNome() { return "CategoriaStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.categoria WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.categoria AUTO_INCREMENT = 2", "reset AI categoria");

        // O nome da coluna de descrição acompanha o nome da tabela neste ERP
        // (GRUPOPRODUTOS/NOMEGRUPOPRODUTOS, LOCALVENDAS/NOMELOCALVENDAS), mas o schema varia
        // entre versões do XPERT — por isso o pick em vez do literal.
        Set<String> cols = probeColumns(ms, "dbo.GRUPOPRODUTOS");
        String colNome = pick(cols, "nomegrupoprodutos", "descricao", "nome", "grupoprodutos");
        String colId   = pick(cols, "id_grupoprodutos", "idgrupoprodutos", "codigo");
        if (colNome == null || colId == null)
            throw new MigracaoException(getNome(),
                "dbo.GRUPOPRODUTOS sem coluna de id/nome reconhecida. Colunas: " + cols);

        int ins = 0;
        Map<String, String> grupoParaNome = new HashMap<>();
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(" + colId + " AS VARCHAR(30)) AS gid, " + colNome + " AS gnome " +
                "FROM dbo.GRUPOPRODUTOS WHERE LEN(LTRIM(RTRIM(ISNULL(" + colNome + ",'')))) >= 1");
            while (rs.next()) {
                String gid  = s(rs.getString("gid"));
                String nome = fit(s(rs.getString("gnome")), 45);
                if (gid.isEmpty() || nome.isEmpty()) continue;
                grupoParaNome.put(gid, nome);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo GRUPOPRODUTOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.categoria(nome, comissao, pode_gourmet, datahora_alteracao, ativo) " +
                "VALUES (?, 0.000, 'SIM', CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<>();
            for (String nome : grupoParaNome.values()) {
                if (!vistos.add(nome.toUpperCase())) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo categoria: " + e.getMessage(), e);
        } finally { close(pst); }

        Map<String, Integer> catByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.categoria");
            while (rm.next()) {
                String n = rm.getString(2);
                if (n != null) catByNome.put(n.trim().toUpperCase(), rm.getInt(1));
            }
        } catch (SQLException e) { LOG.warning("[AtxXpertCategoriaStep] catByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        Map<String, Integer> mapa = new HashMap<>();
        for (Map.Entry<String, String> e : grupoParaNome.entrySet()) {
            Integer catId = catByNome.get(e.getValue().toUpperCase());
            if (catId != null) mapa.put(e.getKey(), catId);
        }

        ctx.put("mapaCategoriaAtxXpert", mapa);
        contarInseridos(ctx, ins);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.categoria WHERE id > 1",
            "rollback AtxXpertCategoriaStep");
    }
}

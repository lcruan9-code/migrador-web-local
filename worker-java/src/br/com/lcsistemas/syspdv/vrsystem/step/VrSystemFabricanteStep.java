package br.com.lcsistemas.syspdv.vrsystem.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * E-Trade/VR System (SQL Server dbo.Marca) → lc_sistemas.fabricante
 * Produto.Marca é GUID → Marca.Ide. Monta ctx["vrMapaFabricante"]: Marca.Ide(GUID) → fabricante.id.
 */
public class VrSystemFabricanteStep extends StepBase {

    @Override public String getNome() { return "FabricanteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fabricante WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT DISTINCT Nome FROM dbo.Marca WHERE LEN(LTRIM(RTRIM(ISNULL(Nome,'')))) >= 1");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.fabricante(nome, datahora_alteracao, ativo) VALUES (?, CURRENT_TIMESTAMP, '1')");
            java.util.Set<String> vistos = new java.util.HashSet<>();
            while (rs.next()) {
                String nome = fit(rs.getString(1), 150).toUpperCase();
                if (nome.isEmpty() || !vistos.add(nome)) continue;
                pst.setString(1, nome);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Marca: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // fabricante: nome(upper) → id
        Map<String, Integer> fabByNome = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, nome FROM lc_sistemas.fabricante");
            while (rm.next()) { String n = rm.getString(2); if (n != null) fabByNome.put(n.trim().toUpperCase(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[VrSystemFabricanteStep] fabByNome: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        // Marca.Ide(GUID) → fabricante.id (via nome)
        Map<String, Integer> mapa = new HashMap<>();
        Statement sg = null; ResultSet rg = null;
        try {
            sg = ms.createStatement();
            rg = sg.executeQuery("SELECT Ide, Nome FROM dbo.Marca WHERE Nome IS NOT NULL");
            while (rg.next()) {
                String ide = rg.getString(1);
                String nome = fit(rg.getString(2), 150).toUpperCase();
                Integer id = fabByNome.get(nome);
                if (ide != null && id != null) mapa.put(ide.trim().toUpperCase(), id);
            }
        } catch (SQLException e) { LOG.warning("[VrSystemFabricanteStep] mapa: " + e.getMessage()); }
        finally { close(rg); close(sg); }

        ctx.put("vrMapaFabricante", mapa);
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.fabricante WHERE id > 1", "rollback VrSystemFabricanteStep");
    }
}

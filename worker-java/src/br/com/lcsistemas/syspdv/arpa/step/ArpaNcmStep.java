package br.com.lcsistemas.syspdv.arpa.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * ARPA (Postgres public.produtos.cod_ncm) → lc_sistemas.ncm
 *
 * Espelha o bloco NCM do script: distinct cod_ncm (8 dígitos, sem vírgula),
 * insere em ncm e monta mapa cod_ncm → id em ctx ("mapaNcmArpa").
 */
public class ArpaNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");

        int ins = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT DISTINCT cod_ncm FROM produtos WHERE cod_ncm IS NOT NULL");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, " +
                "aliquota_internacional, aliquota_estadual, aliquota_municipal, " +
                "vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', '', 0, 0, 0, 0, NULL, NULL, '', '', 1)");
            Set<String> vistos = new HashSet<>();
            while (rs.next()) {
                String raw = rs.getString(1);
                if (raw == null) continue;
                String ncm = raw.trim().replaceAll("[^0-9]", "");   // remove vírgula/pontuação
                if (ncm.length() != 8) continue;                    // script: length=8
                if (!vistos.add(ncm)) continue;
                pst.setString(1, ncm);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produtos.cod_ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // mapa cod_ncm → id
        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) mapa.put(rm.getString(2), rm.getInt(1));
        } catch (SQLException e) {
            LOG.warning("[ArpaNcmStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        ctx.put("mapaNcmArpa", mapa);
        contarInseridos(ctx, ins);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback ArpaNcmStep");
    }
}

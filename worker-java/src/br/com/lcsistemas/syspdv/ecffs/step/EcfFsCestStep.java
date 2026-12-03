package br.com.lcsistemas.syspdv.ecffs.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * ECF FS (MySQL {@code produto.cest} + tabela {@code cest}) → {@code lc_sistemas.cest}
 *
 * <p>Mesma lógica do {@link EcfFsNcmStep}: a tabela {@code cest} da origem é a oficial
 * embarcada no ECF (1.326 linhas), não cadastro do cliente. Migram só os CESTs que os
 * produtos usam, aproveitando {@code descricao} e {@code ncm} da oficial.
 *
 * <p><b>Armadilha medida em 03/12/2026:</b> a tabela oficial tem o <b>mesmo CEST repetido
 * com NCM diferente</b> ({@code 0100100} aparece 2×, para {@code 38151210} e
 * {@code 38151290}) — é assim que o convênio publica. O destino casa o produto por
 * {@code cest.cest}, então fica <b>um por código</b>: o primeiro lido.
 *
 * <p>{@code produto.cest} é {@code varchar(7)} e vem com <b>7 espaços</b> quando vazio
 * (24.218 das 26.806); 6 linhas trazem só um dígito solto, que o filtro de tamanho descarta.
 *
 * <p>Monta {@code ctx.mapaCest}: cest(7 díg) → cest.id.
 */
public class EcfFsCestStep extends StepBase {

    @Override public String getNome() { return "CestStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cest WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.cest AUTO_INCREMENT = 2", "reset AI cest");

        Map<String, String[]> oficial = carregarTabelaOficial(origem);

        Set<String> usados = new TreeSet<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT cest FROM produto WHERE id > 0");
            while (rs.next()) {
                String cest = EcfFsNcmStep.limpar(rs.getString(1));
                if (cest.length() != 7 || "0000000".equals(cest)) continue;
                usados.add(cest);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto.cest: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, semDescricao = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my, "INSERT INTO lc_sistemas.cest(cest, ncm, descricao) VALUES (?, ?, ?)");
            for (String cest : usados) {
                String[] of = oficial.get(cest);
                String ncm  = of != null ? of[0] : "00000000";
                String desc = of != null ? of[1] : "";
                if (of == null) semDescricao++;
                pst.setString(1, cest);
                pst.setString(2, fit(ncm, 10));
                pst.setString(3, desc);
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo cest: " + e.getMessage(), e);
        } finally { close(pst); }

        LOG.info("[EcfFsCestStep] " + ins + " CEST(s) usados pelos produtos; " + semDescricao
            + " sem linha na tabela oficial da origem.");

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, cest FROM lc_sistemas.cest");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[EcfFsCestStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.setMapaCest(mapa);
        contarInseridos(ctx, ins);
    }

    /** {@code cest} → [ncm, descricao]. Um por código: ver a repetição no javadoc da classe. */
    private Map<String, String[]> carregarTabelaOficial(Connection origem) {
        Map<String, String[]> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT cest, ncm, descricao FROM cest");
            while (rs.next()) {
                String cest = EcfFsNcmStep.limpar(rs.getString(1));
                if (cest.length() != 7 || m.containsKey(cest)) continue;
                String ncm  = EcfFsNcmStep.limpar(rs.getString(2));
                String desc = rs.getString(3);
                m.put(cest, new String[] { ncm.length() == 8 ? ncm : "00000000",
                                           desc == null ? "" : desc.trim() });
            }
        } catch (SQLException e) {
            LOG.warning("[EcfFsCestStep] tabela cest da origem indisponivel: " + e.getMessage());
        } finally { close(rs); close(st); }
        return m;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cest WHERE id > 1", "rollback EcfFsCestStep");
    }
}

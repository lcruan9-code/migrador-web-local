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
 * ECF FS (MySQL {@code produto.ncm} + tabela {@code ncm}) → {@code lc_sistemas.ncm}
 *
 * <p><b>Por que só os NCMs usados.</b> A tabela {@code ncm} da origem NÃO é cadastro do
 * cliente: são 11.218 códigos com versão única {@code 17.1.B}, cobrindo 96 dos 97 capítulos
 * — é a tabela oficial de tributos que o ECF embarca. Os produtos usam **294** NCMs
 * distintos (medido em 03/12/2026). Migrar os 11.218 encheria a tela do LC de código que o
 * cliente nunca vai ver; migrar os 294 é o que o padrão do projeto faz em todo sistema.
 *
 * <p>O que se aproveita da tabela oficial são as duas alíquotas (291 dos 294 estão lá;
 * faltam {@code 39249090}, {@code 66104420} e {@code 94044000}, que entram com zero).
 *
 * <p>{@code produto.ncm} é {@code varchar(8)} e vem com <b>8 espaços</b> quando vazio
 * (14.932 das 26.806) — daí o TRIM antes de medir o tamanho.
 *
 * <p>Monta {@code ctx.mapaNcm}: codigo(8 díg) → ncm.id.
 */
public class EcfFsNcmStep extends StepBase {

    @Override public String getNome() { return "NcmStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.ncm WHERE id > 1");
        execIgnore(my, "ALTER TABLE lc_sistemas.ncm AUTO_INCREMENT = 2", "reset AI ncm");

        // Tabela oficial da origem em memória: codigo → [aliq_nacional, aliq_importado].
        Map<String, double[]> oficial = carregarTabelaOficial(origem);

        // Os NCMs que os produtos realmente usam.
        Set<String> usados = new TreeSet<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            // Sem qualificar: o schema "ecf-local" (com hífen) vem do database da conexão.
            rs = st.executeQuery("SELECT ncm FROM produto WHERE id > 0");
            while (rs.next()) {
                String ncm = limpar(rs.getString(1));
                if (ncm.length() != 8 || "00000000".equals(ncm)) continue;
                usados.add(ncm);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto.ncm: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0, semAliquota = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.ncm(codigo, ex, descricao, aliquota_nacional, " +
                "aliquota_internacional, aliquota_estadual, aliquota_municipal, " +
                "vigenciainicio, vigenciafim, chave, versao, ativo) " +
                "VALUES (?, '', '', ?, ?, 0, 0, NULL, NULL, '', '', 1)");
            for (String ncm : usados) {
                double[] aliq = oficial.get(ncm);
                if (aliq == null) { aliq = new double[] { 0, 0 }; semAliquota++; }
                pst.setString(1, ncm);
                pst.setDouble(2, aliq[0]);   // aliquota_nacional
                pst.setDouble(3, aliq[1]);   // aliquota_internacional (importado na origem)
                try { pst.executeUpdate(); ins++; } catch (SQLException e) { /* duplicado */ }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo ncm: " + e.getMessage(), e);
        } finally { close(pst); }

        LOG.info("[EcfFsNcmStep] " + ins + " NCM(s) usados pelos produtos; " + semAliquota
            + " sem linha na tabela oficial da origem (alíquota 0). Referência da base do"
            + " cliente em 03/12/2026: 294 usados, 3 sem alíquota.");

        Map<String, Integer> mapa = new HashMap<>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, codigo FROM lc_sistemas.ncm");
            while (rm.next()) { String c = rm.getString(2); if (c != null) mapa.put(c.trim(), rm.getInt(1)); }
        } catch (SQLException e) { LOG.warning("[EcfFsNcmStep] mapa: " + e.getMessage()); }
        finally { close(rm); close(sm); }

        ctx.setMapaNcm(mapa);
        contarInseridos(ctx, ins);
    }

    /** {@code ncm.codigo} → alíquota nacional/importado da tabela oficial embarcada no ECF. */
    private Map<String, double[]> carregarTabelaOficial(Connection origem) {
        Map<String, double[]> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT codigo, aliquota_nacional, aliquota_importado FROM ncm");
            while (rs.next()) {
                String cod = limpar(rs.getString(1));
                if (cod.length() != 8) continue;
                m.put(cod, new double[] { rs.getDouble(2), rs.getDouble(3) });
            }
        } catch (SQLException e) {
            // Não é fatal: sem a tabela oficial os NCMs entram com alíquota zero.
            LOG.warning("[EcfFsNcmStep] tabela ncm da origem indisponivel: " + e.getMessage());
        } finally { close(rs); close(st); }
        return m;
    }

    /** Tira ponto e qualquer não-dígito (a origem enche de espaço quando está vazio). */
    static String limpar(String raw) {
        if (raw == null) return "";
        return raw.replace(".", "").trim().replaceAll("[^0-9]", "");
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.ncm WHERE id > 1", "rollback EcfFsNcmStep");
    }
}

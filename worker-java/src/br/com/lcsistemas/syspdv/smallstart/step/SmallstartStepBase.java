package br.com.lcsistemas.syspdv.smallstart.step;

import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.*;
import java.util.Map;

/**
 * Base dos steps do SMALL START — sistema ISOLADO em pacote próprio.
 * Só o framework compartilhado é reutilizado (StepBase e os steps de ajuste).
 *
 * <p><b>Fonte de verdade:</b> {@code Script\SMALL_START\2 - SCRIPT.txt}. O script roda sobre a
 * staging MySQL que o FullConvert gera (schema {@code smallstart}); aqui a leitura é direta do
 * Firebird do cliente, então os nomes de tabela/coluna são os mesmos, em maiúsculas.
 *
 * <p><b>Limite conhecido:</b> sem banco de cliente para conferir, os nomes de tabela/coluna vêm
 * do script. Se o primeiro cliente acusar coluna inexistente, é aqui que se corrige — o job traz
 * o nome exato no log.
 */
public abstract class SmallstartStepBase extends StepBase {

    protected static String s(String v) { return v == null ? "" : v.trim(); }

    protected static String sCol(ResultSet rs, String col) {
        try { return s(rs.getString(col)); } catch (SQLException e) { return ""; }
    }

    protected static double dCol(ResultSet rs, String col) {
        try {
            double v = rs.getDouble(col);
            return (Double.isNaN(v) || Double.isInfinite(v)) ? 0.0 : v;
        } catch (SQLException e) { return 0.0; }
    }

    protected static Date dataCol(ResultSet rs, String col) {
        try { return rs.getDate(col); } catch (SQLException e) { return null; }
    }

    protected static String digits(String v) { return v == null ? "" : v.replaceAll("[^0-9]", ""); }

    protected static Timestamp agoraTs() { return new Timestamp(System.currentTimeMillis()); }

    protected static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v == null) pst.setNull(idx, Types.INTEGER); else pst.setInt(idx, v.intValue());
    }

    protected static void setDataOrNull(PreparedStatement pst, int idx, Date v) throws SQLException {
        if (v == null) pst.setNull(idx, Types.DATE); else pst.setDate(idx, v);
    }

    /** Carrega mapa texto→id do destino (ex.: nome da categoria → id). */
    protected static void loadStrInt(Connection c, String sql, Map<String, Integer> dest, boolean upperKey)
            throws SQLException {
        Statement st = null; ResultSet rs = null;
        try {
            st = c.createStatement();
            rs = st.executeQuery(sql);
            while (rs.next()) {
                String k = s(rs.getString(1));
                if (k.isEmpty()) continue;
                dest.put(upperKey ? k.toUpperCase() : k, Integer.valueOf(rs.getInt(2)));
            }
        } finally { close(rs); close(st); }
    }

    protected static void close(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignore) {}
    }

    /**
     * OBS de cadastro no formato do script (FONE/FAX/CONTATO + carimbo da migração).
     * O telefone também vai para as colunas próprias — regra fixa da casa: telefone de
     * cliente/fornecedor nunca fica só na observação.
     */
    protected static String obsCadastro(String fone, String fax, String contato) {
        return "FONE: " + s(fone)
             + "\nFAX: " + s(fax)
             + "\nCONTATO: " + s(contato)
             + "\nMIGRACAO SMALLSTART";
    }
}

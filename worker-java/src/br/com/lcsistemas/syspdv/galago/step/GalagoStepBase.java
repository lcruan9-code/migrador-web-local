package br.com.lcsistemas.syspdv.galago.step;

import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.Map;

/**
 * Base ISOLADA dos steps do GALAGO (Firebird 2.5, ODS 11.2, dialeto 3) → lc_sistemas.
 * Apenas as classes {@code Galago*Step} estendem esta — nenhum outro sistema é afetado
 * (só o framework compartilhado {@link StepBase} é reutilizado).
 *
 * <p><b>Origem</b> = banco SIACO.FDB (tabelas PRODUTOS, GRUPOS, SUBGRUPO, FORNECED, PRODFOR,
 * CLIENTES, PAGAR, RECEBER, ESTOQUE, MARCAS, LOJAS — em MAIÚSCULAS, sem schema; o prefixo
 * {@code galago.} do .txt era o schema de staging MySQL do DBA). Os mapeamentos de coluna
 * seguem o arquivo "2 - SCRIPT NOVO.txt" (fonte de verdade), conferidos contra o schema real
 * da origem (via RDB$RELATION_FIELDS) e o {@code banco_novo.sql} do destino.
 *
 * <p><b>Desvio de schema confirmado</b>: a tabela {@code PRINCIPIO_ATIVO} citada no .txt NÃO
 * existe neste banco — os dados de medicamento (tipo/linha/RMS/princípio ativo) já vêm
 * embutidos em colunas próprias de PRODUTOS (MED_NEGPOS, TIPOMEDICACAO, ANVISA,
 * PRINCIPIOATIVO). Ver {@link GalagoProdutoStep}.
 */
public abstract class GalagoStepBase extends StepBase {

    /** Trim seguro (null → ""). */
    protected static String s(String v) { return v == null ? "" : v.trim(); }

    /** Lê coluna String já trimada (null/erro → ""). CHAR do FB vem preenchido com espaços → trim resolve. */
    protected static String sCol(ResultSet rs, String col) {
        try { return s(rs.getString(col)); } catch (SQLException e) { return ""; }
    }

    /** Apenas dígitos (null → ""). */
    protected static String digits(String v) { return v == null ? "" : v.replaceAll("[^0-9]", ""); }

    /** double clamped: NaN/Inf vira 0. */
    protected static double clampD(double v) { return (Double.isNaN(v) || Double.isInfinite(v)) ? 0.0 : v; }

    /** Timestamp "agora" para colunas datahora_alteracao/datahora_cadastro. */
    protected static Timestamp agoraTs() { return new Timestamp(System.currentTimeMillis()); }

    /** FK não-resolvida vira NULL (não 0), para o AjusteGeralStep aplicar o default correto. */
    protected static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v == null) pst.setNull(idx, Types.INTEGER); else pst.setInt(idx, v);
    }

    /** Carrega mapa String→Integer a partir de um SELECT de 2 colunas do destino (chave, id). */
    protected static void loadStrInt(Connection c, String sql, Map<String, Integer> dest, boolean upperKey) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String k = s(rs.getString(1));
                if (upperKey) k = k.toUpperCase();
                if (!k.isEmpty()) dest.put(k, rs.getInt(2));
            }
        }
    }

    /** Carrega mapa String→String a partir de um SELECT de 2 colunas da origem (chave, valor). */
    protected static void loadStrStr(Connection c, String sql, Map<String, String> dest) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String k = s(rs.getString(1));
                if (!k.isEmpty()) dest.put(k, s(rs.getString(2)));
            }
        }
    }
}

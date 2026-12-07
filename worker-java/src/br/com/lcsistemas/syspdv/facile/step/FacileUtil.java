package br.com.lcsistemas.syspdv.facile.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collections;
import java.util.Map;

/**
 * Auxiliares do pacote FACILE. Visibilidade de pacote de propósito: ninguém de fora usa.
 *
 * <h3>Por que aqui NÃO existe um "num()" próprio</h3>
 * MEDIDO em 04..07/12/2026 na base de referência: as colunas de valor do Facile são
 * {@code NUMERIC} nativo do Firebird, gravadas como {@code INT64} com escala
 * ({@code sc=-2} dinheiro, {@code sc=-3} quantidade) — <b>não</b> são texto pt-BR como no
 * CONTROLA ESTOQUE. O JDBC devolve "3078.60" com PONTO decimal e sem separador de milhar, e
 * é exatamente isso que o {@code StepBase.numBR} aceita sem mexer (ele só troca vírgula por
 * ponto quando acha vírgula). Por isso os steps continuam usando {@code numBR}, como manda o
 * CONTRATO §4, e o resultado é o mesmo de um {@code getDouble}.
 *
 * <p><b>O que quebraria:</b> trocar {@code numBR} por um parser que assuma pt-BR e trate o
 * ponto como separador de milhar. Aí "3078.60" viraria 307.860 e todo preço da loja sairia
 * cem vezes maior. O inverso — mandar a String crua para a coluna DOUBLE — é o defeito que
 * já custou 42 de 42 produtos no syspdv (ver javadoc do próprio {@code numBR}).
 */
final class FacileUtil {

    private FacileUtil() { }

    /** Nunca devolve null, e tira o padding do CHAR do Firebird. */
    static String s(String v) { return v == null ? "" : v.trim(); }

    /** Coluna de texto da origem, já sem null e sem padding. */
    static String txt(ResultSet rs, String col) {
        try { return s(rs.getString(col)); } catch (SQLException e) { return ""; }
    }

    /** Chave de comparação por nome: sem espaço nas pontas, caixa alta. */
    static String chaveNome(String raw) { return s(raw).toUpperCase(); }

    /** Só dígitos — para CNPJ, CEP e código de barras. */
    static String digitos(String raw) { return s(raw).replaceAll("[^0-9]", ""); }

    /**
     * Protege a coluna DOUBLE do destino de NaN/Infinito e de negativo onde não cabe.
     * Preço negativo não existe; estoque negativo existe e é zerado depois pelo
     * {@code AjusteGeralStep} (CONTRATO §5), por isso aqui só o preço passa por este corte.
     */
    static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        if (v < 0) return 0.0;
        return v;
    }

    @SuppressWarnings("unchecked")
    static <K, V> Map<K, V> mapa(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        if (o instanceof Map) return (Map<K, V>) o;
        return Collections.emptyMap();
    }
}

package br.com.lcsistemas.syspdv.farmax.step;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;

/**
 * Pedaços comuns dos steps do FARMAX: texto sem espaço nas pontas e datas no formato que o
 * MySQL de destino aceita como texto.
 *
 * <p>O script monta {@code concat(dt_cadastro,' ',time(now()))} e {@code date(now())} dentro do
 * SQL; aqui os dois saem prontos do Java, porque origem (Firebird) e destino (MySQL) são
 * conexões separadas.
 */
final class FarmaxUtil {

    private FarmaxUtil() { }

    static String txt(String v) { return v == null ? "" : v.trim(); }

    static String hoje() {
        return new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
    }

    static String agora() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    }

    static String horaAgora() {
        return new SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
    }

    /** {@code yyyy-MM-dd} da coluna, ou null quando a origem não tem data. */
    static String data(ResultSet rs, String coluna) {
        try {
            Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
        } catch (SQLException e) {
            return null;
        }
    }

    /** SCRIPT: a data da origem com a hora de agora; sem data na origem, agora inteiro. */
    static String dataHora(ResultSet rs, String coluna) {
        String d = data(rs, coluna);
        return d == null ? agora() : d + " " + horaAgora();
    }

    /** Só dígitos, sem zeros à esquerda — para comparar código de barras com código interno. */
    static String semZerosAEsquerda(String v) {
        String s = txt(v);
        int i = 0;
        while (i < s.length() - 1 && s.charAt(i) == '0') i++;
        return s.substring(i);
    }

    /**
     * O código do cadastro, sem a parte decimal.
     *
     * <p>{@code CD_CLIENTE} e {@code CD_FORNECEDOR} são NUMERIC na origem e chegam como
     * {@code "1000007.0"}. Passar isso por {@code toIntOrNull} devolve <b>null</b> (o
     * {@code Long.parseLong} não aceita o ponto), e era por isso que o
     * {@code numero_cartao} do cliente vinha <b>vazio nos 13.155 cadastros</b>.
     */
    static String codigo(String raw) {
        String v = txt(raw);
        int ponto = v.indexOf('.');
        if (ponto >= 0) v = v.substring(0, ponto);
        int virgula = v.indexOf(',');
        if (virgula >= 0) v = v.substring(0, virgula);
        v = v.replaceAll("[^0-9]", "");
        int i = 0;
        while (i < v.length() - 1 && v.charAt(i) == '0') i++;
        return v.isEmpty() ? "" : v.substring(i);
    }

    /**
     * O mesmo código, como inteiro — é a chave dos mapas entre steps.
     *
     * <p>Sem a limpeza, {@code toIntOrNull("1000007.0")} devolve null e o vínculo se perde: era
     * assim que o título do contas a receber deixava de achar o cliente.
     */
    static Integer codigoInt(String raw) {
        String v = codigo(raw);
        if (v.isEmpty()) return null;
        try {
            long l = Long.parseLong(v);
            return (l < Integer.MIN_VALUE || l > Integer.MAX_VALUE) ? null : Integer.valueOf((int) l);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Menor quantidade de dígitos que ainda é telefone (fixo antigo, sem DDD). */
    private static final int MIN_SEM_DDD = 8;
    /** Acima disso o número já traz o DDD. */
    private static final int MAX_SEM_DDD = 9;

    /**
     * Telefone em dígitos, completando o DDD só quando ele falta.
     *
     * <p>É o que a {@code mysql.formatar_telefone} do script faz — mas aqui com três cuidados
     * que o cliente pediu e que a base justifica:
     *
     * <ul>
     *   <li><b>Não inventa o nono dígito.</b> Um número de 8 dígitos ganha DDD e continua com
     *       8 (fixo); ninguém vira celular por causa da migração.</li>
     *   <li><b>Não mexe em quem já tem DDD</b> (10 ou 11 dígitos), mesmo quando o DDD parece
     *       estranho — na base há telefone começando com 99, 97, 96. Corrigir isso no chute
     *       estragaria número bom.</li>
     *   <li><b>Devolve só dígitos.</b> Formatado como {@code (21) 96977-4674} são 15
     *       caracteres, e a coluna {@code telefone} do LC tem 14 — o formato bonito é
     *       justamente o que cortaria o último dígito.</li>
     * </ul>
     *
     * <p>Zero à esquerda de interurbano ({@code 021…}) sai antes da conta.
     */
    static String telefone(String raw, String ddd) {
        String d = txt(raw).replaceAll("[^0-9]", "");
        if (d.length() > 10 && d.startsWith("0")) d = d.substring(1);
        if (d.length() < MIN_SEM_DDD) return "";
        if (d.replaceAll("0", "").isEmpty()) return "";      // 00000000000 não é telefone
        if (d.length() <= MAX_SEM_DDD && ddd != null && ddd.length() == 2) return ddd + d;
        return d;
    }
}

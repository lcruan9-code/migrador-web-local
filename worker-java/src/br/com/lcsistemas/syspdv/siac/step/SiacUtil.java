package br.com.lcsistemas.syspdv.siac.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.dbf.BancoDbf;

import java.util.Map;

/** Leitura dos valores do SIAC e as regras de cadastro que se repetem entre os steps. */
final class SiacUtil {

    private SiacUtil() { }

    /** A chave onde o engine deixa a pasta dos {@code .DBF}. */
    static final String CHAVE_BANCO = "bancoDbf";

    static final String MAPA_CATEGORIA  = "mapaCategoriaSiac";
    static final String MAPA_UNIDADE    = "mapaUnidadeSiac";
    static final String MAPA_NCM        = "mapaNcmSiac";
    static final String MAPA_CEST       = "mapaCestSiac";
    static final String MAPA_FORNECEDOR = "mapaFornecedorSiac";
    static final String MAPA_CLIENTE    = "mapaClienteSiac";

    /** Quantos dígitos do {@code GRU_SUB} do produto são o grupo; o resto é o subgrupo. */
    static final int GRUPO_DIGITOS = 3;

    static BancoDbf banco(MigracaoContext ctx) {
        Object o = ctx.get(CHAVE_BANCO);
        if (o instanceof BancoDbf) return (BancoDbf) o;
        throw new IllegalStateException("A pasta dos .DBF nao foi aberta pelo engine.");
    }

    static String txt(Map<String, Object> r, String campo) {
        Object v = r.get(campo);
        return v == null ? "" : String.valueOf(v).trim();
    }

    static String upper(Map<String, Object> r, String campo) {
        return txt(r, campo).toUpperCase();
    }

    /** Número já convertido pelo leitor de DBF; valor absurdo vira 0. */
    static double num(Map<String, Object> r, String campo) {
        Object v = r.get(campo);
        if (!(v instanceof Number)) return 0;
        double d = ((Number) v).doubleValue();
        if (Double.isNaN(d) || Double.isInfinite(d)) return 0;
        if (d > 99999999.9999 || d < -99999999.9999) return 0;
        return d;
    }

    /** Data no formato que o LC espera ({@code yyyy-MM-dd}), ou {@code null} quando vazia. */
    static String data(Map<String, Object> r, String campo) {
        String s = txt(r, campo);
        return s.isEmpty() ? null : s;
    }

    /**
     * O grupo de um produto.
     *
     * <p>O {@code SACMERC.GRU_SUB} tem 5 posições e junta grupo e subgrupo: {@code 00101} é o
     * grupo {@code 001} (CALCAS FEMININAS) com o subgrupo {@code 01}. A {@code SACGRUPO}
     * cadastra só os 3 primeiros.
     */
    static String grupoDe(String gruSub) {
        String g = gruSub == null ? "" : gruSub.trim();
        return g.length() <= GRUPO_DIGITOS ? g : g.substring(0, GRUPO_DIGITOS);
    }

    /** NCM só vale com 8 dígitos; o SIAC guarda no {@code NBM}. */
    static String normNcm(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.length() != 8 || "00000000".equals(s)) return "";
        return s;
    }

    /** CEST só vale com 7 dígitos. */
    static String normCest(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.length() != 7 || "0000000".equals(s)) return "";
        return s;
    }

    /**
     * A situação tributária do SIAC é <b>origem + código</b> num campo só.
     *
     * <p>{@code SITTRIB} e {@code CST_NFCE} vêm com 4 posições: a primeira é a origem da
     * mercadoria e as outras três o CSOSN — no banco de referência, {@code 0102} é origem 0
     * com CSOSN 102 (886 dos 1.532 produtos; 642 vêm em branco).
     *
     * @return {@code {origem, codigo}}, ambos "" quando o campo não diz nada
     */
    static String[] origemECodigo(String sittrib) {
        String s = (sittrib == null ? "" : sittrib).replaceAll("[^0-9]", "");
        if (s.length() < 4) return new String[]{ "", "" };
        String codigo = s.substring(1, 4).replaceFirst("^0+", "");
        if (codigo.isEmpty()) return new String[]{ s.substring(0, 1), "" };
        return new String[]{ s.substring(0, 1), s.substring(1, 4) };
    }

    /** {@code 'S'} e {@code 'N'} do SIAC; qualquer outra coisa conta como não. */
    static boolean sim(String v) {
        return v != null && "S".equalsIgnoreCase(v.trim());
    }
}

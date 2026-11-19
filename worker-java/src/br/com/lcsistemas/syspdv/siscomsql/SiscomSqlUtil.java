package br.com.lcsistemas.syspdv.siscomsql;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.mdf2000.BancoMdf;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Apoio dos steps do SISCOM SQL Server. As chaves de contexto e os helpers de leitura ficam
 * aqui para os steps não repetirem conversão de tipo.
 *
 * <p><b>Tudo que vem do MDF é Double ou String.</b> O SQL Server 2000 desta base guarda até
 * código e quantidade como {@code decimal}, então {@code CODIGO} chega como {@code 7936.0} e
 * não como inteiro — daí o {@link #inteiro}. Ler direto com cast estoura.
 */
public final class SiscomSqlUtil {

    private static final Logger LOG = Logger.getLogger(SiscomSqlUtil.class.getName());

    /** O banco .MDF, posto no contexto pelo MigracaoEngine. */
    public static final String CHAVE_BANCO = "bancoMdf";

    public static final String MAPA_UNIDADE    = "mapaUnidadeSiscomSql";
    public static final String MAPA_CATEGORIA  = "mapaCategoriaSiscomSql";
    public static final String MAPA_FABRICANTE = "mapaFabricanteSiscomSql";
    public static final String MAPA_NCM        = "mapaNcmSiscomSql";
    public static final String MAPA_CEST       = "mapaCestSiscomSql";
    public static final String MAPA_FORNECEDOR = "mapaFornecedorSiscomSql";
    public static final String MAPA_CLIENTE    = "mapaClienteSiscomSql";

    /* ─── tabelas da origem ────────────────────────────────────────────────── */
    /** Cadastro de produto: 113 colunas, 8.211 linhas na base medida em 19/11/2026. */
    public static final String T_PRODUTO    = "ESTO01";
    /** Cadastro de cliente. Só 15 linhas, e a primeira é o balcão ("CONSUMIDOR"). */
    public static final String T_CLIENTE    = "INT008";
    /** Cadastro de fornecedor: 195 linhas. */
    public static final String T_FORNECEDOR = "INT003";
    /** Contas a receber. Veio <b>vazia</b> na base do cliente. */
    public static final String T_RECEBER    = "REC003";
    /** Contas a pagar. Veio <b>vazia</b> na base do cliente. */
    public static final String T_PAGAR      = "PAG002";

    private SiscomSqlUtil() { }

    public static BancoMdf banco(MigracaoContext ctx) {
        Object b = ctx.get(CHAVE_BANCO);
        if (!(b instanceof BancoMdf)) {
            throw new IllegalStateException(
                "O .MDF não foi aberto — o tipo de origem deste sistema precisa ser 'mdf2000'.");
        }
        return (BancoMdf) b;
    }

    /** Texto já sem espaço de sobra. Nulo vira string vazia, nunca "null". */
    public static String txt(Map<String, Object> r, String campo) {
        Object v = r.get(campo);
        return v == null ? "" : v.toString().trim();
    }

    public static String upper(Map<String, Object> r, String campo) {
        return txt(r, campo).toUpperCase();
    }

    public static double num(Map<String, Object> r, String campo) {
        Object v = r.get(campo);
        if (v instanceof Number) return ((Number) v).doubleValue();
        String s = txt(r, campo).replace(",", ".");
        if (s.isEmpty()) return 0;
        try { return Double.parseDouble(s); } catch (NumberFormatException e) { return 0; }
    }

    /**
     * Inteiro a partir de um campo que a origem guarda como {@code decimal}.
     * Devolve 0 quando não há valor — é o que separa "sem fornecedor" de "fornecedor 0".
     */
    public static int inteiro(Map<String, Object> r, String campo) {
        return (int) Math.round(num(r, campo));
    }

    /** {@code yyyy-MM-dd}, ou vazio. A origem marca "sem data" com 01/01/1900. */
    public static String data(Map<String, Object> r, String campo) {
        Object v = r.get(campo);
        if (v == null) return "";
        String s = v.toString();
        if (s.length() < 10) return "";
        String d = s.substring(0, 10);
        return "1900-01-01".equals(d) ? "" : d;
    }

    /** Só dígitos — para CNPJ, CPF, CEP e telefone. */
    public static String digitos(String v) {
        if (v == null) return "";
        StringBuilder sb = new StringBuilder(v.length());
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
        }
        return sb.toString();
    }

    /**
     * Devolve o código de barras só se ele for um GTIN de verdade; senão, vazio.
     *
     * <p><b>Por que isto existe.</b> Esta origem preenche {@code COD_BARRA} com o próprio
     * código do produto completado com zeros: o item 4505 vira {@code "0000000004505"}, que
     * tem 13 dígitos e <b>parece</b> um EAN-13 — mas o dígito verificador não fecha (daria 3,
     * e está 5). Migrar isso enche o LC de código de barras falso: o PDV não acha o produto no
     * leitor e, pior, um desses pode colidir com o GTIN real de outra mercadoria.
     *
     * <p>O descarte do preenchimento vem ANTES do dígito verificador, de propósito: ~10% dos
     * códigos completados com zero passam no dígito por acaso, e 823 falsos entrariam.
     *
     * <p>Aceita GTIN-8, 12, 13 e 14, conferindo o dígito verificador (soma com peso 3 e 1 da
     * direita para a esquerda). Qualquer outro tamanho, ou dígito que não fecha, volta vazio.
     */
    public static String codigoBarrasValido(String bruto, String codigoProduto) {
        String v = digitos(bruto);
        // Antes do dígito verificador: se for o próprio código do produto completado com
        // zeros, não é código de barras — é preenchimento. Medido na base real: 8.207 dos
        // 8.211 são assim, e ~10% DELES passam no dígito verificador por puro acaso. Sem esta
        // linha, 823 códigos falsos entrariam no LC parecendo legítimos.
        String cod = digitos(codigoProduto);
        if (!cod.isEmpty() && v.length() > cod.length()) {
            StringBuilder cheio = new StringBuilder(cod);
            while (cheio.length() < v.length()) cheio.insert(0, '0');
            if (v.equals(cheio.toString())) return "";
        }
        if (v.length() != 8 && v.length() != 12 && v.length() != 13 && v.length() != 14) return "";
        boolean soZero = true;
        for (int i = 0; i < v.length(); i++) if (v.charAt(i) != '0') { soZero = false; break; }
        if (soZero) return "";

        int soma = 0, peso = 3;
        for (int i = v.length() - 2; i >= 0; i--) {
            soma += (v.charAt(i) - '0') * peso;
            peso = (peso == 3) ? 1 : 3;
        }
        int esperado = (10 - (soma % 10)) % 10;
        return esperado == (v.charAt(v.length() - 1) - '0') ? v : "";
    }

    /**
     * O CEST desta origem, normalizado — ou vazio quando não dá para confiar.
     *
     * <p><b>Duas armadilhas, as duas medidas em 19/11/2026.</b> O CEST é {@code decimal} aqui,
     * então o 0103400 chega como {@code "103400.0"}: extrair só os dígitos daria
     * {@code 1034000}, que tem sete dígitos e <b>parece válido</b> — um CEST errado passa
     * despercebido e quebra a NFC-e no balcão do cliente, não aqui. Por isso a parte decimal
     * é cortada ANTES, e só então o zero à esquerda é reposto.
     *
     * <p>A segunda: {@code CEST = 0} em 1.925 produtos significa "sem CEST", e virava
     * {@code "0000000"} se fosse só preencher com zero à esquerda.
     *
     * <p>Os valores da base real: {@code 103400} (6.270 produtos), {@code 0} (1.925),
     * {@code 104000} (2), {@code 103410} (1) — e {@code 10340}, {@code 1034}, {@code 5405} e
     * {@code 4} em 13 produtos, que têm dígitos de menos. Esses <b>não</b> são completados com
     * zero: inventar dígito é pior que deixar sem CEST.
     */
    public static String cestNormalizado(String bruto) {
        String s = bruto == null ? "" : bruto.trim();
        int ponto = s.indexOf('.');
        if (ponto >= 0) s = s.substring(0, ponto);
        s = digitos(s);
        while (s.length() > 1 && s.charAt(0) == '0') s = s.substring(1);
        if (s.isEmpty() || "0".equals(s)) return "";
        if (s.length() == 6) s = "0" + s;
        return s.length() == 7 ? s : "";
    }

    /**
     * Mapa {@code NOME|UF → {id_cidade, id_estado}} do destino.
     *
     * <p>Existe porque o <b>fornecedor desta origem não tem código IBGE</b> — só o nome da
     * cidade em texto ({@code 'SAO PAULO'}) e a UF. O cliente tem IBGE
     * ({@code COD_MUNICIPIO}) e usa o mapa normal do {@code StepBase}. A chave é normalizada
     * (sem acento, maiúscula) porque a origem escreve "Imperatriz" e o LC "IMPERATRIZ".
     */
    public static Map<String, int[]> mapaCidadePorNome(Connection my, String step) {
        Map<String, Integer> estadoPorUf = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, iduf FROM lc_sistemas.estados");
            while (rs.next()) {
                String uf = rs.getString(2);
                if (uf != null) estadoPorUf.put(uf.trim().toUpperCase(), rs.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[" + step + "] estados: " + e.getMessage());
        } finally { fecha(rs); fecha(st); }

        Map<String, int[]> mapa = new HashMap<String, int[]>();
        st = null; rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, nome, iduf FROM lc_sistemas.cidades");
            while (rs.next()) {
                String nome = rs.getString(2), uf = rs.getString(3);
                if (nome == null || uf == null) continue;
                Integer idEstado = estadoPorUf.get(uf.trim().toUpperCase());
                if (idEstado == null) continue;
                String chave = semAcento(nome) + "|" + uf.trim().toUpperCase();
                if (!mapa.containsKey(chave)) {
                    mapa.put(chave, new int[]{rs.getInt(1), idEstado.intValue()});
                }
            }
        } catch (SQLException e) {
            LOG.warning("[" + step + "] cidades: " + e.getMessage());
        } finally { fecha(rs); fecha(st); }
        LOG.info("[" + step + "] mapa cidade por nome: " + mapa.size() + " entradas.");
        return mapa;
    }

    public static String chaveCidade(String cidade, String uf) {
        return semAcento(cidade) + "|" + (uf == null ? "" : uf.trim().toUpperCase());
    }

    /** Maiúscula e sem acento: "Imperatriz" e "IMPERATRIZ" têm de bater. */
    public static String semAcento(String v) {
        if (v == null) return "";
        String n = Normalizer.normalize(v.trim(), Normalizer.Form.NFD);
        StringBuilder sb = new StringBuilder(n.length());
        for (int i = 0; i < n.length(); i++) {
            char c = n.charAt(i);
            if (Character.getType(c) != Character.NON_SPACING_MARK) sb.append(c);
        }
        return sb.toString().toUpperCase();
    }

    private static void fecha(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignored) { /* fim */ }
    }
}

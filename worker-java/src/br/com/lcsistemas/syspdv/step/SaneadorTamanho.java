package br.com.lcsistemas.syspdv.step;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Saneamento de tamanho de campo no destino (lc_sistemas).
 *
 * <p>Origens legadas guardam texto maior do que o LC aceita (RG com 19 dígitos,
 * nome com 120 caracteres, e-mail gigante...). Antes, isso virava
 * {@code "Value too long for column"} e o registro inteiro era REJEITADO — o
 * cliente sumia da migração por causa de um campo secundário.
 *
 * <p>Aqui o valor é <b>ajustado</b> em vez de rejeitado: primeiro tentando
 * limpar ruído (espaços duplicados, separadores de documento, zeros à
 * esquerda) e, só em último caso, cortando. Todo ajuste é contabilizado e
 * aparece no log do portal — tratar não é esconder.
 *
 * <p>Uso: {@link StepBase#prepararInsert(Connection, String)} (ou a sobrecarga
 * com {@code RETURN_GENERATED_KEYS}) devolve um PreparedStatement já
 * envolvido; o step continua chamando {@code setString(...)} normalmente.
 */
public final class SaneadorTamanho {

    private static final Logger LOG = Logger.getLogger(SaneadorTamanho.class.getName());

    /** tabela (minúscula, qualificada) -> coluna (minúscula) -> tamanho máximo. */
    private static final Map<String, Map<String, Integer>> CACHE_LIMITES =
            new ConcurrentHashMap<String, Map<String, Integer>>();

    /** "step|tabela.coluna" -> [quantidade de ajustes]. */
    private static final Map<String, int[]> AJUSTES =
            new ConcurrentHashMap<String, int[]>();

    private SaneadorTamanho() {}

    // ── API ───────────────────────────────────────────────────────────────────

    /**
     * Envolve o PreparedStatement de um INSERT para que todo {@code setString}
     * caiba na coluna correspondente. Se o SQL não puder ser interpretado, o
     * statement original é devolvido intacto (nunca piora o comportamento).
     */
    public static PreparedStatement envolver(Connection destino, PreparedStatement pst,
                                             String sqlInsert, String stepNome) {
        if (pst == null || sqlInsert == null) return pst;
        try {
            Insert alvo = parseInsert(sqlInsert);
            if (alvo == null) return pst;

            Map<String, Integer> limites = limitesDaTabela(destino, alvo.tabela);
            if (limites.isEmpty()) return pst;

            // posição do "?" (1-based) -> tamanho máximo
            Map<Integer, Integer> maxPorParametro = new LinkedHashMap<Integer, Integer>();
            Map<Integer, String>  colPorParametro = new LinkedHashMap<Integer, String>();
            for (Map.Entry<Integer, String> e : alvo.colunaPorParametro.entrySet()) {
                Integer max = limites.get(e.getValue());
                if (max != null && max > 0) {
                    maxPorParametro.put(e.getKey(), max);
                    colPorParametro.put(e.getKey(), e.getValue());
                }
            }
            if (maxPorParametro.isEmpty()) return pst;

            return (PreparedStatement) Proxy.newProxyInstance(
                    SaneadorTamanho.class.getClassLoader(),
                    new Class<?>[]{PreparedStatement.class},
                    new Handler(pst, alvo.tabela, stepNome, maxPorParametro, colPorParametro));
        } catch (RuntimeException e) {
            LOG.warning("[Saneador] Nao foi possivel envolver o INSERT (" + e + ") — seguindo sem saneamento.");
            return pst;
        }
    }

    /**
     * Loga e zera o resumo de ajustes do step. Chamado automaticamente ao
     * contabilizar inseridos, para o número aparecer junto do resultado.
     */
    public static void resumir(String stepNome) {
        String prefixo = stepNome + "|";
        List<String> partes = new ArrayList<String>();
        int total = 0;
        java.util.Iterator<Map.Entry<String, int[]>> it = AJUSTES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, int[]> e = it.next();
            if (!e.getKey().startsWith(prefixo)) continue;
            partes.add(e.getKey().substring(prefixo.length()) + "(" + e.getValue()[0] + ")");
            total += e.getValue()[0];
            it.remove();
        }
        if (total > 0) {
            LOG.info("[" + stepNome + "] Saneamento: " + total
                   + " valor(es) ajustado(s) para caber no destino — " + join(partes));
        }
    }

    /** Descarta caches — usado pelos smokes. */
    public static void limparCaches() {
        CACHE_LIMITES.clear();
        AJUSTES.clear();
    }

    // ── Saneamento do valor ───────────────────────────────────────────────────

    /**
     * Devolve um valor que caiba em {@code max}, degradando na ordem:
     * espaços → separadores de documento → zeros à esquerda → corte.
     * Retorna o próprio valor quando já cabe.
     */
    public static String ajustar(String valor, int max) {
        if (valor == null) return null;
        if (valor.length() <= max) return valor;

        // 1) espaço em excesso
        String v = valor.trim().replaceAll("\\s+", " ");
        if (v.length() <= max) return v;

        // 2) valor "de documento" (só dígitos e separadores): tira a pontuação
        if (v.matches("[0-9.\\-/ ]+")) {
            String digitos = v.replaceAll("[^0-9]", "");
            if (digitos.length() <= max) return digitos;
            // 3) zeros à esquerda são preenchimento, não informação
            String semZeros = digitos.replaceFirst("^0+", "");
            if (semZeros.isEmpty()) return "";           // era só zero: campo vazio é mais honesto
            if (semZeros.length() <= max) return semZeros;
            v = semZeros;
        }

        // 4) último caso: corta
        return v.substring(0, max);
    }

    // ── Metadados do destino ──────────────────────────────────────────────────

    /** coluna (minúscula) -> tamanho máximo, para colunas de texto da tabela. */
    static Map<String, Integer> limitesDaTabela(Connection destino, String tabela) {
        Map<String, Integer> cache = CACHE_LIMITES.get(tabela);
        if (cache != null) return cache;

        Map<String, Integer> limites = new LinkedHashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = destino.createStatement();
            rs = st.executeQuery("SELECT * FROM " + tabela + " WHERE 1=0");
            ResultSetMetaData m = rs.getMetaData();
            for (int i = 1; i <= m.getColumnCount(); i++) {
                int tipo = m.getColumnType(i);
                if (tipo != Types.CHAR && tipo != Types.VARCHAR && tipo != Types.NVARCHAR
                    && tipo != Types.NCHAR && tipo != Types.LONGVARCHAR && tipo != Types.LONGNVARCHAR) continue;
                int max = m.getPrecision(i);
                if (max <= 0) continue;
                limites.put(m.getColumnName(i).toLowerCase(), Integer.valueOf(max));
            }
        } catch (SQLException e) {
            LOG.warning("[Saneador] Sem metadados de " + tabela + ": " + e.getMessage());
        } finally {
            StepBase.close(rs); StepBase.close(st);
        }
        CACHE_LIMITES.put(tabela, limites);
        return limites;
    }

    // ── Parsing do INSERT ─────────────────────────────────────────────────────

    static final class Insert {
        String tabela;                                   // qualificada, minúscula, sem crases
        Map<Integer, String> colunaPorParametro = new LinkedHashMap<Integer, String>();
    }

    /**
     * Mapeia cada "?" do INSERT para o nome da coluna correspondente.
     * Literais na lista de VALUES (ex.: {@code ...,34,0,1)}) são pulados
     * corretamente porque o casamento é posicional item a item.
     */
    static Insert parseInsert(String sql) {
        String s = sql.trim();
        String low = s.toLowerCase();
        if (!low.startsWith("insert")) return null;

        int pInto = low.indexOf("into");
        if (pInto < 0) return null;
        int pAbre = s.indexOf('(', pInto);
        if (pAbre < 0) return null;

        String tabela = s.substring(pInto + 4, pAbre).trim().replace("`", "").toLowerCase();
        if (tabela.isEmpty()) return null;

        int pFecha = fechamento(s, pAbre);
        if (pFecha < 0) return null;
        List<String> colunas = itensTopo(s.substring(pAbre + 1, pFecha));

        int pValues = low.indexOf("values", pFecha);
        if (pValues < 0) return null;
        int vAbre = s.indexOf('(', pValues);
        if (vAbre < 0) return null;
        int vFecha = fechamento(s, vAbre);
        if (vFecha < 0) return null;
        List<String> valores = itensTopo(s.substring(vAbre + 1, vFecha));

        if (colunas.isEmpty() || colunas.size() != valores.size()) return null;

        Insert ins = new Insert();
        ins.tabela = tabela;
        int param = 0;
        for (int i = 0; i < valores.size(); i++) {
            if ("?".equals(valores.get(i).trim())) {
                param++;
                ins.colunaPorParametro.put(Integer.valueOf(param),
                        colunas.get(i).trim().replace("`", "").toLowerCase());
            } else if (valores.get(i).indexOf('?') >= 0) {
                // expressão com "?" dentro (ex.: COALESCE(?,0)) — conta o parâmetro,
                // mas não associa a coluna: melhor não sanear do que sanear errado.
                for (int c = 0; c < valores.get(i).length(); c++)
                    if (valores.get(i).charAt(c) == '?') param++;
            }
        }
        return ins;
    }

    /** Índice do ')' que fecha o '(' em {@code abre}, ignorando aspas. */
    private static int fechamento(String s, int abre) {
        int nivel = 0; char aspa = 0;
        for (int i = abre; i < s.length(); i++) {
            char c = s.charAt(i);
            if (aspa != 0) { if (c == aspa) aspa = 0; continue; }
            if (c == '\'' || c == '"') { aspa = c; continue; }
            if (c == '(') nivel++;
            else if (c == ')' && --nivel == 0) return i;
        }
        return -1;
    }

    /** Quebra por vírgula no nível 0 de parênteses, ignorando aspas. */
    private static List<String> itensTopo(String corpo) {
        List<String> out = new ArrayList<String>();
        int nivel = 0; char aspa = 0; StringBuilder atual = new StringBuilder();
        for (int i = 0; i < corpo.length(); i++) {
            char c = corpo.charAt(i);
            if (aspa != 0) { atual.append(c); if (c == aspa) aspa = 0; continue; }
            if (c == '\'' || c == '"') { aspa = c; atual.append(c); continue; }
            if (c == '(') nivel++;
            if (c == ')') nivel--;
            if (c == ',' && nivel == 0) { out.add(atual.toString()); atual.setLength(0); continue; }
            atual.append(c);
        }
        if (atual.length() > 0) out.add(atual.toString());
        return out;
    }

    private static String join(List<String> partes) {
        StringBuilder sb = new StringBuilder();
        for (String p : partes) { if (sb.length() > 0) sb.append(", "); sb.append(p); }
        return sb.toString();
    }

    private static void registrar(String stepNome, String tabela, String coluna,
                                  String original, String ajustado, int max) {
        String chave = stepNome + "|" + tabela + "." + coluna;
        int[] n = AJUSTES.get(chave);
        if (n == null) { n = new int[1]; AJUSTES.put(chave, n); }
        n[0]++;
        if (n[0] == 1) {
            LOG.warning("[" + stepNome + "] " + tabela + "." + coluna + " excede " + max
                      + " caractere(s): \"" + amostra(original) + "\" -> \"" + amostra(ajustado)
                      + "\" (valor ajustado, registro mantido)");
        }
    }

    private static String amostra(String v) {
        if (v == null) return "";
        return v.length() > 40 ? v.substring(0, 40) + "..." : v;
    }

    // ── Proxy ─────────────────────────────────────────────────────────────────

    private static final class Handler implements InvocationHandler {
        private final PreparedStatement alvo;
        private final String tabela;
        private final String stepNome;
        private final Map<Integer, Integer> maxPorParametro;
        private final Map<Integer, String> colPorParametro;

        Handler(PreparedStatement alvo, String tabela, String stepNome,
                Map<Integer, Integer> maxPorParametro, Map<Integer, String> colPorParametro) {
            this.alvo = alvo;
            this.tabela = tabela;
            this.stepNome = stepNome;
            this.maxPorParametro = maxPorParametro;
            this.colPorParametro = colPorParametro;
        }

        @Override
        public Object invoke(Object proxy, Method metodo, Object[] args) throws Throwable {
            if ("setString".equals(metodo.getName()) && args != null && args.length == 2
                && args[0] instanceof Integer && (args[1] == null || args[1] instanceof String)) {

                Integer pos = (Integer) args[0];
                Integer max = maxPorParametro.get(pos);
                String  valor = (String) args[1];
                if (max != null && valor != null && valor.length() > max.intValue()) {
                    String novo = ajustar(valor, max.intValue());
                    registrar(stepNome, tabela, colPorParametro.get(pos), valor, novo, max.intValue());
                    args[1] = novo;
                }
            }
            try {
                return metodo.invoke(alvo, args);
            } catch (InvocationTargetException e) {
                throw e.getCause();          // SQLException chega inteira ao step
            }
        }
    }
}

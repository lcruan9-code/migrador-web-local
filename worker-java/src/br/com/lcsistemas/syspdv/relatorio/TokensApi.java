package br.com.lcsistemas.syspdv.relatorio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Tokens do portal de API — as credenciais que um consumidor externo usa para ler os relatórios
 * e consultar status.
 *
 * <p><b>O token em claro só existe uma vez.</b> O arquivo guarda o SHA-256 e os 6 primeiros
 * caracteres (para o admin reconhecer qual é qual na lista). Quem perdeu o token gera outro e
 * revoga o antigo — nenhuma tela e nenhum arquivo podem devolver o segredo depois.
 *
 * <p>Também aceita tokens fixos vindos da variável de ambiente {@code RELATORIO_TOKENS}
 * (separados por vírgula), para o primeiro acesso e para ambientes onde o arquivo não persiste.
 */
public final class TokensApi {

    private static final File ARQ = new File(System.getProperty("user.dir"), "api-tokens.json");
    private static final ObjectMapper M = new ObjectMapper();
    private static final SecureRandom RNG = new SecureRandom();
    private static final int MAX_TOKENS = 50;

    /** Token gerado: o valor em claro vive apenas neste objeto, no caminho da resposta HTTP. */
    public static final class Criado {
        public final String id;
        public final String nome;
        public final String token;
        Criado(String id, String nome, String token) { this.id = id; this.nome = nome; this.token = token; }
    }

    private static final List<Registro> REGISTROS = new ArrayList<Registro>();

    static { carregar(); }

    private TokensApi() {}

    // ── uso ──────────────────────────────────────────────────────────────────

    /** true quando o token confere; marca o uso para a lista do admin mostrar atividade. */
    public static synchronized boolean valido(String token) {
        if (token == null) return false;
        String t = token.trim();
        if (t.isEmpty()) return false;
        for (String fixo : tokensDoAmbiente()) {
            if (igualSeguro(fixo, t)) return true;
        }
        String hash = sha256(t);
        for (Registro r : REGISTROS) {
            if (igualSeguro(r.hash, hash)) {
                r.ultimoUsoMs = System.currentTimeMillis();
                r.usos++;
                salvar();
                return true;
            }
        }
        return false;
    }

    /** Cria um token novo. O valor em claro volta aqui e nunca mais. */
    public static synchronized Criado criar(String nome) {
        if (REGISTROS.size() >= MAX_TOKENS) {
            throw new IllegalStateException("Limite de " + MAX_TOKENS + " tokens atingido — revogue os que não usa.");
        }
        String limpo = (nome == null || nome.trim().isEmpty()) ? "sem nome" : nome.trim();
        if (limpo.length() > 60) limpo = limpo.substring(0, 60);

        byte[] bytes = new byte[24];
        RNG.nextBytes(bytes);
        String token = "lcmig_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        Registro r = new Registro();
        r.id = Long.toHexString(System.currentTimeMillis()) + Integer.toHexString(RNG.nextInt(0x10000));
        r.nome = limpo;
        r.hash = sha256(token);
        r.prefixo = token.substring(0, 12);
        r.criadoMs = System.currentTimeMillis();
        REGISTROS.add(r);
        salvar();
        return new Criado(r.id, r.nome, token);
    }

    /** @return true se havia um token com esse id para revogar. */
    public static synchronized boolean revogar(String id) {
        if (id == null) return false;
        for (int i = 0; i < REGISTROS.size(); i++) {
            if (id.equals(REGISTROS.get(i).id)) {
                REGISTROS.remove(i);
                salvar();
                return true;
            }
        }
        return false;
    }

    /** Lista para o painel — sem o segredo, só o prefixo e a atividade. */
    public static synchronized ArrayNode listar() {
        ArrayNode arr = M.createArrayNode();
        for (Registro r : REGISTROS) {
            ObjectNode o = arr.addObject();
            o.put("id", r.id);
            o.put("nome", r.nome);
            o.put("prefixo", r.prefixo);
            o.put("criadoEm", r.criadoMs);
            o.put("ultimoUso", r.ultimoUsoMs);
            o.put("usos", r.usos);
        }
        return arr;
    }

    /** Quantos tokens fixos vieram do ambiente (o painel avisa que existem, sem mostrá-los). */
    public static int quantidadeDoAmbiente() { return tokensDoAmbiente().size(); }

    // ── internos ─────────────────────────────────────────────────────────────

    private static List<String> tokensDoAmbiente() {
        List<String> out = new ArrayList<String>();
        String v = System.getenv("RELATORIO_TOKENS");
        if (v == null || v.trim().isEmpty()) return out;
        for (String t : v.split(",")) {
            String s = t.trim();
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    /** Comparação em tempo constante — não vaza o quanto do token o atacante já acertou. */
    private static boolean igualSeguro(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256(String v) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(v.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(64);
            for (byte b : d) sb.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 indisponível na JVM", e);
        }
    }

    private static void carregar() {
        try {
            if (!ARQ.exists()) return;
            JsonNode raiz = M.readTree(ARQ);
            JsonNode arr = raiz.get("tokens");
            if (arr == null || !arr.isArray()) return;
            for (JsonNode n : arr) {
                Registro r = new Registro();
                r.id = n.path("id").asText("");
                r.nome = n.path("nome").asText("sem nome");
                r.hash = n.path("hash").asText("");
                r.prefixo = n.path("prefixo").asText("");
                r.criadoMs = n.path("criadoMs").asLong(0);
                r.ultimoUsoMs = n.path("ultimoUsoMs").asLong(0);
                r.usos = n.path("usos").asLong(0);
                if (!r.id.isEmpty() && !r.hash.isEmpty()) REGISTROS.add(r);
            }
        } catch (Exception ignored) {
            // arquivo corrompido: começa vazio em vez de derrubar o worker
        }
    }

    private static void salvar() {
        try {
            ObjectNode raiz = M.createObjectNode();
            ArrayNode arr = raiz.putArray("tokens");
            for (Registro r : REGISTROS) {
                ObjectNode o = arr.addObject();
                o.put("id", r.id);
                o.put("nome", r.nome);
                o.put("hash", r.hash);
                o.put("prefixo", r.prefixo);
                o.put("criadoMs", r.criadoMs);
                o.put("ultimoUsoMs", r.ultimoUsoMs);
                o.put("usos", r.usos);
            }
            M.writerWithDefaultPrettyPrinter().writeValue(ARQ, raiz);
        } catch (Exception ignored) {}
    }

    private static final class Registro {
        String id, nome, hash, prefixo;
        long criadoMs, ultimoUsoMs, usos;
    }
}

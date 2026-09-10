package br.com.lcsistemas.syspdv;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.File;

/**
 * Configuração operacional editável em runtime (sem recompilar).
 *
 * <p>Precedência: valor salvo em {@code config-runtime.json} → variável de
 * ambiente → default. Alterações via painel admin são persistidas no arquivo.
 *
 * <ul>
 *   <li><b>concorrencia</b> — migrações simultâneas (env {@code MIGRACOES_SIMULTANEAS}, default 2)</li>
 *   <li><b>retencaoHoras</b> — horas até a limpeza remover o job (env {@code RETENCAO_HORAS}, default 48)</li>
 *   <li><b>adminSenha</b> — senha do portal admin (env {@code ADMIN_SENHA}, default "lcadmin") — só env</li>
 * </ul>
 */
public final class ConfigRuntime {

    private static final File ARQ =
        new File(System.getProperty("user.dir"), "config-runtime.json");
    private static final ObjectMapper M = new ObjectMapper();

    private static volatile int concorrencia  = envInt("MIGRACOES_SIMULTANEAS", 2);
    private static volatile int retencaoHoras = envInt("RETENCAO_HORAS", 48);

    static { carregar(); }

    private ConfigRuntime() {}

    public static synchronized int getConcorrencia()  { return concorrencia; }
    public static synchronized int getRetencaoHoras() { return retencaoHoras; }

    /** Atualiza e persiste. Valores nulos/ inválidos são ignorados. */
    public static synchronized void atualizar(Integer conc, Integer ret) {
        if (conc != null && conc >= 1 && conc <= 10)   concorrencia  = conc;
        if (ret  != null && ret  >= 1 && ret  <= 8760) retencaoHoras = ret;   // até 1 ano
        salvar();
    }

    // ── Senha do painel admin ─────────────────────────────────────────────────

    /** Fuso do escritório. A senha vira à meia-noite de Brasília, não do UTC. */
    private static final java.time.ZoneId FUSO_LC = fuso();

    private static java.time.ZoneId fuso() {
        try { return java.time.ZoneId.of("America/Sao_Paulo"); }
        catch (Exception e) { return java.time.ZoneId.systemDefault(); }
    }

    /**
     * Senha do dia: {@code "lc" + (dia do mês + 10)}.
     *
     * <pre>
     * dia 1  → lc11      dia 10 → lc20      dia 30 → lc40      dia 31 → lc41
     * </pre>
     *
     * <p><b>Para que serve:</b> o Ruan precisa passar a senha para alguém sem entregar a regra.
     * Uma senha fixa, uma vez dita, vale para sempre; a do dia expira à meia-noite sozinha.
     *
     * <p><b>O que ela NÃO é:</b> segredo forte. São 31 valores possíveis e a regra é simples —
     * quem receber duas senhas em dias seguidos deduz a fórmula. Serve para não deixar o painel
     * aberto e para limitar no tempo quem recebeu acesso pontual; não serve como barreira contra
     * alguém que queira entrar de fora. Por isso o painel continua atrás do túnel e a senha
     * segue sendo conferida no servidor, nunca no navegador.
     *
     * <p>Calculada no fuso de Brasília: no UTC ela viraria às 21h locais.
     */
    public static String senhaDoDia() {
        return senhaDoDia(java.time.LocalDate.now(FUSO_LC));
    }

    /** A fórmula isolada, para o smoke poder testar dia 1, 30 e 31 sem esperar a data chegar. */
    static String senhaDoDia(java.time.LocalDate data) {
        return "lc" + (data.getDayOfMonth() + 10);
    }

    /**
     * Confere a senha do painel.
     *
     * <p>Aceita a senha do dia <b>e</b> o valor de {@code ADMIN_SENHA}, quando essa variável
     * estiver definida no ambiente do worker. Os dois de propósito: a máquina de produção já roda
     * com uma senha fixa nessa variável, e fazer a fórmula substituí-la deixaria de fora quem já
     * usa a antiga — inclusive script. Quem quiser que <b>só</b> a senha do dia valha, apaga a
     * variável:
     *
     * <pre>
     * [Environment]::SetEnvironmentVariable('ADMIN_SENHA', $null, 'User')
     * </pre>
     *
     * <p>Comparação em tempo constante: com 31 senhas possíveis, vazar o tamanho do acerto por
     * tempo de resposta seria dar meia resposta de graça.
     */
    public static boolean senhaValida(String informada) {
        if (informada == null) return false;
        String s = informada.trim();
        if (s.isEmpty()) return false;
        if (igualSeguro(s, senhaDoDia())) return true;
        String fixa = System.getenv("ADMIN_SENHA");
        return fixa != null && !fixa.trim().isEmpty() && igualSeguro(s, fixa.trim());
    }

    private static boolean igualSeguro(String a, String b) {
        return java.security.MessageDigest.isEqual(
            a.getBytes(java.nio.charset.StandardCharsets.UTF_8),
            b.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    // ── internos ──────────────────────────────────────────────────────────────
    private static int envInt(String chave, int def) {
        try { String v = System.getenv(chave); return (v == null || v.trim().isEmpty()) ? def : Integer.parseInt(v.trim()); }
        catch (NumberFormatException e) { return def; }
    }

    private static void carregar() {
        try {
            if (ARQ.exists()) {
                JsonNode n = M.readTree(ARQ);
                if (n.has("concorrencia"))  concorrencia  = n.get("concorrencia").asInt(concorrencia);
                if (n.has("retencaoHoras")) retencaoHoras = n.get("retencaoHoras").asInt(retencaoHoras);
            }
        } catch (Exception ignored) {}
    }

    private static void salvar() {
        try {
            ObjectNode o = M.createObjectNode();
            o.put("concorrencia",  concorrencia);
            o.put("retencaoHoras", retencaoHoras);
            M.writerWithDefaultPrettyPrinter().writeValue(ARQ, o);
        } catch (Exception ignored) {}
    }
}

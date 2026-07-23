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

    /** Senha do admin — somente via env (não persistida); default para uso local. */
    public static String adminSenha() {
        String s = System.getenv("ADMIN_SENHA");
        return (s == null || s.isEmpty()) ? "lcadmin" : s;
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

package br.com.lcsistemas.syspdv;

import java.time.LocalDate;

/**
 * Fixa a senha do painel admin: {@code "lc" + (dia do mês + 10)}.
 *
 * <p>Pedido do Ruan em 10/09/2026, com o motivo: ele precisa passar a senha para alguém sem
 * entregar a regra. Senha fixa, uma vez dita, vale para sempre; a do dia expira sozinha.
 *
 * <p>Os dias de virada são testados pela fórmula isolada, para não depender de esperar o
 * calendário: 1 → lc11, 10 → lc20, 30 → lc40, 31 → lc41.
 */
public class SenhaDoDiaSmoke {

    private static int falhas = 0;

    public static void main(String[] args) {
        aFormula();
        osDiasDeVirada();
        oQueValeEOQueNaoVale();
        hojeConfere();

        System.out.println(falhas == 0 ? "\nSMOKE OK — senha do dia conforme.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void aFormula() {
        System.out.println("=== a fórmula ===");
        check("lc11".equals(ConfigRuntime.senhaDoDia(LocalDate.of(2026, 9, 1))),  "dia 1 → lc11");
        check("lc20".equals(ConfigRuntime.senhaDoDia(LocalDate.of(2026, 9, 10))), "dia 10 → lc20");
        check("lc21".equals(ConfigRuntime.senhaDoDia(LocalDate.of(2026, 9, 11))), "dia 11 → lc21");
        check("lc25".equals(ConfigRuntime.senhaDoDia(LocalDate.of(2026, 9, 15))), "dia 15 → lc25");
    }

    private static void osDiasDeVirada() {
        System.out.println("\n=== fim de mês e reinício ===");
        check("lc40".equals(ConfigRuntime.senhaDoDia(LocalDate.of(2026, 9, 30))), "30/09 → lc40");
        check("lc11".equals(ConfigRuntime.senhaDoDia(LocalDate.of(2026, 10, 1))), "01/10 reinicia em lc11");
        check("lc41".equals(ConfigRuntime.senhaDoDia(LocalDate.of(2026, 10, 31))), "31/10 → lc41");
        // fevereiro é o mês curto: o 28 (ou 29) não muda a regra, só encurta o ciclo
        check("lc38".equals(ConfigRuntime.senhaDoDia(LocalDate.of(2026, 2, 28))), "28/02 → lc38");
        check("lc39".equals(ConfigRuntime.senhaDoDia(LocalDate.of(2028, 2, 29))), "29/02 (bissexto) → lc39");
        check("lc11".equals(ConfigRuntime.senhaDoDia(LocalDate.of(2026, 3, 1))),  "01/03 reinicia em lc11");
    }

    private static void oQueValeEOQueNaoVale() {
        System.out.println("\n=== o que o servidor aceita ===");
        String hoje = ConfigRuntime.senhaDoDia();
        check(ConfigRuntime.senhaValida(hoje), "a senha de hoje (" + hoje + ") entra");
        check(ConfigRuntime.senhaValida(" " + hoje + " "), "espaço em volta não atrapalha quem digitou");
        check(!ConfigRuntime.senhaValida(null), "nulo não entra");
        check(!ConfigRuntime.senhaValida(""), "vazio não entra");
        check(!ConfigRuntime.senhaValida("lc"), "só o prefixo não entra");
        check(!ConfigRuntime.senhaValida(hoje + "0"), "senha com sufixo não entra");

        // A senha de ontem e a de amanhã NÃO valem — é isso que faz o acesso expirar.
        LocalDate d = LocalDate.now();
        String ontem  = ConfigRuntime.senhaDoDia(d.minusDays(1));
        String amanha = ConfigRuntime.senhaDoDia(d.plusDays(1));
        if (!ontem.equals(hoje)) {
            check(!ConfigRuntime.senhaValida(ontem), "a de ontem (" + ontem + ") já não entra");
        }
        if (!amanha.equals(hoje)) {
            check(!ConfigRuntime.senhaValida(amanha), "a de amanhã (" + amanha + ") ainda não entra");
        }

        // Se a máquina tiver ADMIN_SENHA definida, ela continua valendo — é o que evita
        // derrubar quem já usa a senha antiga (produção roda com uma).
        String fixa = System.getenv("ADMIN_SENHA");
        if (fixa != null && !fixa.trim().isEmpty()) {
            check(ConfigRuntime.senhaValida(fixa.trim()),
                  "ADMIN_SENHA do ambiente também entra (compatibilidade)");
            System.out.println("  info  esta máquina tem ADMIN_SENHA definida; para só a senha do "
                + "dia valer, apague a variável (escopo User).");
        } else {
            System.out.println("  info  esta máquina não tem ADMIN_SENHA — só a senha do dia vale.");
        }
    }

    private static void hojeConfere() {
        System.out.println("\n=== hoje ===");
        LocalDate hoje = LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"));
        String esperada = "lc" + (hoje.getDayOfMonth() + 10);
        check(esperada.equals(ConfigRuntime.senhaDoDia()),
              "dia " + hoje.getDayOfMonth() + " → " + esperada + " (deu " + ConfigRuntime.senhaDoDia() + ")");
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }
}

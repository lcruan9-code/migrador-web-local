package br.com.lcsistemas.syspdv.interage.step;

/**
 * Fixa como o telefone do INTERAGE chega ao campo próprio.
 *
 * <p>O defeito que isto trava: a origem tem mais lugares de telefone do que o destino tem
 * colunas. Com o mapeamento fixo (FONE1 → telefone, FONE2 → comercial), cliente que só tinha o
 * segundo preenchido ficava com o cadastro <b>sem telefone</b>, e quem tinha o número no
 * CONTATO ficava sem os dois — o número aparecia só na obs, que é onde ninguém procura.
 *
 * <p>E a trava do outro lado: o CONTATO é texto livre ("MARIA 99999-1234"). Sem o piso de
 * dígitos, um contato chamado "JOAO 2" viraria o telefone "2" — pior que o campo vazio, porque
 * parece preenchido.
 */
public class InterageFonesSmoke {

    private static int falhas = 0;

    public static void main(String[] args) {
        aEscadaDosCamposDedicados();
        oContatoComoUltimoRecurso();
        oQueNaoPodeVirarTelefone();

        System.out.println(falhas == 0 ? "\nSMOKE OK — telefones do INTERAGE conformes.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void aEscadaDosCamposDedicados() {
        System.out.println("=== campos dedicados (FONE1 / FONE2) ===");
        eq("7599998888", InterageStepBase.primeiroFone(14, "(75) 9999-8888", "7533334444"),
           "com os dois preenchidos, vale o primeiro");
        eq("7533334444", InterageStepBase.primeiroFone(14, "", "7533334444"),
           "so' o FONE2 preenchido: o telefone NAO fica vazio — era o defeito");
        eq("7533334444", InterageStepBase.primeiroFone(14, "   ", "7533334444"),
           "espacos contam como vazio");
        eq("7533334444", InterageStepBase.primeiroFone(14, "()-", "7533334444"),
           "campo so' com pontuacao nao segura a vez");
        eq("", InterageStepBase.primeiroFone(14, "", ""),
           "sem nenhum, devolve vazio em vez de lixo");
        eq("7599998888", InterageStepBase.primeiroFone(14, "(0xx75) 9999-8888"),
           "marcador legado (0xx) e' limpo pelo tratamento que ja' existia");
    }

    private static void oContatoComoUltimoRecurso() {
        System.out.println("\n=== CONTATO (texto livre) ===");
        eq("7599991234", InterageStepBase.foneDeTextoLivre("MARIA (75) 9999-1234", 14),
           "numero dentro do nome do contato e' recuperado");
        eq("33334444", InterageStepBase.foneDeTextoLivre("SETOR COMPRAS 3333-4444", 14),
           "fixo sem DDD (8 digitos) tambem vale");
    }

    private static void oQueNaoPodeVirarTelefone() {
        System.out.println("\n=== o piso de digitos ===");
        eq("", InterageStepBase.foneDeTextoLivre("JOAO 2", 14),
           "contato 'JOAO 2' NAO vira o telefone '2'");
        eq("", InterageStepBase.foneDeTextoLivre("SALA 305", 14),
           "numero de sala nao e' telefone");
        eq("", InterageStepBase.foneDeTextoLivre("MARIA DA SILVA", 14),
           "contato sem numero nenhum devolve vazio");
        eq("", InterageStepBase.foneDeTextoLivre("RAMAL 1234", 14),
           "ramal de 4 digitos nao preenche o campo de telefone");
        eq("", InterageStepBase.foneDeTextoLivre(null, 14), "null nao quebra");
        eq("", InterageStepBase.foneDeTextoLivre("", 14), "vazio nao quebra");
    }

    private static void eq(String esperado, String obtido, String msg) {
        boolean ok = esperado.equals(obtido);
        System.out.println((ok ? "  ok    " : "  FALHA ") + msg
            + (ok ? "" : "  (esperava \"" + esperado + "\", veio \"" + obtido + "\")"));
        if (!ok) falhas++;
    }
}

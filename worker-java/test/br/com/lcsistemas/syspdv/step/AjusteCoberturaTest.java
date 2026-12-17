package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * GUARDA: todo adaptador que migra tem de rodar a correcao de GTIN e o resgate de telefone.
 *
 * <p>Por que existe: em 16/12/2026 a correcao de GTIN entrou no {@code AjusteGeralStep} e
 * 87 adaptadores a ganharam de graca — mas SYSPDV e HOST-HOTLINE usam ajustes por entidade
 * e ficaram de fora em silencio. O cliente so' descobriu na migracao entregue (17/12/2026),
 * com GTIN invalido no cadastro. Um adaptador novo que esqueca o ajuste reprova AQUI, nao
 * no cliente.
 */
class AjusteCoberturaTest {

    /** O AjusteGeral faz as duas coisas (vale o ExcelAjusteGeralStep tambem). */
    private static final String[] COBRE_TUDO = { "AjusteGeralStep" };
    /** Ou a combinacao por entidade, que chama corrigirGtinMem e resgatarTelefoneMem. */
    private static final String[] COBRE_POR_ENTIDADE = { "AjusteProdutoStep", "AjusteFornecedorStep" };

    private static Path raizFontes() {
        Path p = Paths.get("src", "br", "com", "lcsistemas");
        if (Files.isDirectory(p)) return p;
        Path alt = Paths.get("worker-java", "src", "br", "com", "lcsistemas");
        if (Files.isDirectory(alt)) return alt;
        throw new IllegalStateException("nao achei src/br/com/lcsistemas a partir de "
            + Paths.get("").toAbsolutePath());
    }

    @Test
    @DisplayName("todo adaptador que monta steps roda o ajuste de GTIN e telefone")
    void todoAdaptadorRodaOAjuste() throws IOException {
        List<String> semAjuste = new ArrayList<>();
        int conferidos = 0;

        try (Stream<Path> fontes = Files.walk(raizFontes())) {
            for (Path f : (Iterable<Path>) fontes.filter(Files::isRegularFile)
                    .filter(x -> x.getFileName().toString().startsWith("Migracao"))
                    .filter(x -> x.getFileName().toString().endsWith(".java"))::iterator) {

                String src = new String(Files.readAllBytes(f), StandardCharsets.UTF_8);

                // Stub nao implementado (Gdoor 6/7) nao migra nada: nao tem o que ajustar.
                if (src.contains("UnsupportedOperationException")) continue;
                // So interessa quem monta lista de steps.
                if (!src.contains("steps.add(") && !src.contains("new ProdutoStep()")) continue;

                conferidos++;
                boolean ok = contemTodos(src, COBRE_TUDO) || contemTodos(src, COBRE_POR_ENTIDADE);
                if (!ok) semAjuste.add(f.getFileName().toString());
            }
        }

        assertTrue(conferidos > 50, "esperava dezenas de adaptadores, achei " + conferidos);
        assertEquals(List.of(), semAjuste,
            "adaptador sem correcao de GTIN/telefone — adicione AjusteGeralStep, ou os "
            + "AjusteProdutoStep + AjusteFornecedorStep do pacote");
    }

    private static boolean contemTodos(String src, String[] nomes) {
        // Tem de ser instanciacao de verdade: "new X()" ou "new br.com...step.X()" ou
        // "new ExcelX()". Mencao em comentario NAO conta — foi assim que a mutacao de
        // 17/12/2026 sobreviveu com um simples contains().
        for (String n : nomes) {
            if (!java.util.regex.Pattern.compile("new\\s+(?:[\\w.]+\\.)?\\w*" + n + "\\s*\\(")
                    .matcher(src).find()) return false;
        }
        return true;
    }

    @Test
    @DisplayName("os ajustes por entidade realmente chamam a regra, nao so existem")
    void ajustesPorEntidadeChamamARegra() throws IOException {
        // O guarda acima ve o ADAPTADOR; este ve o CONTEUDO do step. Sem ele, apagar a
        // chamada de corrigirGtinMem dentro do AjusteProdutoStep passa despercebido, que
        // era exatamente o estado do SYSPDV ate 17/12/2026.
        for (String pacote : new String[] { "syspdv", "host_hotline" }) {
            exigir(pacote + "/step/ajuste/AjusteProdutoStep.java",    "corrigirGtinMem");
            exigir(pacote + "/step/ajuste/AjusteFornecedorStep.java", "resgatarTelefoneMem");
            exigir(pacote + "/step/ajuste/AjusteClienteStep.java",    "resgatarTelefoneMem");
        }
    }

    private static void exigir(String caminho, String chamada) throws IOException {
        Path f = raizFontes().resolve(caminho);
        assertTrue(Files.exists(f), "sumiu: " + caminho);
        String src = new String(Files.readAllBytes(f), StandardCharsets.UTF_8);
        assertTrue(src.contains(chamada + "("), caminho + " nao chama " + chamada);
    }

    @Test
    @DisplayName("os dois StepBase (syspdv e host_hotline) carregam a mesma regra")
    void asDuasCopiasTemAsDuasRegras() throws IOException {
        for (String caminho : new String[] { "syspdv/step/StepBase.java",
                                             "host_hotline/step/StepBase.java" }) {
            String src = new String(Files.readAllBytes(raizFontes().resolve(caminho)),
                                    StandardCharsets.UTF_8);
            assertTrue(src.contains("telefonesDaObs"),  caminho + " sem resgate de telefone");
            assertTrue(src.contains("corrigirGtinMem"), caminho + " sem corretor de GTIN");
        }
    }
}

package br.com.lcsistemas.syspdv.step;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code cliente.id_clientecanal} tem de ser 0 em TODOS os steps de cliente, de todos os
 * sistemas. Ver CONTRATO_MIGRACAO.md secao 5.
 *
 * <p><b>Por que existe este teste.</b> A coluna e {@code int(11) NOT NULL} sem default no
 * destino, entao todo step precisa informa-la — e e' justamente o tipo de constante que
 * alguem copia de outro sistema sem olhar. MEDIDO em 14/12/2026: 92 dos 97 steps de cliente
 * usavam 0 e 5 usavam 1 (RCA Farma, Controla Estoque, Pallas, Supermarket, Digisat). O
 * canal 1 nao existe na base nova, entao esses clientes entravam apontando para um canal
 * inexistente. Revisao de codigo nao pegou em nenhum dos 5; uma varredura pega.
 *
 * <p>O teste le os fontes porque a regra e sobre o SQL escrito, nao sobre o que roda: nao
 * da para instanciar 97 steps sem um banco de origem de cada sistema.
 */
@DisplayName("id_clientecanal e' 0 em todo step de cliente")
class ClienteCanalZeroTest {

    private static Path raizDosFontes;

    /** Pega o literal que esta na posicao do id_clientecanal dentro do VALUES. */
    private static final Pattern INSERT_CLIENTE =
        Pattern.compile("INSERT INTO\\s+lc_sistemas\\.cliente\\s*\\(([^)]*)\\)\\s*\"?\\s*"
                      + "(?:\\+\\s*\")?\\s*VALUES\\s*\\(([^;]*?)\\)\"", Pattern.DOTALL);

    @BeforeAll
    static void acharFontes() {
        raizDosFontes = Paths.get("src");
        Assumptions.assumeTrue(Files.isDirectory(raizDosFontes),
            "fontes nao encontrados a partir de " + Paths.get(".").toAbsolutePath());
    }

    @Test
    void nenhum_step_de_cliente_usa_canal_diferente_de_zero() throws IOException {
        List<String> suspeitos = new ArrayList<String>();

        try (Stream<Path> arquivos = Files.walk(raizDosFontes)) {
            for (Path p : (Iterable<Path>) arquivos
                    .filter(f -> f.toString().endsWith("ClienteStep.java"))::iterator) {
                String fonte = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
                // Junta a concatenacao Java ("..." + "...") para o SQL virar um texto so.
                String plano = fonte.replaceAll("\"\\s*\\+\\s*\\n?\\s*\"", "");

                Matcher m = INSERT_CLIENTE.matcher(plano);
                while (m.find()) {
                    String[] colunas = m.group(1).split(",");
                    int i = -1;
                    for (int k = 0; k < colunas.length; k++) {
                        if ("id_clientecanal".equals(colunas[k].trim())) { i = k; break; }
                    }
                    if (i < 0) continue;

                    String[] valores = m.group(2).split(",");
                    if (i >= valores.length) continue;
                    String valor = valores[i].trim();

                    // '?' = vem por setInt; conferido mais abaixo pelo numero do parametro.
                    if ("?".equals(valor)) {
                        if (temSetIntDiferenteDeZero(plano, i + 1)) {
                            suspeitos.add(p.getFileName() + " -> setInt(" + (i + 1) + ", != 0)");
                        }
                    } else if (!"0".equals(valor) && !valor.contains("CLIENTE_CANAL")) {
                        suspeitos.add(p.getFileName() + " -> " + valor);
                    }
                }
            }
        }

        assertTrue(suspeitos.isEmpty(),
            "id_clientecanal tem de ser 0 (CONTRATO_MIGRACAO secao 5). Fora da regra: "
            + suspeitos);
    }

    /** Procura {@code setInt(<pos>, X)} com X diferente de 0. */
    private static boolean temSetIntDiferenteDeZero(String fonte, int posicao) {
        Matcher m = Pattern.compile("setInt\\s*\\(\\s*" + posicao + "\\s*,\\s*([^)]+)\\)")
                           .matcher(fonte);
        while (m.find()) {
            String arg = m.group(1).trim();
            if (!"0".equals(arg) && !arg.contains("CLIENTE_CANAL")) return true;
        }
        return false;
    }
}

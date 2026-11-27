package br.com.lcsistemas.host_hotline.step;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Todo INSERT deste pacote passa pelo saneamento de tamanho de campo.
 *
 * <p><b>Por que um teste que lê o código-fonte.</b> O saneamento entrou na árvore
 * {@code syspdv} em 02/09/2026, mas {@code host_hotline} tem {@link StepBase} próprio e ficou
 * de fora — e ninguém notou, porque nada falha: o step simplesmente conta o registro como erro
 * e segue. Em 25/11/2026 o job 78f16de5 perdeu <b>168 produtos e 2 clientes</b> do cliente
 * HOST por "Value too long for column referencia", e a falta só apareceu quando a loja cobrou
 * os itens.
 *
 * <p>Um teste de comportamento não pegaria isso: cada step compila, roda e "passa". O que
 * precisa ser travado é a decisão — <b>nenhum INSERT chama {@code prepareStatement} direto</b>
 * — e ela mora no texto do step.
 */
class InsertComSaneamentoTest {

    /** Rodando pela raiz do worker-java (é como o run-tests.bat chama). */
    private static final String RAIZ = "src/br/com/lcsistemas/host_hotline/step";

    @Test
    void nenhumStepPreparaInsertSemSaneamento() throws IOException {
        File dir = new File(RAIZ);
        Assumptions.assumeTrue(dir.isDirectory(),
            "fontes do host_hotline nao encontradas a partir de " + new File(".").getAbsolutePath());

        List<String> culpados = new ArrayList<String>();
        for (File f : listarJava(dir)) {
            if ("StepBase.java".equals(f.getName())) continue;   // é quem embrulha
            String fonte = new String(Files.readAllBytes(f.toPath()), Charset.forName("UTF-8"));
            int i = fonte.indexOf("prepareStatement(");
            while (i >= 0) {
                if (ehInsert(fonte, i)) culpados.add(f.getName() + " (offset " + i + ")");
                i = fonte.indexOf("prepareStatement(", i + 1);
            }
        }

        assertTrue(culpados.isEmpty(),
            "INSERT sem saneamento de tamanho — troque por prepararInsert(my, ...), senao um"
            + " campo longo derruba o registro inteiro (job 78f16de5: 168 produtos perdidos): "
            + culpados);
    }

    /** O SQL logo depois da chamada é um INSERT? SELECT e UPDATE não precisam de saneamento. */
    private static boolean ehInsert(String fonte, int posChamada) {
        int fim = Math.min(fonte.length(), posChamada + 400);
        String trecho = fonte.substring(posChamada, fim).toUpperCase();
        int ins = trecho.indexOf("INSERT");
        if (ins < 0) return false;
        int sel = trecho.indexOf("SELECT");
        int upd = trecho.indexOf("UPDATE");
        // vale o primeiro comando que aparecer depois da chamada
        return (sel < 0 || ins < sel) && (upd < 0 || ins < upd);
    }

    private static List<File> listarJava(File dir) {
        List<File> out = new ArrayList<File>();
        File[] filhos = dir.listFiles();
        if (filhos == null) return out;
        for (File f : filhos) {
            if (f.isDirectory()) out.addAll(listarJava(f));
            else if (f.getName().endsWith(".java")) out.add(f);
        }
        return out;
    }
}

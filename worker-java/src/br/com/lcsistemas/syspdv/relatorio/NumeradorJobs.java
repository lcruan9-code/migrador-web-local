package br.com.lcsistemas.syspdv.relatorio;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Número sequencial de cada execução do worker — o "número da migração" que vai assinado
 * no arquivo entregue.
 *
 * <p><b>Por que existe.</b> O id do job é um UUID: ótimo para URL (imprevisível), péssimo
 * para gente consultar e para cruzar com o portal. A solicitação do portal não conhece o
 * job; o operador baixa o .rar e anexa lá. Com o número gravado DENTRO do .sql entregue,
 * o relatório baixa o anexo da solicitação ({@code /file/migracao/baseMigrada/{id}}), lê o
 * número e sabe qual das várias execuções daquela base foi a que chegou ao cliente
 * (decisão do Ruan, 11/12/2026). O UUID continua sendo a chave interna.
 *
 * <p><b>Onde mora.</b> {@code numero-job.txt}, na raiz do worker, ao lado do
 * {@code entregues.json}: fora de {@code logs-migracoes/} (a retenção limpa) e fora do git
 * (um pull no servidor não pode voltar o contador). Gravação atômica (temp + move): queda
 * de energia no meio não deixa arquivo pela metade.
 *
 * <p><b>Número nunca se repete.</b> Se o arquivo sumir ou corromper, recomeça do maior
 * {@code Numero:} encontrado nos logs + 1. Pular número é aceitável; repetir não, porque
 * duas entregas com a mesma assinatura desfariam a ligação com o portal.
 */
public final class NumeradorJobs {

    private static final Logger LOG = Logger.getLogger(NumeradorJobs.class.getName());
    private static final Pattern RE_NUMERO_LOG = Pattern.compile("(?m)^Numero:\\s+(\\d+)");

    private static final NumeradorJobs PADRAO = new NumeradorJobs(
        new File(System.getProperty("user.dir"), "numero-job.txt"),
        new File(System.getProperty("user.dir"), "logs-migracoes"));

    private final File arquivo;
    private final File pastaLogs;

    NumeradorJobs(File arquivo, File pastaLogs) {
        this.arquivo = arquivo;
        this.pastaLogs = pastaLogs;
    }

    /** Próximo número do worker em produção. */
    public static long proximo() {
        return PADRAO.proximoNumero();
    }

    /**
     * Reserva e devolve o próximo número. Nunca lança: numerar não pode derrubar uma
     * migração. Se nem gravar der, devolve o número mesmo assim (fica só em memória) e avisa.
     */
    synchronized long proximoNumero() {
        long numero = ultimoUsado() + 1;
        try {
            gravar(numero);
        } catch (IOException e) {
            LOG.warning("[Numerador] não consegui gravar " + arquivo + ": " + e.getMessage());
        }
        return numero;
    }

    private long ultimoUsado() {
        if (arquivo.isFile()) {
            try {
                String txt = new String(Files.readAllBytes(arquivo.toPath()), StandardCharsets.UTF_8).trim();
                return Long.parseLong(txt);
            } catch (Exception e) {
                LOG.warning("[Numerador] " + arquivo + " ilegível (" + e.getMessage()
                    + ") — recomeçando do maior número nos logs.");
            }
        }
        return maiorNumeroNosLogs();
    }

    /** Maior "Numero: N" no cabeçalho dos logs; 0 se não houver nenhum. */
    long maiorNumeroNosLogs() {
        long maior = 0;
        File[] logs = pastaLogs.listFiles((d, n) -> n.endsWith(".log"));
        if (logs == null) return 0;
        for (File f : logs) {
            try {
                // O número fica no cabeçalho: os primeiros 2 KB bastam e poupam ler logs grandes.
                byte[] tudo = Files.readAllBytes(f.toPath());
                String cab = new String(tudo, 0, Math.min(tudo.length, 2048), StandardCharsets.UTF_8);
                Matcher m = RE_NUMERO_LOG.matcher(cab);
                if (m.find()) maior = Math.max(maior, Long.parseLong(m.group(1)));
            } catch (Exception ignored) {
                // log ilegível não impede de achar o maior entre os outros
            }
        }
        return maior;
    }

    private void gravar(long numero) throws IOException {
        File pasta = arquivo.getAbsoluteFile().getParentFile();
        if (pasta != null && !pasta.exists()) pasta.mkdirs();
        Path tmp = new File(pasta, arquivo.getName() + ".tmp").toPath();
        Files.write(tmp, Long.toString(numero).getBytes(StandardCharsets.UTF_8));
        try {
            Files.move(tmp, arquivo.toPath(),
                StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicoNaoSuportado) {
            Files.move(tmp, arquivo.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * Linha de assinatura do arquivo entregue. Formato estável e de uma linha só, porque é
     * lida por máquina (Fase 3 do relatório de migrações): não mudar sem mudar o leitor.
     * Começa com {@code --}: é comentário SQL, o import do LC ignora.
     */
    public static String linhaAssinatura(long numero, String jobId, String sistema, String geradoEm) {
        return "-- MIGRADOR-LC job=" + numero
            + " id=" + jobId
            + " sistema=" + (sistema == null || sistema.isEmpty() ? "sistema" : sistema.replaceAll("\\s+", ""))
            + " gerado=" + geradoEm;
    }
}

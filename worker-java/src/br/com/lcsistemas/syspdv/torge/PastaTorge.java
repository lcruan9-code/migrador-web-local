package br.com.lcsistemas.syspdv.torge;

import java.io.File;
import java.util.logging.Logger;

/**
 * O ZIP do TORGE visto como uma origem só.
 *
 * <p>O TORGE é metade sistema online, metade PDV local, e nenhuma das duas metades tem tudo.
 * O que o operador envia é um ZIP com quatro arquivos, cada um trazendo o que o outro não tem:
 *
 * <ul>
 *   <li>{@code TorgeDB.db} — o SQLite do PDV: produto (com NCM, CEST, CSOSN, CFOP) e cliente;</li>
 *   <li>{@code ContasReceber.csv} — os títulos em aberto, que <b>não existem</b> no SQLite;</li>
 *   <li>{@code ListagemProdutos.csv} — o preço de <b>custo</b>, que o SQLite também não tem;</li>
 *   <li>{@code Relatorio_...Fornecedores.pdf} — o cadastro de fornecedor, que no SQLite não
 *       existe nem como tabela vazia.</li>
 * </ul>
 *
 * <p>Quem abre o banco é o caminho normal de SQLite do engine; esta classe cuida dos
 * companheiros, que o descompactador deixa na <b>mesma pasta</b> do {@code .db}. Os arquivos
 * são procurados por <b>conteúdo</b>, não por nome: o relatório do TORGE sai com o nome que o
 * operador deu ao salvar, e mais de uma vez esse nome veio diferente.
 *
 * <p>Arquivo que não vem não é erro: o step correspondente migra zero e diz no log o que
 * faltou. É melhor entregar produto e cliente do que recusar a migração inteira porque o
 * operador esqueceu um relatório.
 */
public final class PastaTorge {

    private static final Logger LOG = Logger.getLogger(PastaTorge.class.getName());

    private final File pasta;
    private final File receber;
    private final File produtos;
    private final File fornecedores;

    private PastaTorge(File pasta, File receber, File produtos, File fornecedores) {
        this.pasta = pasta;
        this.receber = receber;
        this.produtos = produtos;
        this.fornecedores = fornecedores;
    }

    /**
     * Abre a pasta onde o banco foi extraído.
     *
     * @param caminhoBanco o {@code .db} que o descompactador escolheu
     */
    public static PastaTorge abrir(String caminhoBanco) {
        File f = new File(caminhoBanco);
        File dir = f.isDirectory() ? f : f.getParentFile();
        if (dir == null || !dir.isDirectory()) {
            LOG.warning("[PastaTorge] pasta do banco nao encontrada: " + caminhoBanco);
            return new PastaTorge(null, null, null, null);
        }
        File receber = null, produtos = null, fornecedores = null;
        File[] arquivos = dir.listFiles();
        if (arquivos != null) {
            for (File a : arquivos) {
                if (!a.isFile()) continue;
                String nome = a.getName().toLowerCase();
                if (nome.endsWith(".pdf") && fornecedores == null) {
                    fornecedores = a;
                } else if (nome.endsWith(".csv")) {
                    String cabecalho = RelatorioCsv.cabecalho(a);
                    if (cabecalho.contains("CONTAS A RECEBER") && receber == null) {
                        receber = a;
                    } else if (cabecalho.contains("LISTAGEM DE PRODUTOS") && produtos == null) {
                        produtos = a;
                    }
                }
            }
        }
        LOG.info("[PastaTorge] " + dir.getName()
            + " | receber=" + nomeOu(receber)
            + " | produtos=" + nomeOu(produtos)
            + " | fornecedores=" + nomeOu(fornecedores));
        return new PastaTorge(dir, receber, produtos, fornecedores);
    }

    /** O relatório de contas a receber, ou {@code null} quando não veio no ZIP. */
    public File receber() { return receber; }

    /** O relatório de produtos — só o preço de custo interessa. */
    public File produtos() { return produtos; }

    /** O relatório de fornecedores em PDF. */
    public File fornecedores() { return fornecedores; }

    /** A pasta extraída, para o log. */
    public File pasta() { return pasta; }

    private static String nomeOu(File f) {
        return f == null ? "(nao veio)" : f.getName();
    }
}

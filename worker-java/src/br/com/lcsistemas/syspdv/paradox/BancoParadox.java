package br.com.lcsistemas.syspdv.paradox;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Logger;

/**
 * Uma pasta de arquivos {@code .DB} do Paradox vista como um banco.
 *
 * <p>Mesmo desenho do {@code BancoDbf} e do {@code BancoNex}: no Paradox não há servidor nem
 * catálogo — cada tabela é um arquivo solto na pasta do sistema, ao lado do executável. Esta
 * classe é o que faz o resto do worker enxergar aquilo como banco: pede-se a tabela pelo nome
 * e vem a lista de registros já convertidos por {@link TabelaParadox}.
 *
 * <p>O nome é procurado <b>sem diferenciar maiúsculas</b> ({@code TabCli.db}, {@code TABCLI.DB})
 * e a leitura fica em cache, porque a mesma tabela serve a mais de um step — o produto do SIC
 * alimenta produto, categoria e tributação.
 *
 * <p>Tabela que não existe devolve lista vazia, nunca erro: a pasta de um sistema Paradox tem
 * dezenas de tabelas de módulos que o cliente nunca usou.
 */
public final class BancoParadox {

    private static final Logger LOG = Logger.getLogger(BancoParadox.class.getName());

    private final Map<String, File> arquivos = new HashMap<String, File>();
    private final Map<String, List<Map<String, Object>>> cache =
        new HashMap<String, List<Map<String, Object>>>();

    private BancoParadox(File pasta) {
        File[] fs = pasta.listFiles();
        if (fs != null) {
            for (File f : fs) {
                String n = f.getName();
                if (n.toLowerCase().endsWith(".db")) {
                    arquivos.put(n.substring(0, n.length() - 3).toLowerCase(), f);
                }
            }
        }
    }

    /**
     * Abre a pasta do banco.
     *
     * @param caminho a pasta dos {@code .DB} ou qualquer {@code .DB} dentro dela — o worker
     *                entrega o arquivo que escolheu do compactado, e a pasta é o que interessa
     */
    public static BancoParadox abrir(String caminho) {
        File f = new File(caminho);
        File dir = f.isDirectory() ? f : f.getParentFile();
        if (dir == null || !dir.isDirectory()) {
            throw new IllegalArgumentException("Pasta dos .DB nao encontrada: " + caminho);
        }
        BancoParadox banco = new BancoParadox(dir);
        if (banco.arquivos.isEmpty()) {
            // O compactado do cliente costuma trazer um nível a mais (winsic/winsic):
            // procura um só nível abaixo antes de desistir.
            File[] filhos = dir.listFiles();
            if (filhos != null) {
                for (File filho : filhos) {
                    if (!filho.isDirectory()) continue;
                    BancoParadox tentativa = new BancoParadox(filho);
                    if (!tentativa.arquivos.isEmpty()) {
                        LOG.info("[BancoParadox] .DB encontrados em " + filho.getName() + ".");
                        return tentativa;
                    }
                }
            }
            throw new IllegalArgumentException("Nenhum .DB em " + dir.getAbsolutePath());
        }
        return banco;
    }

    /** Os nomes de tabela disponíveis, em minúsculas. */
    public Set<String> tabelas() {
        return new TreeSet<String>(arquivos.keySet());
    }

    /** Se a tabela existe na pasta (mesmo vazia). */
    public boolean tem(String tabela) {
        return arquivos.containsKey(tabela.toLowerCase());
    }

    /**
     * Os registros da tabela.
     *
     * @return lista vazia quando a tabela não existe ou não pôde ser lida — nunca {@code null}
     */
    public List<Map<String, Object>> ler(String tabela) {
        String chave = tabela.toLowerCase();
        List<Map<String, Object>> pronto = cache.get(chave);
        if (pronto != null) return pronto;

        File f = arquivos.get(chave);
        if (f == null) {
            LOG.warning("[BancoParadox] tabela " + tabela + " nao existe na pasta.");
            cache.put(chave, Collections.<Map<String, Object>>emptyList());
            return cache.get(chave);
        }
        List<Map<String, Object>> linhas;
        try {
            linhas = TabelaParadox.ler(f);
        } catch (IOException e) {
            LOG.warning("[BancoParadox] erro lendo " + f.getName() + ": " + e.getMessage());
            linhas = new ArrayList<Map<String, Object>>();
        }
        cache.put(chave, linhas);
        return linhas;
    }

    /** Libera o cache — o cliente do SIC tem 5.649 linhas com 14 MB de observação junto. */
    public void esquecer(String tabela) {
        cache.remove(tabela.toLowerCase());
    }
}

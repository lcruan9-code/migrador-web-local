package br.com.lcsistemas.syspdv.dbf;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.logging.Logger;

/**
 * Uma pasta de arquivos {@code .DBF} vista como um banco.
 *
 * <p>Em FoxPro/dBase cada tabela é um arquivo solto numa pasta — não há servidor, catálogo nem
 * driver. Esta classe é o que faz o resto do worker enxergar aquilo como banco: pede-se a
 * tabela pelo nome e vem a lista de registros, já convertidos por {@link TabelaDbf}. Mesmo
 * desenho do {@code BancoNex}, que resolve o mesmo problema no NexusDB.
 *
 * <p>O nome é procurado <b>sem diferenciar maiúsculas</b> ({@code SACMERC.DBF},
 * {@code sacmerc.dbf}) e a leitura fica em cache: o produto é lido uma vez e serve ao step de
 * produto e ao de categoria.
 *
 * <p>Tabela que não existe ou que veio vazia devolve lista vazia, nunca erro — na pasta do SIAC
 * 103 das 170 tabelas estão sem nenhum registro.
 */
public final class BancoDbf {

    private static final Logger LOG = Logger.getLogger(BancoDbf.class.getName());

    private final Map<String, File> arquivos = new HashMap<String, File>();
    private final Map<String, List<Map<String, Object>>> cache =
        new HashMap<String, List<Map<String, Object>>>();

    private BancoDbf(File pasta) {
        File[] fs = pasta.listFiles();
        if (fs != null) {
            for (File f : fs) {
                String n = f.getName();
                if (n.toLowerCase().endsWith(".dbf")) {
                    arquivos.put(n.substring(0, n.length() - 4).toLowerCase(), f);
                }
            }
        }
    }

    /**
     * Abre a pasta do banco.
     *
     * @param caminho a pasta dos {@code .DBF} ou qualquer {@code .DBF} dentro dela — o worker
     *                entrega o arquivo que extraiu do compactado, e a pasta é o que interessa
     */
    public static BancoDbf abrir(String caminho) {
        File f = new File(caminho);
        File dir = f.isDirectory() ? f : f.getParentFile();
        if (dir == null || !dir.isDirectory()) {
            throw new IllegalArgumentException("Pasta dos .DBF nao encontrada: " + caminho);
        }
        BancoDbf banco = new BancoDbf(dir);
        if (banco.arquivos.isEmpty()) {
            // A pasta do compactado às vezes tem um nível a mais: procura um só nível abaixo.
            File[] filhos = dir.listFiles();
            if (filhos != null) {
                for (File filho : filhos) {
                    if (!filho.isDirectory()) continue;
                    BancoDbf tentativa = new BancoDbf(filho);
                    if (!tentativa.arquivos.isEmpty()) {
                        LOG.info("[BancoDbf] .DBF encontrados em " + filho.getName() + ".");
                        return tentativa;
                    }
                }
            }
            throw new IllegalArgumentException("Nenhum .DBF em " + dir.getAbsolutePath());
        }
        return banco;
    }

    /** Os nomes de tabela disponíveis, em minúsculas. */
    public java.util.Set<String> tabelas() {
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
            LOG.warning("[BancoDbf] tabela " + tabela + " nao existe na pasta.");
            cache.put(chave, Collections.<Map<String, Object>>emptyList());
            return cache.get(chave);
        }
        List<Map<String, Object>> linhas;
        try {
            linhas = TabelaDbf.ler(f);
        } catch (IOException e) {
            LOG.warning("[BancoDbf] erro lendo " + f.getName() + ": " + e.getMessage());
            linhas = new ArrayList<Map<String, Object>>();
        }
        cache.put(chave, linhas);
        return linhas;
    }

    /** Libera o cache — a pasta do SIAC tem tabela de 140 mil linhas. */
    public void esquecer(String tabela) {
        cache.remove(tabela.toLowerCase());
    }
}

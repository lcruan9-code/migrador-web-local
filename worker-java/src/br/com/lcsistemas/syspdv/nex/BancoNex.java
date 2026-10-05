package br.com.lcsistemas.syspdv.nex;

import br.com.lcsistemas.syspdv.nexusdb.TabelaNexus;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * A pasta {@code Dados} do NEX vista como um banco.
 *
 * <p>No NexusDB cada tabela é um arquivo {@code .nx1} solto numa pasta — não há servidor, não há
 * catálogo e não há driver. Esta classe é o que faz o resto do worker enxergar aquilo como um
 * banco: pede-se a tabela pelo nome e vem a lista de registros, já convertidos por
 * {@link TabelaNexus}.
 *
 * <p>O nome do arquivo é procurado <b>sem diferenciar maiúsculas</b> ({@code Produto.nx1},
 * {@code produto.nx1}) e a leitura fica em cache: o produto é lido uma vez e serve ao step de
 * produto, ao de categoria e ao de marca.
 *
 * <p>Tabela que não existe ou que veio vazia devolve lista vazia, nunca erro — no banco de
 * referência, 60 das 112 tabelas estão sem nenhum registro.
 */
public final class BancoNex {

    private static final Logger LOG = Logger.getLogger(BancoNex.class.getName());

    private final File pasta;
    private final Map<String, File> arquivos = new HashMap<String, File>();
    private final Map<String, List<Map<String, Object>>> cache =
        new HashMap<String, List<Map<String, Object>>>();

    private BancoNex(File pasta) {
        this.pasta = pasta;
        File[] fs = pasta.listFiles();
        if (fs != null) {
            for (File f : fs) {
                String n = f.getName();
                if (n.toLowerCase().endsWith(".nx1")) {
                    arquivos.put(n.substring(0, n.length() - 4).toLowerCase(), f);
                }
            }
        }
    }

    /**
     * Abre a pasta do banco.
     *
     * @param caminho a pasta {@code Dados} ou qualquer {@code .nx1} dentro dela — o worker
     *                entrega o arquivo que extraiu do .zip, e a pasta é o que interessa.
     */
    public static BancoNex abrir(String caminho) {
        File f = new File(caminho);
        File dir = f.isDirectory() ? f : f.getParentFile();
        if (dir == null || !dir.isDirectory()) {
            throw new IllegalArgumentException("Pasta do NEX nao encontrada: " + caminho);
        }
        BancoNex b = new BancoNex(dir);
        LOG.info("[BancoNex] " + dir.getPath() + ": " + b.arquivos.size() + " tabela(s) .nx1");
        return b;
    }

    public boolean existe(String tabela) { return arquivos.containsKey(tabela.toLowerCase()); }

    public List<String> tabelas() {
        List<String> out = new ArrayList<String>(arquivos.keySet());
        Collections.sort(out);
        return out;
    }

    /** Os registros da tabela; lista vazia quando o arquivo não existe ou está sem dados. */
    public List<Map<String, Object>> ler(String tabela) {
        String chave = tabela.toLowerCase();
        List<Map<String, Object>> cacheado = cache.get(chave);
        if (cacheado != null) return cacheado;

        File f = arquivos.get(chave);
        if (f == null) {
            LOG.info("[BancoNex] tabela ausente nesta versao do NEX: " + tabela);
            cache.put(chave, Collections.<Map<String, Object>>emptyList());
            return cache.get(chave);
        }
        List<Map<String, Object>> linhas;
        TabelaNexus t = null;
        try {
            t = TabelaNexus.abrir(f.getPath());
            linhas = t == null ? Collections.<Map<String, Object>>emptyList() : t.lerTudo();
        } catch (Exception e) {
            LOG.warning("[BancoNex] lendo " + tabela + ": " + e.getMessage());
            linhas = Collections.emptyList();
        } finally {
            if (t != null) try { t.close(); } catch (Exception ignored) { }
        }
        LOG.info("[BancoNex] " + tabela + ": " + linhas.size() + " registro(s)");
        cache.put(chave, linhas);
        return linhas;
    }

    public File getPasta() { return pasta; }
}

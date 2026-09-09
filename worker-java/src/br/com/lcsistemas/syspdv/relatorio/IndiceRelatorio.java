package br.com.lcsistemas.syspdv.relatorio;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Índice dos relatórios: lê a pasta de logs e mantém em memória um {@link RegistroMigracao}
 * por arquivo.
 *
 * <p><b>Por que cache e não um banco:</b> o histórico já existe como arquivo e é a única fonte de
 * verdade. Um índice gravado em disco ao lado dos logs se desatualizaria toda vez que alguém
 * copiasse, apagasse ou reprocessasse um log — e o relatório passaria a divergir do log que o
 * operador lê na tela. Aqui o cache é derivado: cada arquivo é relido só quando muda
 * ({@code lastModified} + tamanho), então apagar a pasta simplesmente zera o relatório, que é o
 * comportamento esperado.
 *
 * <p>Custo real: a produção tem dezenas de logs de poucos KB. A varredura é um {@code listFiles}
 * e a releitura acontece uma vez por job.
 */
public final class IndiceRelatorio {

    private final File pastaLogs;
    private final Map<String, RegistroMigracao> cache = new ConcurrentHashMap<String, RegistroMigracao>();
    private final Map<String, String> assinatura = new ConcurrentHashMap<String, String>();

    public IndiceRelatorio(File pastaLogs) {
        this.pastaLogs = pastaLogs;
    }

    /** Todas as migrações do histórico, da mais recente para a mais antiga. */
    public List<RegistroMigracao> todos() {
        sincronizar();
        List<RegistroMigracao> out = new ArrayList<RegistroMigracao>(cache.values());
        Collections.sort(out, new Comparator<RegistroMigracao>() {
            @Override public int compare(RegistroMigracao a, RegistroMigracao b) {
                return Long.compare(b.inicioMs(), a.inicioMs());
            }
        });
        return out;
    }

    /** Migrações que passam pelo filtro, já ordenadas. */
    public List<RegistroMigracao> filtrar(FiltroRelatorio f) {
        List<RegistroMigracao> out = new ArrayList<RegistroMigracao>();
        for (RegistroMigracao r : todos()) {
            if (f.aceita(r)) out.add(r);
        }
        return out;
    }

    /** Uma migração pelo job (id completo ou os 8 primeiros caracteres). */
    public RegistroMigracao porJob(String jobId) {
        if (jobId == null || jobId.trim().isEmpty()) return null;
        String alvo = jobId.trim().toLowerCase();
        String curto = alvo.length() > 8 ? alvo.substring(0, 8) : alvo;
        for (RegistroMigracao r : todos()) {
            String id = r.jobId() == null ? "" : r.jobId().toLowerCase();
            if (id.equals(alvo) || id.startsWith(curto)) return r;
        }
        return null;
    }

    /** Sistemas presentes no histórico, para montar o filtro da tela. */
    public List<String> sistemas() {
        Set<String> s = new java.util.TreeSet<String>();
        for (RegistroMigracao r : todos()) if (r.sistema() != null) s.add(r.sistema());
        return new ArrayList<String>(s);
    }

    /** Quantos logs o índice está enxergando (diagnóstico). */
    public int tamanho() { sincronizar(); return cache.size(); }

    // ── sincronização com o disco ────────────────────────────────────────────

    private void sincronizar() {
        File[] fs = pastaLogs != null && pastaLogs.isDirectory()
                  ? pastaLogs.listFiles(new java.io.FilenameFilter() {
                        @Override public boolean accept(File dir, String nome) { return nome.endsWith(".log"); }
                    })
                  : null;
        if (fs == null) { cache.clear(); assinatura.clear(); return; }

        Set<String> vistos = new HashSet<String>();
        for (File f : fs) {
            String nome = f.getName();
            vistos.add(nome);
            String assin = f.lastModified() + ":" + f.length();
            if (assin.equals(assinatura.get(nome)) && cache.containsKey(nome)) continue;   // não mudou
            RegistroMigracao r = RegistroMigracao.deLog(f);
            if (r == null) { cache.remove(nome); assinatura.remove(nome); continue; }      // não é log de job
            cache.put(nome, r);
            assinatura.put(nome, assin);
        }
        // log apagado (limpeza por retenção) sai do relatório também
        for (String nome : new ArrayList<String>(cache.keySet())) {
            if (!vistos.contains(nome)) { cache.remove(nome); assinatura.remove(nome); }
        }
    }
}

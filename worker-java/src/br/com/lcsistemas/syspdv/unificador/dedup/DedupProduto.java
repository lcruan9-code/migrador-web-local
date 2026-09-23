package br.com.lcsistemas.syspdv.unificador.dedup;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Decide o destino de cada produto da filial. É aqui que um erro corrompe dados em
 * silêncio (dois produtos virando um, ou um produto virando dois cadastros), por
 * isso a regra vive em código puro e testável, e não dentro de um SQL.
 *
 * Cascata da spec de 2026-09-03:
 * <ol>
 *   <li><b>código de barras</b> (não vazio) → o produto da matriz com o mesmo
 *       código, desempate por {@code MIN(id)};</li>
 *   <li><b>nome exato</b> — opcional, o operador pode desligar — desempate por
 *       {@code MIN(id)};</li>
 *   <li><b>líder interno da filial</b>: entre os que não casaram, nomes repetidos
 *       elegem um líder ({@code MIN(id)}). Só o líder vira produto novo; os demais
 *       apontam para ele. Sem isso, dois produtos da filial com o mesmo nome viram
 *       dois cadastros ou um sobrescreve o estoque do outro.</li>
 * </ol>
 */
public final class DedupProduto {

    private DedupProduto() {}

    /**
     * @param produtosFilial  catálogo da filial
     * @param produtosMatriz  catálogo da matriz JÁ com o que filiais anteriores
     *                        criaram — é o que faz a segunda loja reaproveitar o
     *                        produto que a primeira cadastrou
     * @param dedupPorNome    liga o nível 2 da cascata
     * @return uma linha por produto da filial, na ordem de id de origem
     */
    public static List<DestinoProduto> resolver(List<LinhaProduto> produtosFilial,
                                                List<LinhaProduto> produtosMatriz,
                                                boolean dedupPorNome) {
        Map<String, Integer> matrizPorBarras = menorIdPorChave(produtosMatriz, true);
        Map<String, Integer> matrizPorNome   = menorIdPorChave(produtosMatriz, false);

        List<LinhaProduto>   semCasamento = new ArrayList<LinhaProduto>();
        List<DestinoProduto> resultado    = new ArrayList<DestinoProduto>();

        for (LinhaProduto p : produtosFilial) {
            Integer alvo = null;
            String  como = null;

            String barras = p.chaveBarras();
            if (!barras.isEmpty()) {
                alvo = matrizPorBarras.get(barras);
                if (alvo != null) como = DestinoProduto.POR_BARRAS;
            }

            if (alvo == null && dedupPorNome) {
                String nome = p.chaveNome();
                if (!nome.isEmpty()) {
                    alvo = matrizPorNome.get(nome);
                    if (alvo != null) como = DestinoProduto.POR_NOME;
                }
            }

            if (alvo != null) resultado.add(new DestinoProduto(p.getId(), alvo, p.getId(), como));
            else              semCasamento.add(p);
        }

        // Nível 3 — líder interno. Roda SEMPRE, mesmo com a dedup por nome
        // desligada: desligar o nível 2 diz "não junte com a matriz por nome", não
        // "duplique o mesmo item dentro da própria filial".
        //
        // A mesma ordem dos níveis 1 e 2 vale aqui: BARRAS primeiro, nome depois.
        // Sem o agrupamento por barras, dois produtos da própria filial com a mesma
        // barra e nomes diferentes entravam como dois cadastros — e a Conferência
        // (com razão) recusava a entrega inteira por "codigo de barras duplicado",
        // sem saída para o operador. Caso real: um arquivo com 7891022242003 em
        // três produtos e 7898604872054 em dois.
        Map<String, Integer> liderPorBarras = new HashMap<String, Integer>();
        Map<String, Integer> liderPorNome   = new HashMap<String, Integer>();
        for (LinhaProduto p : semCasamento) {
            String barras = p.chaveBarras();
            if (!barras.isEmpty()) {
                Integer atual = liderPorBarras.get(barras);
                if (atual == null || p.getId() < atual.intValue()) {
                    liderPorBarras.put(barras, Integer.valueOf(p.getId()));
                }
            }
            String nome = p.chaveNome();
            if (nome.isEmpty()) continue;             // sem nome não há grupo: cada um é o seu líder
            Integer atual = liderPorNome.get(nome);
            if (atual == null || p.getId() < atual.intValue()) {
                liderPorNome.put(nome, Integer.valueOf(p.getId()));
            }
        }

        for (LinhaProduto p : semCasamento) {
            String  barras = p.chaveBarras();
            Integer lider  = barras.isEmpty() ? null : liderPorBarras.get(barras);
            if (lider == null) {
                String nome = p.chaveNome();
                lider = nome.isEmpty() ? null : liderPorNome.get(nome);
            }
            int     idLider = (lider == null) ? p.getId() : lider.intValue();
            resultado.add(new DestinoProduto(p.getId(), null, idLider,
                    idLider == p.getId() ? DestinoProduto.LIDER : DestinoProduto.SEGUIDOR));
        }

        resultado.sort((a, b) -> Integer.compare(a.getIdOrigem(), b.getIdOrigem()));
        return resultado;
    }

    /** Menor id por chave — o desempate por {@code MIN(id)} da spec. */
    private static Map<String, Integer> menorIdPorChave(List<LinhaProduto> linhas, boolean porBarras) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        for (LinhaProduto p : linhas) {
            String chave = porBarras ? p.chaveBarras() : p.chaveNome();
            if (chave.isEmpty()) continue;
            Integer atual = mapa.get(chave);
            if (atual == null || p.getId() < atual.intValue()) {
                mapa.put(chave, Integer.valueOf(p.getId()));
            }
        }
        return mapa;
    }
}

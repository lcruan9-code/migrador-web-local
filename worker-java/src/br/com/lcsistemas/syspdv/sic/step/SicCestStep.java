package br.com.lcsistemas.syspdv.sic.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SIC ({@code TabEst1.CEST}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p><b>A coluna CEST não existe em toda base do SIC.</b> Na base de referência a
 * {@code TabEst1} tem 38 campos e nenhum deles é CEST — o esquema muda com a versão do
 * sistema instalada no cliente, como já acontecia no JC Sistemas. Como o leitor devolve a
 * linha como mapa, a coluna ausente simplesmente não vem e este step insere zero, sem
 * precisar conferir esquema.
 */
public class SicCestStep extends SicCadastroStep {

    /** CESTs que o LC já traz na instalação. */
    private static final int CEST_FIXOS = 1;

    @Override public String getNome() { return "CestStep"; }

    @Override String tabelaDestino() { return "cest"; }
    @Override int registrosFixos()   { return CEST_FIXOS; }
    @Override String chaveMapa()     { return SicUtil.MAPA_CEST; }
    @Override String colunas()       { return "cest, ncm, descricao"; }
    @Override String valores()       { return "?, ?, ''"; }

    @Override
    Map<String, Object[]> coletar(MigracaoContext ctx) {
        Map<String, Object[]> itens = new LinkedHashMap<String, Object[]>();
        for (Map<String, Object> r : produtos(ctx)) {
            String cest = SicUtil.normCest(SicUtil.txt(r, "CEST"));
            if (cest.isEmpty() || itens.containsKey(cest)) continue;
            itens.put(cest, new Object[]{ cest, SicUtil.normNcm(SicUtil.txt(r, "CodIPI")) });
        }
        return itens;
    }
}

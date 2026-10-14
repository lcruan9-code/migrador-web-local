package br.com.lcsistemas.syspdv.siac.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SIAC ({@code SACMERC.CEST}) &rarr; {@code lc_sistemas.cest}.
 *
 * <p>Mesma ideia do NCM: o código fica no produto, e a {@code SACCEST} da pasta é a tabela
 * oficial (1.260 linhas) de onde sai só a descrição.
 *
 * <p>A tabela {@code cest} do LC não tem coluna {@code ativo} — tem {@code ncm}, que recebe o
 * NCM do produto onde o CEST apareceu.
 */
public class SiacCestStep extends SiacCadastroStep {

    /** CEST que o LC já traz na instalação. */
    private static final int CEST_FIXOS = 1;

    @Override public String getNome() { return "CestStep"; }

    @Override String tabelaDestino() { return "cest"; }
    @Override int registrosFixos()   { return CEST_FIXOS; }
    @Override String chaveMapa()     { return SiacUtil.MAPA_CEST; }
    @Override String colunas()       { return "cest, ncm, descricao"; }
    @Override String valores()       { return "?, ?, ?"; }

    @Override
    Map<String, Object[]> coletar(MigracaoContext ctx) {
        Map<String, String> descricoes = new LinkedHashMap<String, String>();
        if (SiacUtil.banco(ctx).tem("SACCEST")) {
            for (Map<String, Object> r : SiacUtil.banco(ctx).ler("SACCEST")) {
                String c = SiacUtil.normCest(SiacUtil.txt(r, "CEST"));
                String d = SiacUtil.txt(r, "DESCRICAO");
                if (!c.isEmpty() && !descricoes.containsKey(c)) descricoes.put(c, d);
            }
            SiacUtil.banco(ctx).esquecer("SACCEST");
        }

        Map<String, Object[]> itens = new LinkedHashMap<String, Object[]>();
        for (Map<String, Object> r : produtos(ctx)) {
            String cest = SiacUtil.normCest(SiacUtil.txt(r, "CEST"));
            if (cest.isEmpty() || itens.containsKey(cest)) continue;
            String desc = descricoes.get(cest);
            itens.put(cest, new Object[]{ fit(cest, 9),
                                          fit(SiacUtil.normNcm(SiacUtil.txt(r, "NBM")), 10),
                                          desc == null ? "" : desc });
        }
        return itens;
    }
}

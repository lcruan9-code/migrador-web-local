package br.com.lcsistemas.syspdv.sic.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SIC ({@code TabEst1.Fabricante}) &rarr; {@code lc_sistemas.fabricante}.
 *
 * <p>Não há cadastro de fabricante no SIC: o nome é texto digitado dentro do produto, e por
 * isso vem sujo de marcação do operador ({@code ::}, {@code *}, parênteses vazios) — ver
 * {@link SicUtil#limparFabricante}, que limpa o lixo <b>sem</b> apagar o espaço entre
 * palavras, como o script manual fazia.
 */
public class SicFabricanteStep extends SicCadastroStep {

    /** Fabricantes que o LC já traz na instalação. */
    private static final int FABRICANTE_FIXOS = 1;

    @Override public String getNome() { return "FabricanteStep"; }

    @Override String tabelaDestino() { return "fabricante"; }
    @Override int registrosFixos()   { return FABRICANTE_FIXOS; }
    @Override String chaveMapa()     { return SicUtil.MAPA_FABRICANTE; }
    @Override String colunas()       { return "nome, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, NOW(), 1"; }

    @Override
    Map<String, Object[]> coletar(MigracaoContext ctx) {
        Map<String, Object[]> itens = new LinkedHashMap<String, Object[]>();
        for (Map<String, Object> r : produtos(ctx)) {
            String nome = SicUtil.limparFabricante(SicUtil.txt(r, "Fabricante"));
            if (nome.isEmpty() || itens.containsKey(nome)) continue;
            itens.put(nome, new Object[]{ fit(nome, 45) });
        }
        return itens;
    }
}

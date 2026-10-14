package br.com.lcsistemas.syspdv.siac.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SIAC ({@code SACGRUPO}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>No banco de referência são 38 grupos, e eles é que agrupam de verdade (CALCAS FEMININAS,
 * VESTIDOS, BERMUDAS MASCULINA...). O produto aponta pelo {@code GRU_SUB}, que junta grupo e
 * subgrupo — ver {@link SiacUtil#grupoDe}.
 */
public class SiacCategoriaStep extends SiacCadastroStep {

    /** Categorias que o LC já traz na instalação. */
    private static final int CATEGORIA_FIXAS = 1;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override String tabelaDestino() { return "categoria"; }
    @Override int registrosFixos()   { return CATEGORIA_FIXAS; }
    @Override String chaveMapa()     { return SiacUtil.MAPA_CATEGORIA; }
    @Override String colunas()       { return "nome, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, NOW(), 1"; }

    @Override
    Map<String, Object[]> coletar(MigracaoContext ctx) {
        Map<String, Object[]> itens = new LinkedHashMap<String, Object[]>();
        for (Map<String, Object> r : SiacUtil.banco(ctx).ler("SACGRUPO")) {
            String cod = SiacUtil.txt(r, "GRU_SUB");
            String nome = SiacUtil.upper(r, "MERC");
            if (cod.isEmpty() || nome.isEmpty() || itens.containsKey(cod)) continue;
            itens.put(cod, new Object[]{ fit(nome, 45) });
        }
        return itens;
    }
}

package br.com.lcsistemas.syspdv.sic.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SIC ({@code TabEst8}) &rarr; {@code lc_sistemas.categoria}.
 *
 * <p>É o único cadastro auxiliar do SIC que tem tabela própria. Na base de referência são 16
 * setores (1ª LINHA, ACESSÓRIO PARA RELÓGIO, JÓIAS, ÓCULOS COM GRAU...).
 *
 * <p><b>A chave do mapa é o NOME, não o {@code Controle}.</b> Dois setores com o mesmo texto
 * viram uma categoria só no LC; quem faz a ponte de volta para o {@code LkSetor} do produto é
 * o {@link SicUtil#setoresPorControle}.
 */
public class SicCategoriaStep extends SicCadastroStep {

    /** Categorias que o LC já traz na instalação. */
    private static final int CATEGORIA_FIXAS = 1;

    @Override public String getNome() { return "CategoriaStep"; }

    @Override String tabelaDestino() { return "categoria"; }
    @Override int registrosFixos()   { return CATEGORIA_FIXAS; }
    @Override String chaveMapa()     { return SicUtil.MAPA_CATEGORIA; }
    @Override String colunas()       { return "nome, comissao, pode_gourmet, datahora_alteracao, ativo"; }
    @Override String valores()       { return "?, 0, 'SIM', NOW(), 1"; }

    @Override
    Map<String, Object[]> coletar(MigracaoContext ctx) {
        Map<String, Object[]> itens = new LinkedHashMap<String, Object[]>();
        for (Map<String, Object> r : SicUtil.banco(ctx).ler(SicUtil.T_CATEGORIA)) {
            String nome = SicUtil.upper(r, "Setor");
            if (nome.isEmpty() || itens.containsKey(nome)) continue;
            itens.put(nome, new Object[]{ fit(nome, 45) });
        }
        return itens;
    }
}

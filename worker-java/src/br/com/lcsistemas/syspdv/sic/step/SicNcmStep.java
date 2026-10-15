package br.com.lcsistemas.syspdv.sic.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SIC ({@code TabEst1.CodIPI}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>O SIC não tem cadastro de NCM: o código mora no produto, no campo {@code CodIPI}, às
 * vezes com ponto ({@code 7113.19.00}) — por isso {@link SicUtil#normNcm} tira tudo que não é
 * dígito e só aceita 8 posições.
 *
 * <p><b>Na base de referência os 602 produtos vêm com o campo vazio</b> e este step insere
 * zero linhas. Não é falha: é loja que nunca preencheu NCM. O step existe porque o campo é
 * povoado em outras das 30 migrações do SIC.
 */
public class SicNcmStep extends SicCadastroStep {

    /** NCMs que o LC já traz na instalação. */
    private static final int NCM_FIXOS = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override String tabelaDestino() { return "ncm"; }
    @Override int registrosFixos()   { return NCM_FIXOS; }
    @Override String chaveMapa()     { return SicUtil.MAPA_NCM; }
    @Override String colunas() {
        return "codigo, ex, descricao, aliquota_nacional, aliquota_internacional, "
             + "aliquota_municipal, aliquota_estadual, vigenciainicio, vigenciafim, "
             + "chave, versao, ativo";
    }
    @Override String valores() {
        return "?, '', '', 0.000, 0.000, 0.000, 0.000, NULL, NULL, '', '', 1";
    }

    @Override
    Map<String, Object[]> coletar(MigracaoContext ctx) {
        Map<String, Object[]> itens = new LinkedHashMap<String, Object[]>();
        for (Map<String, Object> r : produtos(ctx)) {
            String ncm = SicUtil.normNcm(SicUtil.txt(r, "CodIPI"));
            if (ncm.isEmpty() || itens.containsKey(ncm)) continue;
            itens.put(ncm, new Object[]{ ncm });
        }
        return itens;
    }
}

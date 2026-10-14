package br.com.lcsistemas.syspdv.siac.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SIAC ({@code SACMERC.NBM}) &rarr; {@code lc_sistemas.ncm}.
 *
 * <p>O NCM fica no produto, na coluna {@code NBM}; a {@code NCMNOVO} da pasta é a tabela
 * oficial da Receita que o SIAC distribui (10.949 linhas) e não é o que o cliente usa. Entram
 * só os que os produtos apontam, e a descrição é buscada na tabela oficial quando o código
 * está lá.
 */
public class SiacNcmStep extends SiacCadastroStep {

    /** NCM que o LC já traz na instalação. */
    private static final int NCM_FIXOS = 1;

    @Override public String getNome() { return "NcmStep"; }

    @Override String tabelaDestino() { return "ncm"; }
    @Override int registrosFixos()   { return NCM_FIXOS; }
    @Override String chaveMapa()     { return SiacUtil.MAPA_NCM; }
    @Override String colunas() {
        return "codigo, ex, descricao, aliquota_nacional, aliquota_internacional, "
             + "aliquota_estadual, aliquota_municipal, vigenciainicio, vigenciafim, "
             + "chave, versao, ativo";
    }
    @Override String valores() {
        return "?, '', ?, 0.000, 0.000, 0.000, 0.000, NULL, NULL, '', '', 1";
    }

    @Override
    Map<String, Object[]> coletar(MigracaoContext ctx) {
        Map<String, String> descricoes = descricoesOficiais(ctx);
        Map<String, Object[]> itens = new LinkedHashMap<String, Object[]>();
        for (Map<String, Object> r : produtos(ctx)) {
            String ncm = SiacUtil.normNcm(SiacUtil.txt(r, "NBM"));
            if (ncm.isEmpty() || itens.containsKey(ncm)) continue;
            String desc = descricoes.get(ncm);
            itens.put(ncm, new Object[]{ fit(ncm, 10), desc == null ? "" : desc });
        }
        return itens;
    }

    /** A descrição vem da tabela oficial que o SIAC distribui, quando o código está lá. */
    private Map<String, String> descricoesOficiais(MigracaoContext ctx) {
        Map<String, String> m = new LinkedHashMap<String, String>();
        for (String tabela : new String[]{ "NCMNOVO", "rt_ncm" }) {
            if (!SiacUtil.banco(ctx).tem(tabela)) continue;
            for (Map<String, Object> r : SiacUtil.banco(ctx).ler(tabela)) {
                String codigo = SiacUtil.normNcm(primeiro(r, "CODIGO", "NCM", "COD_NCM"));
                String desc = primeiro(r, "DESCRICAO", "DESCR", "TEXTO");
                if (!codigo.isEmpty() && !desc.isEmpty() && !m.containsKey(codigo)) {
                    m.put(codigo, desc);
                }
            }
            // A tabela oficial tem dezenas de milhares de linhas e só serve aqui.
            SiacUtil.banco(ctx).esquecer(tabela);
        }
        return m;
    }

    private static String primeiro(Map<String, Object> r, String... campos) {
        for (String c : campos) {
            Object v = r.get(c);
            if (v != null && !String.valueOf(v).trim().isEmpty()) return String.valueOf(v).trim();
        }
        return "";
    }
}

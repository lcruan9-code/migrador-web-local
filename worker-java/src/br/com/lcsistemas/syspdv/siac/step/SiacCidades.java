package br.com.lcsistemas.syspdv.siac.step;

import br.com.lcsistemas.syspdv.dbf.BancoDbf;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Endereço do SIAC &rarr; cidade e estado do LC.
 *
 * <p>Dois caminhos, porque as duas tabelas de cadastro guardam coisas diferentes:
 * <ul>
 *   <li>o <b>cliente</b> tem {@code COD_MUN}, que é o código IBGE — casa direto com o
 *       {@code codigocidade} do LC;</li>
 *   <li>o <b>fornecedor</b> não tem: só {@code CIDADE} e {@code UF} em texto. Para ele o
 *       caminho é a {@code SACCID} da pasta (5.568 municípios), que liga nome+UF ao IBGE.</li>
 * </ul>
 *
 * <p>Quem não casa por nenhum dos dois fica com a cidade/estado padrão escolhido na tela do
 * portal.
 */
final class SiacCidades {

    private final Map<Integer, int[]> ibgeParaCidade;
    /** {@code NOME|UF} &rarr; IBGE, montado da SACCID. */
    private final Map<String, Integer> nomeParaIbge;
    private final int cidadeDefault;
    private final int estadoDefault;

    private SiacCidades(Map<Integer, int[]> ibgeParaCidade, Map<String, Integer> nomeParaIbge,
                        int cidadeDefault, int estadoDefault) {
        this.ibgeParaCidade = ibgeParaCidade;
        this.nomeParaIbge = nomeParaIbge;
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    /**
     * @param ibgeParaCidade o mapa do LC (IBGE &rarr; cidade/estado), que o step carrega com o
     *                       {@code carregarMapaCidade} do StepBase
     */
    static SiacCidades carregar(BancoDbf banco, Map<Integer, int[]> ibgeParaCidade,
                                int cidadeDefault, int estadoDefault) {
        Map<String, Integer> porNome = new HashMap<String, Integer>();
        List<Map<String, Object>> cidades = banco.ler("SACCID");
        for (Map<String, Object> r : cidades) {
            Integer ibge = ibge(SiacUtil.txt(r, "COD_MUN"));
            String nome = SiacUtil.upper(r, "CIDADE");
            String uf = SiacUtil.upper(r, "UF");
            if (ibge == null || nome.isEmpty()) continue;
            porNome.put(chave(nome, uf), ibge);
        }
        banco.esquecer("SACCID");
        return new SiacCidades(ibgeParaCidade, porNome, cidadeDefault, estadoDefault);
    }

    /** @return {@code {id_cidade, id_estado}} — o do cadastro, ou o padrão da tela */
    int[] resolve(String codMunicipio, String cidade, String uf) {
        Integer ibge = ibge(codMunicipio);
        if (ibge == null) ibge = nomeParaIbge.get(chave(
            cidade == null ? "" : cidade.trim().toUpperCase(),
            uf == null ? "" : uf.trim().toUpperCase()));
        if (ibge != null) {
            int[] ce = ibgeParaCidade.get(ibge);
            if (ce != null && ce.length == 2 && ce[0] > 0) return new int[]{ ce[0], ce[1] };
        }
        return new int[]{ cidadeDefault, estadoDefault };
    }

    private static String chave(String nome, String uf) {
        return nome + "|" + uf;
    }

    /** O IBGE do SIAC vem como texto e às vezes com o dígito verificador junto. */
    static Integer ibge(String bruto) {
        String s = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (s.length() < 7) return null;
        try {
            int v = Integer.parseInt(s.substring(0, 7));
            return v > 0 ? Integer.valueOf(v) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

package br.com.lcsistemas.syspdv.lestore.step;

import java.util.Map;
import java.util.Set;

/**
 * O de-para fiscal do LE STORE, separado para poder ser testado sem banco.
 *
 * <p><b>A origem guarda os dois lados no mesmo produto</b>: {@code materiais.cst_consumidor} é o
 * CST do Regime Normal e {@code materiais.cso_codigo} é o CSOSN do Simples. Quem escolhe é o
 * regime marcado no portal, nunca o dado (contrato §5).
 *
 * <p><b>A regra NÃO é um switch fechado.</b> O script do setor pergunta primeiro
 * {@code if(trim(x) not in (select codigotributario from lc_sistemas.cst), <padrão>, <cadeia>)}:
 * o código que já existe no LC <b>passa direto</b>, e a cadeia de troca só atende os poucos que o
 * LC numera de outro jeito. Copiar o switch fechado de outro sistema (onde o {@code default}
 * devolve null) apagaria a tributação de quase tudo — na base de referência os <b>168</b>
 * produtos têm {@code cst_consumidor = 40} e {@code cso_codigo = 400}, e os dois existem no LC
 * ({@code 40} = id 5 na tabela 'A', {@code 400} = id 21 na 'B'). Com o switch fechado, os 168
 * sairiam sem CST.
 *
 * <p><b>E a pergunta é contra a tabela INTEIRA, não contra a do regime.</b> Parece detalhe, mas é
 * o motivo de a cadeia existir: o LE STORE grava CSOSN na coluna de CST e vice-versa. É por isso
 * que no Regime Normal um {@code 400} (que só existe como CSOSN) vira CST {@code 41}, e no
 * Simples um {@code 40} (que só existe como CST) vira CSOSN {@code 300}. Se a existência fosse
 * conferida só na tabela do regime, esses dois cairiam no padrão e a troca nunca aconteceria.
 *
 * <p><b>CFOP acompanha o CST</b> (contrato §5): 355 quando há substituição tributária — CST 60
 * (id 9) ou CSOSN 500 (id 22) —, 289 no resto.
 */
final class LestoreTributacao {

    /** Venda dentro do estado, sem ST. */
    static final int CFOP_VENDA = 289;
    /** Venda de mercadoria com ICMS já retido por substituição. */
    static final int CFOP_ST = 355;

    /** id de {@code lc_sistemas.cst} do CST 60 (tabela 'A'). */
    private static final int ID_CST_60 = 9;
    /** id de {@code lc_sistemas.cst} do CSOSN 500 (tabela 'B'). */
    private static final int ID_CSOSN_500 = 22;

    private LestoreTributacao() { }

    /**
     * Resolve o {@code id_cst} do destino.
     *
     * @param cstConsumidor {@code materiais.cst_consumidor} (usado no Regime Normal)
     * @param csoCodigo     {@code materiais.cso_codigo} (usado no Simples)
     * @param simples       regime marcado no portal
     * @param mapaCstA      codigotributario &rarr; id, tabela 'A' (CST / Normal)
     * @param mapaCstB      codigotributario &rarr; id, tabela 'B' (CSOSN / Simples)
     * @param todosCodigos  todo codigotributario de {@code lc_sistemas.cst}, das duas tabelas
     * @return o id do destino, ou {@code null} quando nem a cadeia resolve
     */
    static Integer resolverCst(String cstConsumidor, String csoCodigo, boolean simples,
                               Map<String, Integer> mapaCstA, Map<String, Integer> mapaCstB,
                               Set<String> todosCodigos) {
        return simples
            ? mapaCstB.get(codigoSimples(LeUtil.digitos(csoCodigo), todosCodigos))
            : mapaCstA.get(codigoNormal(LeUtil.digitos(cstConsumidor), todosCodigos));
    }

    /** CSOSN do Simples — tabela 'B'. Padrão quando o código não existe no LC: 102. */
    static String codigoSimples(String cod, Set<String> todosCodigos) {
        if (cod.isEmpty() || !todosCodigos.contains(cod)) return "102";
        if (cod.equals("0") || cod.equals("10") || cod.equals("20")) return "102";
        if (cod.equals("40") || cod.equals("50") || cod.equals("51")) return "300";
        if (cod.equals("60")) return "500";
        if (cod.equals("90")) return "900";
        return cod;
    }

    /** CST do Regime Normal — tabela 'A'. Padrão quando o código não existe no LC: 00. */
    static String codigoNormal(String cod, Set<String> todosCodigos) {
        if (cod.isEmpty() || !todosCodigos.contains(cod)) return "00";
        if (cod.equals("400")) return "41";
        if (cod.equals("500")) return "60";
        if (cod.equals("102")) return "00";
        return cod;
    }

    /** CFOP a partir do id_cst JÁ resolvido no destino. */
    static Integer cfopDoCst(Integer idCst) {
        if (idCst == null) return null;
        int id = idCst.intValue();
        return (id == ID_CST_60 || id == ID_CSOSN_500) ? CFOP_ST : CFOP_VENDA;
    }
}

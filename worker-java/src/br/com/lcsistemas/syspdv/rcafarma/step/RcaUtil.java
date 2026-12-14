package br.com.lcsistemas.syspdv.rcafarma.step;

import java.util.HashSet;
import java.util.Set;

/**
 * Regras do RCA FARMA que mais de um step precisa, e as medições que as justificam.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.rcafarma} (CONTRATO §6). Nada aqui é
 * reaproveitado de outro sistema nem deve ser reaproveitado por outro.
 */
final class RcaUtil {

    private RcaUtil() { }

    /** Schema do SQL Server restaurado a partir do .BAK. */
    static final String SCHEMA = "dbo";

    /** CFOP de saída com ST e sem ST (CONTRATO §5). */
    static final int CFOP_ST     = 355;
    static final int CFOP_PADRAO = 289;

    /**
     * Teto do estoque que o operador aceitou migrar (decisão de 14/12/2026).
     *
     * <h3>MEDIDO na base real — por que existe um teto</h3>
     * O estoque do RCA é o razão {@code ProdutoQtd} (1.216.160 lançamentos). Somado por
     * produto, nos 8.347 produtos dá: <b>4.778 negativos</b>, 1.841 zerados e 1.728
     * positivos. Dos positivos, cerca de <b>1.716 são valor-sentinela</b> — 82 produtos
     * com exatamente {@code 999.999.999} e 1.634 na faixa 100.000..999.999.999, quase
     * todos em 999.999.9xx. A soma positiva total dá 1,6 <i>trilhão</i> de unidades.
     *
     * <p>Sobram <b>12 produtos</b> com saldo plausível (7 até mil, 5 entre mil e cem mil).
     * São esses que o operador mandou migrar; o resto vai a zero.
     *
     * <p><b>Isto NÃO é o corte do script do setor.</b> Ele fazia
     * {@code update produtoqtd set qtd = 0 where qtd > 1000}, que joga fora saldo bom de
     * qualquer produto que passe de mil unidades. Aqui o teto é de cem mil e existe só
     * para separar o valor-sentinela do saldo real — e está registrado por isso.
     */
    static final double ESTOQUE_MAX_PLAUSIVEL = 100000d;

    static String txt(String v) { return v == null ? "" : v.trim(); }

    /**
     * Código tributário cru vindo da origem.
     *
     * <p>O RCA grava o CST e o CSOSN com o nome do campo grudado no número:
     * {@code 'Cst40'}, {@code 'Csosn102'}, {@code 'pis06'}. Aqui fica só o número, que é
     * o que casa com {@code lc_sistemas.cst.codigotributario}.
     */
    static String soDigitos(String v) {
        String s = txt(v);
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
        }
        return sb.toString();
    }

    /**
     * O produto tem substituição tributária?
     *
     * <p>MEDIDO: a origem tem 3 impostos no catálogo e só 2 em uso — {@code Cst40/Csosn102}
     * "ISENTO - PADRÃO" em 8.325 produtos e {@code Cst60/Csosn500} "SUBSTITUIÇÃO
     * TRIBUTÁRIA - PADRÃO" em 22. O terceiro ({@code Cst00/Csosn102}) não está ligado a
     * nenhum produto, mas é tratado aqui porque pode aparecer noutro cliente do RCA.
     *
     * <p>Olha os dois campos porque qualquer um basta: 60 na tabela A e 500 na B são o
     * mesmo fato fiscal (ICMS já retido antes).
     */
    static boolean temSt(String cstCru, String csosnCru) {
        return "60".equals(soDigitos(cstCru)) || "500".equals(soDigitos(csosnCru));
    }

    static int cfop(boolean st) { return st ? CFOP_ST : CFOP_PADRAO; }

    /**
     * Qual código tributário procurar em {@code lc_sistemas.cst}, pelo REGIME do portal.
     *
     * <p>CONTRATO §5: ramifica pelo regime, nunca por heurística. SIMPLES lê a tabela B
     * (CSOSN), NORMAL lê a tabela A (CST) — e o valor é o <b>da própria origem</b>, não um
     * padrão inventado. É por isso que o produto isento do RCA vai como <b>40</b> no regime
     * normal, e não como 00: a origem diz isento, e forçar 00 faria a loja cobrar ICMS de
     * mercadoria isenta.
     *
     * <p>Se a origem vier vazia (não acontece nesta base: os 8.347 têm imposto), cai no
     * padrão tributado do regime, que é o que o resto do projeto usa.
     */
    static String codigoTributario(boolean simples, String cstCru, String csosnCru) {
        String cru = simples ? soDigitos(csosnCru) : soDigitos(cstCru);
        if (!cru.isEmpty()) return cru;
        return simples ? "102" : "00";
    }

    /**
     * Distribuidor do {@code produto.codigo} do LC.
     *
     * <h3>Por que isto é uma classe e não uma linha</h3>
     * A tabela {@code Produto} do RCA <b>não tem coluna de código</b> — o script do setor
     * supõe uma ({@code if(codigobalanca>0, codigobalanca, codigo)}) que não existe aqui.
     * O operador decidiu em 14/12/2026: <b>código de balança quando houver, sequencial no
     * resto</b>, porque a balança da loja está programada com esse número e perdê-lo faria
     * as etiquetas já impressas pararem de casar.
     *
     * <p>MEDIDO: 272 produtos têm {@code CodigoBalanca > 0} (de 1 a 486.271) e 214 são de
     * pesagem. <b>22 valores se repetem em 73 produtos</b> — por isso existe o conjunto de
     * usados: o primeiro produto (na ordem de {@code idProduto}) fica com o código e os
     * demais caem no sequencial, senão dois produtos sairiam com o mesmo código no LC.
     *
     * <p>O sequencial começa em 1 e <b>pula</b> qualquer número já tomado por uma balança,
     * para o código continuar curto o bastante para alguém digitar no caixa.
     *
     * <h3>Por que existe {@link #reservar(long)} — não tire</h3>
     * O menor {@code CodigoBalanca} desta base é <b>1</b>, e o sequencial também começa em 1.
     * Sem reservar os códigos de balança ANTES de distribuir qualquer sequencial, um produto
     * sem balança (que vem antes na ordem de {@code idProduto}) toma o número e o dono
     * legítimo perde o dele. MEDIDO na prova real de 14/12/2026 sem a reserva: só 113 dos 272
     * ficaram com o código e <b>159 perderam</b>; com a reserva, perdem apenas os 51 que são
     * de fato repetidos na origem. Perder código de balança quebra a etiqueta já impressa.
     */
    static final class DistribuidorCodigo {
        private final Set<Long> usados     = new HashSet<Long>();
        private final Set<Long> reservados = new HashSet<Long>();
        private long proximo = 1;
        private int reaproveitados = 0;
        private int duplicados = 0;

        /**
         * Marca um código de balança como intocável para o sequencial.
         * Chame para TODOS os códigos antes de distribuir o primeiro produto.
         */
        void reservar(long codigoBalanca) {
            if (codigoBalanca > 0) reservados.add(Long.valueOf(codigoBalanca));
        }

        /** Reserva o código de balança, se ele for válido e ainda estiver livre. */
        String paraBalanca(long codigoBalanca) {
            if (codigoBalanca <= 0) return null;
            Long k = Long.valueOf(codigoBalanca);
            if (usados.contains(k)) { duplicados++; return null; }
            usados.add(k);
            reaproveitados++;
            return Long.toString(codigoBalanca);
        }

        /** Próximo sequencial livre — pula o que ja' saiu E o que esta' reservado p/ balanca. */
        String sequencial() {
            while (usados.contains(Long.valueOf(proximo))
                || reservados.contains(Long.valueOf(proximo))) proximo++;
            usados.add(Long.valueOf(proximo));
            return Long.toString(proximo++);
        }

        /** Código final: balança quando dá, sequencial quando não dá. */
        String para(long codigoBalanca) {
            String s = paraBalanca(codigoBalanca);
            return s != null ? s : sequencial();
        }

        int getReaproveitados() { return reaproveitados; }
        /** Quantos produtos perderam o código de balança por ele já estar tomado. */
        int getDuplicados()     { return duplicados; }
    }
}

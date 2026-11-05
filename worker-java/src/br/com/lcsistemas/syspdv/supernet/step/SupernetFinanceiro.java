package br.com.lcsistemas.syspdv.supernet.step;

/**
 * A consulta do contas a receber do SUPERNET, e o porquê dela.
 *
 * <h3>O que é "em aberto" nesta origem</h3>
 *
 * <p>{@code supernet_faturas} guarda <b>todo</b> o histórico do fiado: 28.605 títulos, a maioria
 * já paga. O saldo não está em uma coluna — ele é o valor menos <b>quatro</b> deduções:
 * {@code vlpago} (baixa total), {@code parcial} (baixa parcial), {@code devoluc} (devolução de
 * mercadoria) e {@code desconto}. É a fórmula do script do setor, e ela importa: filtrar só por
 * {@code vlpago &lt; valor} traz 4.257 títulos em vez de 533, porque ignora as outras três.
 *
 * <p><b>{@code dtpago IS NULL} sozinho também não serve</b> como teste de "aberto" — aqui dá o
 * mesmo resultado por coincidência da base (os 535 com saldo têm todos {@code dtpago} nulo), mas
 * é a data de baixa, não o saldo. Quem manda é a fórmula.
 *
 * <h3>O centavo</h3>
 *
 * <p>O relatório que o operador tirou do sistema antigo no mesmo dia do backup
 * ({@code RelFatAb-20261105_103726.xlsx}) fecha em <b>533 títulos e R$ 36.463,88</b>. A fórmula
 * com {@code saldo &gt; 0} dá <b>535 e R$ 36.463,90</b>. A diferença são exatamente dois títulos
 * de <b>R$ 0,01</b>, e eles vêm de causas diferentes:
 * <ul>
 *   <li>{@code sr_recno=11338}, cliente 000046: o título <b>inteiro</b> vale 0,01, nada pago;</li>
 *   <li>{@code sr_recno=11728}, cliente 000094: valor 36,50 com 36,49 de baixa parcial — resíduo
 *       de arredondamento da baixa.</li>
 * </ul>
 *
 * <p>Por isso o corte é <b>maior que um centavo</b> e não "maior que zero": é o que o sistema
 * antigo mostra ao lojista, e uma cobrança de R$ 0,01 nascendo no LC no primeiro dia é ruído que
 * o cliente vai abrir chamado para entender. Com esse corte, origem e destino fecham nos dois
 * números do relatório.
 */
final class SupernetFinanceiro {

    private SupernetFinanceiro() { }

    /**
     * Saldo em aberto. As quatro deduções com {@code COALESCE} por garantia — medido, nenhuma
     * está nula nesta base, mas uma nula envenenaria a subtração inteira e o título sumiria.
     */
    private static final String SALDO =
        "(COALESCE(valor, 0) - (COALESCE(vlpago, 0) + COALESCE(parcial, 0) "
        + "+ COALESCE(devoluc, 0) + COALESCE(desconto, 0)))";

    /** Abaixo disto é resíduo de centavo, não dívida — ver o javadoc da classe. */
    static final String MINIMO = "0.01";

    /** Títulos a receber em aberto, com o código do cliente do título. */
    static String receber() {
        return "SELECT cliente, notas, nfiscal, documento, data, venc, dtparc, nome, "
            + "numparc, totparc, observacao, " + SALDO + " AS saldo "
            + "FROM supernet_faturas "
            + "WHERE " + SnUtil.VIVO + " AND " + SALDO + " > " + MINIMO + " "
            + "ORDER BY venc, cliente";
    }

    /** A mesma conta, para conferência: quantos e quanto. */
    static String totais() {
        return "SELECT COUNT(*) AS titulos, SUM(" + SALDO + ") AS total "
            + "FROM supernet_faturas "
            + "WHERE " + SnUtil.VIVO + " AND " + SALDO + " > " + MINIMO;
    }
}

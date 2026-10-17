package br.com.lcsistemas.syspdv.solucaomendes.step;

import java.sql.ResultSet;

/**
 * O que o contas a receber e o contas a pagar do SOLUÇÃO MENDES têm em comum: os dois saem da
 * mesma tabela {@code CONTAS}, e só o tipo do dono os separa.
 *
 * <p>A consulta já traz o cadastro junto ({@code CLIENTES.CLI_TIPO}) porque é ele que decide o
 * lado — ver {@link SmReceberStep}.
 */
final class SmContas {

    private SmContas() { }

    /**
     * Os títulos EM ABERTO, com o tipo do dono para o step filtrar.
     *
     * <p>Em aberto é o que não tem baixa ({@code CON_BAIXA}) e não está marcado como previsão
     * ({@code CON_PREVISAO}), que é lançamento de fluxo de caixa, não dívida.
     */
    static final String CONSULTA =
        "SELECT c.CLI_CODIGO, co.CLIENTE, co.CON_DOCUMENTO, co.CON_PARCELA, co.CON_DOC_ORIGEM, "
      + "co.CON_LANCTO, co.CON_VENCTO, co.CON_VALOR, co.CON_SALDO, co.CON_PAGO, "
      + "co.CON_ABATIMENTO, co.CON_HISTORICO, co.CON_TIPO, co.CHEQUE, co.BOLETO, c.CLI_TIPO "
      + "FROM CONTAS co "
      + "INNER JOIN CLIENTES c ON c.CLI_CODIGO = co.CLI_CODIGO "
      + "WHERE co.CON_BAIXA IS NULL "
      + "AND (co.CON_PREVISAO IS NULL OR co.CON_PREVISAO <> 'S')";

    /**
     * O que ainda falta: o {@code CON_SALDO} quando a origem o mantém, senão o valor menos o
     * que já entrou e menos o abatimento.
     *
     * <p>A {@code CONTAS} guarda as duas coisas — {@code CON_VALOR} com o título cheio e
     * {@code CON_SALDO} com o que resta —, e nem todo sistema mantém o saldo em dia. Por isso
     * o saldo só vale quando é positivo; fora disso a conta é refeita.
     */
    static double saldo(ResultSet rs) {
        double saldo = SmUtil.num(rs, "CON_SALDO");
        if (saldo > 0) return saldo;
        double valor = SmUtil.num(rs, "CON_VALOR");
        double pago = SmUtil.num(rs, "CON_PAGO");
        double abatimento = SmUtil.num(rs, "CON_ABATIMENTO");
        return valor - pago - abatimento;
    }

    /** A parcela é um número só na origem; o LC quer "n/n". */
    static String parcela(ResultSet rs) {
        int n = SmUtil.inteiro(rs, "CON_PARCELA");
        if (n <= 0) return "1/1";
        return n + "/" + n;
    }

    /** O histórico do título: o que a origem escreveu, ou o documento de origem. */
    static String historico(ResultSet rs) {
        String h = SmUtil.txt(rs, "CON_HISTORICO");
        if (!h.isEmpty()) return h;
        String origem = SmUtil.txt(rs, "CON_DOC_ORIGEM");
        if (!origem.isEmpty()) return "DOC ORIGEM " + origem;
        return SmUtil.txt(rs, "CLIENTE");
    }
}

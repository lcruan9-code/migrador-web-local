package br.com.lcsistemas.syspdv.ssrestro.step;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Set;

/**
 * SS RESTRO — o que é um título "em aberto" e de que lado ele cai.
 *
 * <p>Fica numa classe só porque o receber e o pagar leem exatamente a <b>mesma</b> tabela
 * ({@code dbo.Contas}) e precisam concordar no critério: se os dois discordarem, um título
 * entra duas vezes ou não entra em lugar nenhum.
 *
 * <h3>Como esta origem marca um título em aberto</h3>
 *
 * <p>O contrato manda conferir, não presumir. Foi conferido, e <b>nenhuma coluna de status
 * serve</b>: {@code Contas.Status} é 0 nos 46.484 títulos da base de referência. As quatro
 * candidatas medidas:
 *
 * <pre>
 *   critério                                     receber        pagar
 *   data de baixa nula                           316 / 49.600    54 / 12.911
 *   ValorPago = 0 ou NULL                        293 / 24.685     0 / 0
 *   ValorPago &lt; ValorDaConta (saldo)             293 / 24.685     0 / 0
 *   sem recibo em Recibos_Contas              45.247 / 2,6 mi    54 / 12.911
 * </pre>
 *
 * <p><b>Vale o saldo.</b> Um título cujo {@code ValorPago} cobre o {@code ValorDaConta} não tem
 * o que cobrar, com ou sem data de baixa — e o contrato é expresso: título já baixado vira
 * cobrança inventada. Os 23 títulos a receber que têm saldo zero e data de baixa nula, e os 54
 * a pagar na mesma situação, estão pagos por valor: a origem só não registrou a data.
 *
 * <p>O {@code Recibos_Contas} não é marcador de baixa — cobre 631 títulos de 46.484, e 45.247
 * títulos já recebidos não têm recibo nenhum.
 *
 * <p><b>Consequência para quem confere com os relatórios do operador:</b> o {@code receber.xls}
 * e o {@code oagar.xls} foram tirados do sistema filtrando {@code DataDePagamento IS NULL}, que
 * é a coluna de baixa do <i>pagar</i> — no receber a coluna é {@code DataDeRecebimento}. Por
 * isso o relatório de receber lista 2.577 títulos (R$ 248.555,26) dos quais 2.265 (R$
 * 204.382,07) estão comprovadamente recebidos. Migrar aquela lista criaria um quarto de milhão
 * de reais de dívida que não existe.
 *
 * <h3>De que lado o título cai</h3>
 *
 * <p>A {@code Contas.Natureza} vale 1 (receber), -1 (pagar) ou <b>0</b> — e o 0 está em 579
 * títulos, R$ 107.236,57, que nenhum dos dois relatórios do operador mostra. A direção desses
 * sai do plano de contas: {@code Lançamentos.Histórico} → {@code Históricos.Natureza}.
 *
 * <p>Isso não é palpite sobre o nome do histórico: foi conferido que, nos 45.905 títulos em que
 * as duas se pronunciam, elas <b>concordam 100%</b> (45.251 de natureza 1 e 654 de natureza -1,
 * zero discordância, nenhum título sem histórico). O histórico é a fonte mais completa, então é
 * ele que manda, com a {@code Contas.Natureza} de reserva.
 *
 * <p>Pelos históricos, os 579 se abrem em 490 de receita (SUPORTE, VENDAS, ALUGUEL DE
 * EQUIPAMENTOS) e 89 de despesa — e, com saldo em aberto, em 364 a receber (R$ 63.429,00) e 77
 * a pagar (R$ 24.131,89).
 */
final class SsrestroContas {

    static final String TABELA         = "Contas";
    static final String TABELA_LANC    = "Lançamentos";
    static final String TABELA_HIST    = "Históricos";

    /** Receita: o título é a receber. */
    static final int A_RECEBER = 1;
    /** Despesa: o título é a pagar. */
    static final int A_PAGAR = -1;

    private SsrestroContas() { }

    /**
     * O SELECT comum aos dois steps, já com o lançamento e o histórico ligados.
     *
     * <p>O {@code JOIN} com {@code Lançamentos} é interno porque todo título tem lançamento (0
     * órfãos na base de referência) e é de lá que sai a contraparte; o do {@code Históricos} é
     * externo, para que um histórico faltando não some com o título — nesse caso a direção cai
     * na {@code Contas.Natureza}.
     */
    static String sql(Set<String> colsContas, Set<String> colsLanc, Set<String> colsHist,
                      boolean temHistorico) {
        String origem = SsrestroUtil.ORIGEM + ".";
        StringBuilder sb = new StringBuilder();
        sb.append("SELECT ")
          .append(SsrestroUtil.txt(colsContas, "c", "Código", "codigo", 20)).append(", ")
          .append(SsrestroUtil.txt(colsContas, "c", "Natureza", "natureza", 10)).append(", ")
          .append(SsrestroUtil.txt(colsContas, "c", "ValorDaConta", "valor", 40)).append(", ")
          .append(SsrestroUtil.txt(colsContas, "c", "ValorPago", "valorpago", 40)).append(", ")
          .append(SsrestroUtil.txt(colsContas, "c", "Descontos", "descontos", 40)).append(", ")
          .append(SsrestroUtil.txt(colsContas, "c", "Acréscimos", "acrescimos", 40)).append(", ")
          .append(SsrestroUtil.txt(colsContas, "c", "Parcela", "parcela", 10)).append(", ")
          .append(SsrestroUtil.txt(colsContas, "c", "Parcelas", "parcelas", 10)).append(", ")
          .append(SsrestroUtil.txt(colsContas, "c", "Documento", "documento", 40)).append(", ")
          .append(SsrestroUtil.data(colsContas, "c", "DataDeVencimento", "vencimento")).append(", ")
          .append(SsrestroUtil.txt(colsLanc, "l", "Cliente", "cliente", 20)).append(", ")
          .append(SsrestroUtil.txt(colsLanc, "l", "Fornecedor", "fornecedor", 20)).append(", ")
          .append(SsrestroUtil.txt(colsLanc, "l", "Memorando", "memorando", 250)).append(", ")
          .append(SsrestroUtil.txt(colsLanc, "l", "NF", "nf", 20)).append(", ")
          .append(SsrestroUtil.data(colsLanc, "l", "DataDeEmissão", "emissao"));

        if (temHistorico) {
            sb.append(", ").append(SsrestroUtil.txt(colsHist, "h", "Natureza", "histnatureza", 10))
              .append(", ").append(SsrestroUtil.txt(colsHist, "h", "Descrição", "histdescricao", 40));
        } else {
            sb.append(", CAST(NULL AS VARCHAR(10)) AS histnatureza")
              .append(", CAST(NULL AS VARCHAR(40)) AS histdescricao");
        }

        sb.append(" FROM ").append(origem).append(SsrestroUtil.id(TABELA)).append(" c")
          .append(" INNER JOIN ").append(origem).append(SsrestroUtil.id(TABELA_LANC)).append(" l")
          .append(" ON l.").append(SsrestroUtil.id("Código"))
          .append(" = c.").append(SsrestroUtil.id("Lançamento"));

        if (temHistorico) {
            sb.append(" LEFT JOIN ").append(origem).append(SsrestroUtil.id(TABELA_HIST)).append(" h")
              .append(" ON h.").append(SsrestroUtil.id("Código"))
              .append(" = l.").append(SsrestroUtil.id("Histórico"));
        }
        sb.append(" ORDER BY c.").append(SsrestroUtil.id("Código"));
        return sb.toString();
    }

    /**
     * O saldo em aberto do título: {@code ValorDaConta − ValorPago}, descontos e acréscimos
     * incluídos. Zero ou negativo significa que não há o que cobrar.
     */
    static double saldo(ResultSet rs) throws SQLException {
        return saldo(SsrestroUtil.num(rs, "valor"),
                     SsrestroUtil.num(rs, "acrescimos"),
                     SsrestroUtil.num(rs, "descontos"),
                     SsrestroUtil.num(rs, "valorpago"));
    }

    /** A conta do saldo, separada para o teste alcançar sem precisar de banco. */
    static double saldo(double valor, double acrescimos, double descontos, double pago) {
        return SsrestroUtil.clamp(valor + acrescimos - descontos - pago);
    }

    /**
     * A direção do título: 1 a receber, -1 a pagar, 0 indefinida.
     *
     * <p>Manda o {@code Históricos.Natureza}; sem histórico, a {@code Contas.Natureza}.
     */
    static int direcao(ResultSet rs) throws SQLException {
        return direcao(SsrestroUtil.txt(rs, "histnatureza"), SsrestroUtil.txt(rs, "natureza"));
    }

    /** A escolha da direção, separada para o teste alcançar sem precisar de banco. */
    static int direcao(String histNatureza, String contaNatureza) {
        Integer hist = inteiro(histNatureza);
        if (hist != null && hist.intValue() != 0) return hist.intValue();
        Integer conta = inteiro(contaNatureza);
        return conta != null ? conta.intValue() : 0;
    }

    /** "3/12" quando a origem informa as duas pontas; "1/1" quando não. */
    static String parcela(ResultSet rs) throws SQLException {
        return parcela(SsrestroUtil.txt(rs, "parcela"), SsrestroUtil.txt(rs, "parcelas"));
    }

    static String parcela(String parcela, String parcelas) {
        Integer p = inteiro(parcela);
        Integer t = inteiro(parcelas);
        if (p == null || t == null || p.intValue() <= 0 || t.intValue() <= 0) return "1/1";
        return p + "/" + t;
    }

    /** O número do documento: o da origem quando há, senão o código do próprio título. */
    static String nDocumento(ResultSet rs) throws SQLException {
        String doc = SsrestroUtil.txt(rs, "documento");
        return doc.isEmpty() ? SsrestroUtil.chave(SsrestroUtil.txt(rs, "codigo")) : doc;
    }

    /** O histórico do plano de contas da origem, que é o que explica o título. */
    static String historico(ResultSet rs) throws SQLException {
        String h = SsrestroUtil.txt(rs, "histdescricao").toUpperCase();
        return h.isEmpty() ? "MIGRACAO" : h;
    }

    private static Integer inteiro(String v) {
        String t = SsrestroUtil.s(v);
        if (t.isEmpty()) return null;
        int ponto = t.indexOf('.');
        if (ponto >= 0) t = t.substring(0, ponto);
        try {
            return Integer.valueOf(Integer.parseInt(t.trim()));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

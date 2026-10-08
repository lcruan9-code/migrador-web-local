package br.com.lcsistemas.syspdv.gestaoloja.step;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Leituras do GESTÃO LOJA / GC Sistemas que se repetem em mais de um step.
 *
 * <p>O schema é PostgreSQL com <b>sufixo por tabela</b> em toda coluna: {@code _cli} no
 * cliente, {@code _prod} no produto, {@code _car} no contas a receber. Nada aqui tem SQL — é
 * só leitura defensiva.
 */
final class GcUtil {

    private GcUtil() { }

    /** Schema restaurado do {@code .backup} pelo GerenciadorPostgres. */
    static final String SCHEMA = "public";

    /** Situação de cadastro ativo (tanto em cliente quanto em produto). */
    static final int SITUACAO_ATIVO = 1;

    static String txt(String v) { return v == null ? "" : v.trim(); }

    static String txt(ResultSet rs, String coluna) {
        try { return txt(rs.getString(coluna)); } catch (SQLException e) { return ""; }
    }

    /** Data em ISO, ou null quando a origem não tem. */
    static String data(ResultSet rs, String coluna) {
        try {
            java.sql.Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
        } catch (SQLException e) {
            return null;
        }
    }

    /** Só os dígitos, como inteiro. Serve para o IBGE, que chega ora texto ora número. */
    static int inteiro(String v) {
        String so = txt(v).replaceAll("[^0-9]", "");
        if (so.isEmpty() || so.length() > 9) return 0;
        try { return Integer.parseInt(so); } catch (NumberFormatException e) { return 0; }
    }

    /**
     * O que o GC chama de nome genérico: o cadastro que ele cria sozinho na instalação.
     *
     * <p>No banco de referência são {@code SECAO PADRAO}, {@code GRUPO PADRAO} e
     * {@code MARCA PADRAO}. Migrá-los duplicaria a categoria/fabricante 1 do LC.
     */
    static boolean generico(String nome) {
        String n = txt(nome).toUpperCase();
        return n.isEmpty() || n.endsWith("PADRAO") || n.endsWith("PADRÃO");
    }

    /**
     * O saldo em aberto de um título, pela conta do próprio relatório do GC:
     * {@code Total = Valor + Juros + Despesas − Deduções − Desconto}.
     *
     * <p>Confere com o "RELATÓRIO FINANCEIRO DE CONTAS A RECEBER - TÍTULOS EM ABERTO" que o
     * cliente exporta: nas 111 linhas dele a conta fecha, e a soma dá os R$ 40.583,00 do
     * rodapé. A <b>dedução</b> é a baixa parcial — ignorá-la cobraria do cliente um valor que
     * ele já pagou (no banco de referência, R$ 3.668,50 a mais em 7 títulos).
     */
    static double saldo(double valor, double juros, double despesas, double deducoes, double desconto) {
        return valor + juros + despesas - deducoes - desconto;
    }
}

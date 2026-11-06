package br.com.lcsistemas.syspdv.shoficina.step;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.Normalizer;

/**
 * Leituras do SHOFICINA (oficina mecânica, base Microsoft Access) que se repetem em mais de
 * um step. Nada aqui tem regra de negócio — é leitura defensiva e normalização de texto.
 */
final class ShUtil {

    private ShUtil() { }

    /**
     * Schema onde o {@code GerenciadorAccess} publica as tabelas do {@code .MDB}.
     *
     * <p>O leitor carrega o Access num H2 em memória e cria os objetos com
     * {@code sanear()}, que devolve tudo em MAIÚSCULAS e entre aspas. Referência sem aspas
     * no SQL é maiusculizada pelo H2 e casa — é por isso que dá para escrever
     * {@code shoficina.itens} em minúsculas aqui, como o BST SYSTEM já faz.
     */
    static final String ORIGEM = "shoficina";

    static String txt(String v) { return v == null ? "" : v.trim(); }

    static String txt(ResultSet rs, String coluna) {
        try { return txt(rs.getString(coluna)); } catch (SQLException e) { return ""; }
    }

    /**
     * Chave de comparação de nome de cidade: sem acento, sem caixa, sem espaço dobrado.
     *
     * <p><b>Por que existe.</b> Medido nos 4.873 clientes: o mesmo município aparece como
     * {@code CONCEICAO DO JACUIPE} (171), {@code CONCEIÇÃO DO JACUIPE} (66),
     * {@code Conceição do Jacuipe} (46), {@code Conceição do Jacuípe} (15),
     * {@code conceição do jacuipe} (3), {@code CONCEIÇAO DO JACUIPE} (2) e mais meia dúzia
     * de grafias — 322 linhas no total para uma cidade só. A UF vem {@code BA}, {@code Ba}
     * e {@code ba}. Comparar o texto cru com a tabela {@code cidades} do LC acharia só uma
     * dessas formas.
     *
     * <p>As abreviações ({@code CONC. DO JACUIPE}) e os erros de digitação
     * ({@code CONCEIÃO}, {@code CONCEIÇÃO DO JACUIUPE}) continuam sem casar — corrigi-los
     * seria adivinhar, e o cliente sem cidade cai no padrão escolhido no portal.
     */
    static String chaveCidade(String v) {
        String s = txt(v).toUpperCase();
        if (s.isEmpty()) return "";
        s = Normalizer.normalize(s, Normalizer.Form.NFD)
                      .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return s.replaceAll("\\s+", " ").trim();
    }

    /** Só os dígitos, como inteiro. Zero quando não dá para ler. */
    static int inteiro(String v) {
        String so = txt(v).replaceAll("[^0-9]", "");
        if (so.isEmpty() || so.length() > 9) return 0;
        try { return Integer.parseInt(so); } catch (NumberFormatException e) { return 0; }
    }

    /**
     * Data em ISO ({@code yyyy-MM-dd}), ou {@code null} quando a origem não tem.
     *
     * <p>As colunas de data do Access chegam ao H2 como {@code TIMESTAMP}, então
     * {@code getDate} funciona — não há a armadilha do {@code '0000-00-00'} do MySQL.
     */
    static String data(ResultSet rs, String coluna) {
        try {
            java.sql.Date d = rs.getDate(coluna);
            return d == null ? null : d.toString();
        } catch (SQLException e) {
            return null;
        }
    }

    /**
     * O título está em aberto?
     *
     * <p><b>Quem manda é a coluna {@code PAGO}, e só ela.</b> Medido nas 26.708 linhas de
     * {@code CONTAS}: {@code PAGO} é {@code 'S'} ou {@code 'N'} em 100% delas — nunca nulo,
     * nunca vazio, nunca outra caixa — e bate com {@code DATA_PGTO} (todo {@code 'N'} tem
     * data de pagamento nula).
     *
     * <p><b>O que NÃO serve.</b> As cinco colunas {@code ECF_*} são a forma de pagamento no
     * caixa, não o estado do título, e levam a erro nos dois sentidos:
     * <ul>
     *   <li>elas são <b>nulas em todos</b> os 4.931 títulos a pagar. O script do setor zera
     *       os nulos e filtra {@code saldo > 0} — o que torna a condição verdadeira para a
     *       tabela inteira e migraria <b>R$ 1.913.775,61</b> de contas, quando o que está
     *       em aberto é <b>R$ 46.581,42</b>;</li>
     *   <li>no receber, 302 títulos têm {@code saldo > 0} pela conta dos ECF e
     *       {@code PAGO = 'S'} — foram pagos por meio que o caixa não registrou. Usar o
     *       saldo cobraria <b>R$ 67.067,94</b> de quem já pagou.</li>
     * </ul>
     *
     * <p>Em aberto de verdade: <b>293 títulos a receber (R$ 67.020,66)</b> e <b>106 a pagar
     * (R$ 46.581,42)</b>. Todos eles têm os {@code ECF_*} nulos, ou seja, <b>nenhum tem
     * baixa parcial</b> — por isso o valor do título é o valor em aberto.
     */
    static boolean emAberto(String pago) {
        return !"S".equalsIgnoreCase(txt(pago));
    }
}

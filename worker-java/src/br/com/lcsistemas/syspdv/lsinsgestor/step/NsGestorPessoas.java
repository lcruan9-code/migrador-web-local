package br.com.lcsistemas.syspdv.lsinsgestor.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * LSI NS GESTOR — as consultas de pessoa e de financeiro.
 *
 * <h3>Para quem o título aponta (conferido no próprio banco)</h3>
 *
 * <p>{@code CONTAS_PARCELAS.ID_PESSOA} é o <b>{@code CLIENTE.ID} quando {@code TIPO = 'R'}</b>
 * e o <b>{@code FORNECEDOR.ID} quando {@code TIPO = 'P'}</b>. Direto, sem intermediário.
 *
 * <p>Quem diz isso é o próprio sistema, nas views que ele usa para listar as contas — iguais
 * nas duas versões do produto:
 *
 * <pre>
 *   VW_LST_CONTAS_RECEBER ... WHERE C.TIPO = 'R'
 *       INNER JOIN CLIENTE CL ON CL.ID = C.ID_PESSOA
 *   VW_LST_CONTAS_PAGAR   ... WHERE C.TIPO = 'P'
 *       INNER JOIN FORNECEDOR F ON F.ID = C.ID_PESSOA
 * </pre>
 *
 * <p>E a nota fiscal confirma: ligando a parcela à sua nota por {@code ID_MOVIMENTACAO},
 * {@code NOTA_FISCAL_CABECALHO.ID_CLIENTE} é igual ao {@code ID_PESSOA} em 65 de 65 títulos
 * a receber em aberto da base Firebird (275 de 280 no total) e em 11.330 de 11.341 da base
 * SQL Server.
 *
 * <h3>A tabela IDCLIENTEFORNECEDOR NÃO serve para isto</h3>
 *
 * <p>Existe uma tabela com esse nome, e é tentador usá-la como ponte — foi o erro da
 * primeira versão deste pacote. Ela <b>não</b> é referenciada por nenhuma view, procedure
 * ou chave estrangeira do banco (nas duas versões o único módulo que a cita é uma trigger
 * de log sobre ela mesma), e o cliente que ela indica <b>nunca</b> bate com o da nota
 * fiscal: 0 de 65 na base Firebird, 0 de 11.341 na SQL Server.
 *
 * <p>Na base SQL Server o erro fica evidente: 10.165 parcelas a receber têm
 * {@code ID_PESSOA = 1}, que é o "CLIENTE CONSUMIDOR" — o balcão de uma loja, como se
 * espera. Pela ponte elas apontariam para o cliente 3, <b>que não existe</b>.
 *
 * <p><b>Não reintroduza a ponte sem refazer esta prova.</b>
 */
final class NsGestorPessoas {

    static final String TABELA_CLIENTE    = "CLIENTE";
    static final String TABELA_FORNECEDOR = "FORNECEDOR";
    static final String TABELA_CIDADE     = "CIDADE";
    static final String TABELA_PARCELAS   = "CONTAS_PARCELAS";
    static final String TABELA_DETALHE    = "CONTAS_DETALHE";

    static final String TIPO_RECEBER = "R";
    static final String TIPO_PAGAR   = "P";

    private NsGestorPessoas() { }

    /**
     * O que esta origem chama de título em aberto.
     *
     * <p>{@code SITUACAO_PARCELA} tem 4 linhas: 1 EM ABERTO, 2 PAGO, 3 CANCELADO, 4
     * RENEGOCIADO. O status mora no <b>detalhe</b>, não na parcela (na parcela a coluna
     * existe e vem NULL). Valem os dois testes — a situação diz o que o sistema pensa e a
     * data diz o que aconteceu. Nas duas bases medidas eles concordam, e a situação 3
     * (CANCELADO) fica de fora de propósito: na base SQL Server há 2 detalhes cancelados
     * sem data de pagamento, que não são dívida.
     */
    static String filtroAberto(String alias) {
        return alias + ".DATA_PAGAMENTO IS NULL"
             + " AND " + alias + ".ID_SITUACAO_PARCELA IN (" + NsGestorUtil.SITUACOES_ABERTAS + ")";
    }

    /**
     * O SELECT dos lançamentos em aberto de um tipo.
     *
     * <p>O {@code TIPO} filtra na parcela. Além de {@code R} e {@code P}, a base SQL Server
     * traz 6 parcelas de tipo {@code C}, sem significado conhecido — elas não entram em
     * nenhum dos dois steps justamente porque o filtro é por igualdade.
     */
    static String sqlContasAbertas(String tipo) {
        return "SELECT d.ID, d.VALOR, d.VALOR_PAGO, d.DATA_VENCIMENTO, d.NUMERO_PARCELA, "
             + "d.ID_CONTAS_PARCELAS, "
             + "p.ID_PESSOA, p.NUMERO_DOCUMENTO, p.DATA_LANCAMENTO "
             + "FROM " + TABELA_DETALHE + " d "
             + "INNER JOIN " + TABELA_PARCELAS + " p ON p.ID = d.ID_CONTAS_PARCELAS "
             + "WHERE " + filtroAberto("d") + " AND p.TIPO = '" + tipo + "' "
             + "ORDER BY d.ID_CONTAS_PARCELAS, d.NUMERO_PARCELA";
    }

    /** Quantas parcelas cada título tem, para montar o "3/10" do LC. */
    static Map<Integer, Integer> totalDeParcelas(Connection fb) throws SQLException {
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT ID_CONTAS_PARCELAS, COUNT(*) AS QTD FROM " + TABELA_DETALHE
              + " GROUP BY ID_CONTAS_PARCELAS");
            while (rs.next()) {
                mapa.put(Integer.valueOf(rs.getInt(1)), Integer.valueOf(rs.getInt(2)));
            }
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { }
            if (st != null) try { st.close(); } catch (SQLException ignored) { }
        }
        return mapa;
    }

    /** O cadastro de cliente. */
    static String sqlCliente() {
        return "SELECT ID, NOME, TIPO_PESSOA, CPF_CNPJ, INSCRICAO_ESTADUAL, "
             + "INSCRICAO_MUNICIPAL, EMAIL, SITE, DATA_CADASTRO, DATA_NASCIMENTO, "
             + "LOGRADOURO, NUMERO, COMPLEMENTO, BAIRRO, CEP, CODIGO_IBGE_CIDADE, "
             + "FONE1, FONE2, FAX, CELULAR, CONTATO, LIMITE, NOMEDOPAI, NOMEDAMAE, "
             + "ID_SITUACAO_CLIENTE "
             + "FROM " + TABELA_CLIENTE + " ORDER BY ID";
    }

    /**
     * O cadastro de fornecedor, já com o IBGE do município.
     *
     * <p>O fornecedor guarda {@code ID_CIDADE}, que é a chave da tabela {@code CIDADE} —
     * não o IBGE. O {@code LEFT JOIN} é externo porque o "FORNECEDOR PADRAO" não tem
     * cidade.
     */
    static String sqlFornecedor() {
        return "SELECT f.ID, f.RAZAO_SOCIAL, f.FANTASIA, f.TIPO_PESSOA, f.CNPJ_CPF, "
             + "f.INSCRICAO_ESTADUAL, f.EMAIL, f.LOGRADOURO, f.NUMERO, f.COMPLEMENTO, "
             + "f.BAIRRO, f.CEP, f.FONE1, f.FONE2, f.FAX, f.CELULAR, f.CONTATO, "
             + "c.CODIGO_IBGE "
             + "FROM " + TABELA_FORNECEDOR + " f "
             + "LEFT JOIN " + TABELA_CIDADE + " c ON c.IDCIDADE = f.ID_CIDADE "
             + "ORDER BY f.ID";
    }

    /**
     * O que não tem coluna própria no destino, reunido para a observação.
     *
     * <p>Os telefones <b>não</b> entram aqui: eles vão nos campos próprios do LC, como
     * manda o contrato. O script do setor joga todos na obs e deixa as colunas vazias.
     */
    static String observacao(String contato, String complemento) {
        StringBuilder sb = new StringBuilder();
        junta(sb, "CONTATO", contato);
        junta(sb, "COMPL", complemento);
        return sb.toString();
    }

    private static void junta(StringBuilder sb, String rotulo, String valor) {
        String v = NsGestorUtil.s(valor);
        if (v.isEmpty()) return;
        if (sb.length() > 0) sb.append(" | ");
        sb.append(rotulo).append(": ").append(v);
    }
}

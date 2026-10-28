package br.com.lcsistemas.syspdv.lsinsgestor.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * LSI NS GESTOR — a ponte de pessoa e as consultas que dependem dela.
 *
 * <h3>Por que existe uma ponte</h3>
 *
 * <p>{@code CONTAS_PARCELAS.ID_PESSOA} não aponta para {@code CLIENTE} nem para
 * {@code FORNECEDOR}: aponta para {@code IDCLIENTEFORNECEDOR}, onde cada linha tem
 * {@code ID_CLIENTE} <b>ou</b> {@code ID_FORNECEDOR}. Na base de referência são 358 linhas
 * — 340 de cliente e 18 de fornecedor, nenhuma com os dois.
 *
 * <p>As sequências não coincidem ({@code CLIENTE.ID} vai a 340, {@code FORNECEDOR.ID} a 17
 * e a ponte a 358), então tratar {@code ID_PESSOA} como id de cliente — que é o que o
 * script do setor faz — pendura o título na ficha errada: só 2 dos 369 lançamentos a
 * receber em aberto casam por coincidência.
 *
 * <h3>Quem recebe cadastro do outro lado</h3>
 *
 * <p>No LC o {@code receber} exige cliente e o {@code pagar} exige fornecedor, mas nesta
 * origem o título cruza: na base de referência 9 títulos <b>a receber</b> (R$ 33.650,00)
 * são de quem a ponte diz ser fornecedor, e 29 títulos <b>a pagar</b> (R$ 306.351,67) são
 * de quem a ponte diz ser cliente — 24 deles de uma pessoa só.
 *
 * <p>Por isso quem tem título em aberto do lado que não é o seu <b>ganha o cadastro
 * correspondente</b>: o fornecedor com título a receber vira também cliente, o cliente com
 * título a pagar vira também fornecedor. Descartar esses títulos jogaria fora a maior parte
 * do contas a pagar.
 */
final class NsGestorPessoas {

    static final String TABELA_CLIENTE    = "CLIENTE";
    static final String TABELA_FORNECEDOR = "FORNECEDOR";
    static final String TABELA_CIDADE     = "CIDADE";
    static final String TABELA_PONTE      = "IDCLIENTEFORNECEDOR";
    static final String TABELA_PARCELAS   = "CONTAS_PARCELAS";
    static final String TABELA_DETALHE    = "CONTAS_DETALHE";

    static final String TIPO_RECEBER = "R";
    static final String TIPO_PAGAR   = "P";

    private NsGestorPessoas() { }

    /** {@code IDCLIENTEFORNECEDOR.ID} → chave de pessoa ({@code "C:12"} / {@code "F:5"}). */
    static Map<Integer, String> ponte(Connection fb) throws SQLException {
        Map<Integer, String> mapa = new HashMap<Integer, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT ID, ID_CLIENTE, ID_FORNECEDOR FROM " + TABELA_PONTE);
            while (rs.next()) {
                int id = rs.getInt("ID");
                int cli = rs.getInt("ID_CLIENTE");
                if (rs.wasNull()) cli = 0;
                int forn = rs.getInt("ID_FORNECEDOR");
                if (rs.wasNull()) forn = 0;

                if (forn > 0)      mapa.put(Integer.valueOf(id), NsGestorUtil.chaveFornecedor(forn));
                else if (cli > 0)  mapa.put(Integer.valueOf(id), NsGestorUtil.chaveCliente(cli));
            }
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { }
            if (st != null) try { st.close(); } catch (SQLException ignored) { }
        }
        return mapa;
    }

    /**
     * As chaves de pessoa que têm título em aberto do tipo pedido.
     *
     * <p>Serve para o {@code ClienteStep} saber quais fornecedores precisam de ficha de
     * cliente, e para o {@code FornecedorStep} saber quais clientes precisam de ficha de
     * fornecedor.
     */
    static Set<String> chavesComTituloAberto(Connection fb, Map<Integer, String> ponte,
                                             String tipo) throws SQLException {
        Set<String> chaves = new HashSet<String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT DISTINCT p.ID_PESSOA FROM " + TABELA_DETALHE + " d"
              + " INNER JOIN " + TABELA_PARCELAS + " p ON p.ID = d.ID_CONTAS_PARCELAS"
              + " WHERE " + filtroAberto("d") + " AND p.TIPO = '" + tipo + "'");
            while (rs.next()) {
                int idPessoa = rs.getInt(1);
                String chave = ponte.get(Integer.valueOf(idPessoa));
                if (chave != null) chaves.add(chave);
            }
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { }
            if (st != null) try { st.close(); } catch (SQLException ignored) { }
        }
        return chaves;
    }

    /**
     * O que esta origem chama de título em aberto.
     *
     * <p>{@code SITUACAO_PARCELA} tem 4 linhas: 1 EM ABERTO, 2 PAGO, 3 CANCELADO, 4
     * RENEGOCIADO. O status mora no <b>detalhe</b>, não na parcela (na parcela a coluna
     * existe e é NULL nas 349 linhas). Na base de referência a situação 1 sempre vem com
     * {@code DATA_PAGAMENTO} nula e as situações 2 e 3 sempre com data preenchida, então os
     * dois testes concordam — mas valem os dois, porque é a situação que diz o que o
     * sistema pensa e a data que diz o que aconteceu.
     */
    static String filtroAberto(String alias) {
        return alias + ".DATA_PAGAMENTO IS NULL"
             + " AND " + alias + ".ID_SITUACAO_PARCELA IN (" + NsGestorUtil.SITUACOES_ABERTAS + ")";
    }

    /** O SELECT dos lançamentos em aberto de um tipo ({@code R} ou {@code P}). */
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
    static String observacao(String contato, String complemento, String extra) {
        StringBuilder sb = new StringBuilder();
        junta(sb, "CONTATO", contato);
        junta(sb, "COMPL", complemento);
        if (NsGestorUtil.s(extra).length() > 0) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append(NsGestorUtil.s(extra));
        }
        return sb.toString();
    }

    private static void junta(StringBuilder sb, String rotulo, String valor) {
        String v = NsGestorUtil.s(valor);
        if (v.isEmpty()) return;
        if (sb.length() > 0) sb.append(" | ");
        sb.append(rotulo).append(": ").append(v);
    }
}

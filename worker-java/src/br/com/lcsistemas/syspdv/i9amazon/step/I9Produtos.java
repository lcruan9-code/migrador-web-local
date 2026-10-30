package br.com.lcsistemas.syspdv.i9amazon.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * I9 — as consultas compartilhadas e os mapas que mais de um step usa.
 *
 * <p>Fica num lugar só para que o {@code ProdutoStep} e os steps de lookup não possam
 * discordar sobre o que é o código de um produto ou sobre quais GTINs existem.
 */
final class I9Produtos {

    static final String TABELA           = "cad_produto";
    static final String TABELA_GTIN      = "cad_produto_gtin";
    static final String TABELA_CLIENTE   = "cad_cliente";
    static final String TABELA_CATEGORIA = "cad_categoria";
    static final String TABELA_SUBCAT    = "cad_subcategoria";
    static final String TABELA_TRIB_ICMS = "cad_trib_icms";
    static final String TABELA_TRIB_PIS  = "cad_trib_pis";
    static final String TABELA_TRIB_COF  = "cad_trib_cofins";
    static final String TABELA_PROD_FORN = "cad_produto_fornecedor";
    static final String TABELA_MEDICAMENTO = "cad_produto_medicamento";
    static final String TABELA_RECEBER   = "fin_receber";
    static final String TABELA_PAGAR     = "fin_pagar";

    private I9Produtos() { }

    /**
     * O SELECT do produto.
     *
     * <p><b>O código do LC é o {@code cod}, não o {@code cod_referencia}.</b> Na base
     * medida o {@code cod_referencia} está vazio nos 15.321 produtos, enquanto o
     * {@code cod} é {@code NOT NULL} e, nos itens de balança, já vem com 4 ou 6 dígitos e o
     * zero à esquerda no lugar — exatamente o que a balança lê.
     */
    static String sqlProduto() {
        return "SELECT p.id, p.cod, p.cod_referencia, p.cod_fabricante, "
             + "p.descricao, p.descricao2, p.ncm, p.cest, p.unidade, "
             + "p.adi_pode_balanca, p.adi_pode_fracionado, "
             + "p.est_qtd, p.est_minimo, p.est_max, p.est_local, "
             + "p.pre_vCusto_medio, p.pre_vCusto_Inicial, "
             + "p.pre_vPreco_venda, p.pre_vPreco_venda2, p.pre_qtd_minimapv2, p.pre_pdesconto_max2, "
             + "p.pre_vPreco_venda3, p.pre_qtd_minimapv3, p.pre_pdesconto_max3, p.pre_vPreco_prazo, "
             + "p.id_subcategoria, p.fabricante, p.fornecedor, "
             + "i.icms_CST_NFCe AS cst_origem, "
             + "pis.pis_cst AS pis_cst, pis.pis_ppis AS pis_aliq, "
             + "cof.cofins_cst AS cofins_cst, cof.cofins_pcofins AS cofins_aliq "
             + "FROM " + TABELA + " p "
             + "LEFT JOIN " + TABELA_TRIB_ICMS + " i ON i.icms_id = p.id_trib_icms "
             + "LEFT JOIN " + TABELA_TRIB_PIS  + " pis ON pis.pis_id = p.id_trib_pis "
             + "LEFT JOIN " + TABELA_TRIB_COF  + " cof ON cof.cofins_id = p.id_cofins "
             + "ORDER BY p.id";
    }

    /**
     * Os GTINs de cada produto, em ordem.
     *
     * <p>O primeiro vira o código de barras do produto; os demais viram produtos próprios,
     * como grade (decisão do operador em 29/10/2026). Na base medida 14.181 produtos têm um
     * GTIN só, 26 têm dois e 1 tem três.
     *
     * <p>Oito GTINs da base têm caractere que não é dígito ({@code ETTI}, {@code 0001,1},
     * {@code ...697A}) — esses não são código de barras e ficam de fora, contados no log.
     */
    static Map<Integer, List<String>> gtinsPorProduto(Connection my) throws SQLException {
        Map<Integer, List<String>> mapa = new HashMap<Integer, List<String>>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT idproduto, gtin FROM " + TABELA_GTIN
              + " WHERE gtin IS NOT NULL AND gtin <> '' ORDER BY idproduto, id");
            while (rs.next()) {
                String gtin = I9Util.s(rs.getString("gtin"));
                if (gtin.isEmpty() || !gtin.equals(I9Util.soDigitos(gtin))) continue;
                if (gtin.length() > 15) continue;

                Integer id = Integer.valueOf(rs.getInt("idproduto"));
                List<String> lista = mapa.get(id);
                if (lista == null) { lista = new ArrayList<String>(); mapa.put(id, lista); }
                if (!lista.contains(gtin)) lista.add(gtin);
            }
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { }
            if (st != null) try { st.close(); } catch (SQLException ignored) { }
        }
        return mapa;
    }

    /**
     * {@code cad_produto.id} → id do fornecedor na origem.
     *
     * <p>A ligação oficial é {@code cad_produto_fornecedor}; quando ela está vazia — como
     * na base medida — vale a coluna {@code cad_produto.fornecedor}, que também tem chave
     * estrangeira declarada para {@code cad_cliente}.
     */
    static Map<Integer, Integer> fornecedorDoProduto(Connection my) {
        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT idproduto, MIN(id_fornecedor) AS id_fornecedor FROM " + TABELA_PROD_FORN
              + " WHERE id_fornecedor IS NOT NULL AND id_fornecedor > 0 GROUP BY idproduto");
            while (rs.next()) {
                mapa.put(Integer.valueOf(rs.getInt("idproduto")),
                         Integer.valueOf(rs.getInt("id_fornecedor")));
            }
        } catch (SQLException ignored) {
            // A tabela pode nem existir em instalacao antiga; o fallback cobre.
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException e2) { }
            if (st != null) try { st.close(); } catch (SQLException e2) { }
        }
        return mapa;
    }

    /** O cadastro de pessoa, filtrado pelo papel ({@code isCliente}, {@code isFornecedor}…). */
    static String sqlPessoa(String flagDoPapel) {
        return "SELECT id, razao_social, nome_fantasia, tipo, cnpj_cpf, ie, rg, "
             + "endereco, numero, complemento, bairro, cep, cod_cidade, "
             + "fone, fonecel, fax, email, obs, adi_nascimento, limite_credito, "
             + "fil_mae, fil_pai "
             + "FROM " + TABELA_CLIENTE + " WHERE " + flagDoPapel + " = 1 ORDER BY id";
    }

    /**
     * O que esta origem chama de título em aberto.
     *
     * <p><b>{@code VINCENDO} entra.</b> A coluna {@code situacao} tem {@code DEFAULT
     * 'VINCENDO'} no schema, e o script do setor filtra só {@code ABERTO} e {@code VENCIDO}
     * — ou seja, um título <i>a vencer</i>, que é dívida em aberto que ainda não passou do
     * prazo, ficava de fora da migração. Não deu para confirmar na base medida, que tem o
     * financeiro vazio, mas o schema é evidência suficiente para não repetir o filtro.
     *
     * <p>O step loga a distribuição de {@code situacao} que encontrou, para que um valor
     * novo apareça no log do job em vez de sumir calado.
     */
    static String situacoesEmAberto() {
        return "'ABERTO', 'VENCIDO', 'VINCENDO'";
    }
}

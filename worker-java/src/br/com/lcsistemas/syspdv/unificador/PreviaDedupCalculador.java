package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.ParDedup;
import br.com.lcsistemas.syspdv.unificador.modelo.PreviaDedup;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Quantos registros da filial casariam com a matriz, por chave.
 *
 * Só leitura — serve para o operador ver antes de decidir. O SQL é o mesmo do de-para
 * real (Plano 2), para que a prévia não minta.
 */
public class PreviaDedupCalculador {

    /** Remove a pontuação de um documento dentro do SQL. Espelha Documentos.normalizar. */
    private static String semPontuacao(String coluna) {
        return "REPLACE(REPLACE(REPLACE(IFNULL(" + coluna + ",''),'.',''),'-',''),'/','')";
    }

    /** Documento zerado nunca é chave. Espelha Documentos.ehChaveValida. */
    private static final String DOC_VALIDO =
            "LENGTH(" + semPontuacao("%s") + ") IN (11,14) "
          + "AND " + semPontuacao("%s") + " "
          + "NOT IN ('00000000000','00000000000000')";

    private final Connection conn;

    public PreviaDedupCalculador(Connection conn) {
        this.conn = conn;
    }

    public PreviaDedup calcular(String matriz, String filial, int limiteAmostra)
            throws SQLException {

        long porBarras = umNumero(
                "SELECT COUNT(DISTINCT e.id) FROM `" + filial + "`.produto e "
              + "JOIN `" + matriz + "`.produto l ON l.codigo_barras = e.codigo_barras "
              + "WHERE LENGTH(IFNULL(e.codigo_barras,'')) >= 1");

        long soPorNome = umNumero(
                "SELECT COUNT(DISTINCT e.id) FROM `" + filial + "`.produto e "
              + "JOIN `" + matriz + "`.produto l ON l.nome = e.nome "
              + "WHERE NOT EXISTS (SELECT 1 FROM `" + matriz + "`.produto l2 "
              + "                  WHERE l2.codigo_barras = e.codigo_barras "
              + "                    AND LENGTH(IFNULL(e.codigo_barras,'')) >= 1)");

        long totalProduto = umNumero("SELECT COUNT(*) FROM `" + filial + "`.produto");

        // Os dois lados sao normalizados porque bancos LC diferentes guardam o mesmo
        // documento com mascaras diferentes: medido em 2026-09-03, a matriz tinha 43
        // fornecedores so com digitos e a filial 57 todos com pontuacao. Comparar cru
        // casaria zero e a previa reportaria todos como novos.
        // Os clientes de balcao (ids 1 e 2 da filial) ficam de fora da conta inteira:
        // a execucao nao os migra, entao conta-los como "novos" prometeria cadastros
        // que nunca aparecem.
        String semBalcao = " AND e.id NOT IN (1,2) ";

        String docCliente = String.format(DOC_VALIDO, "e.cpf_cnpj", "e.cpf_cnpj");
        long clienteCasa = umNumero(
                "SELECT COUNT(DISTINCT e.id) FROM `" + filial + "`.cliente e "
              + "JOIN `" + matriz + "`.cliente l ON " + semPontuacao("l.cpf_cnpj")
              + " = " + semPontuacao("e.cpf_cnpj") + " "
              + "WHERE " + docCliente + semBalcao);
        long totalCliente = umNumero(
                "SELECT COUNT(*) FROM `" + filial + "`.cliente e WHERE 1=1" + semBalcao);

        // Fornecedor casa em CASCATA — documento e, para quem sobrou, NOME. E' o que
        // a execucao faz (MapaFornecedorStep), e e' o que resolve PADRAO / AJUSTE DE
        // ESTOQUE, que existem dos dois lados com documento zerado. Contar so' o
        // documento subestimava o reaproveitamento: na MDV a previa dizia 27 e a
        // execucao criava 29 — o operador decidia com um numero que nao acontecia.
        String docForn = String.format(DOC_VALIDO, "e.cnpj_cpf", "e.cnpj_cpf");
        String casaPorDoc =
                "EXISTS (SELECT 1 FROM `" + matriz + "`.fornecedor l WHERE "
              + semPontuacao("l.cnpj_cpf") + " = " + semPontuacao("e.cnpj_cpf")
              + " AND " + docForn + ")";
        String casaPorNome =
                "EXISTS (SELECT 1 FROM `" + matriz + "`.fornecedor l "
              + "WHERE l.nome = e.nome AND LENGTH(IFNULL(e.nome,'')) >= 1)";
        long fornCasa = umNumero(
                "SELECT COUNT(*) FROM `" + filial + "`.fornecedor e "
              + "WHERE " + casaPorDoc + " OR " + casaPorNome);
        long totalForn = umNumero("SELECT COUNT(*) FROM `" + filial + "`.fornecedor");

        return new PreviaDedup(
                porBarras, soPorNome, totalProduto - porBarras - soPorNome,
                clienteCasa, totalCliente - clienteCasa,
                fornCasa,    totalForn    - fornCasa,
                amostraNome(matriz, filial, limiteAmostra));
    }

    /** Pares que casariam SÓ por nome — o que o operador precisa ver antes de aceitar. */
    private List<ParDedup> amostraNome(String matriz, String filial, int limite)
            throws SQLException {
        List<ParDedup> pares = new ArrayList<ParDedup>();
        if (limite <= 0) return pares;

        String sql =
                "SELECT e.id ide, e.nome nome_e, MIN(l.id) idl "
              + "FROM `" + filial + "`.produto e "
              + "JOIN `" + matriz + "`.produto l ON l.nome = e.nome "
              + "WHERE NOT EXISTS (SELECT 1 FROM `" + matriz + "`.produto l2 "
              + "                  WHERE l2.codigo_barras = e.codigo_barras "
              + "                    AND LENGTH(IFNULL(e.codigo_barras,'')) >= 1) "
              + "GROUP BY e.id, e.nome ORDER BY e.id LIMIT " + limite;

        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                pares.add(new ParDedup("nome", rs.getInt("ide"),
                        rs.getString("nome_e"), rs.getInt("idl")));
            }
        }
        return pares;
    }

    private long umNumero(String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }
}

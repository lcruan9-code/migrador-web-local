package br.com.lcsistemas.syspdv.rm.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

/**
 * Sonda de colunas do RM SISTEMAS: diz o que ESTA base tem antes de montar o SELECT.
 *
 * <p>O schema do RM muda entre versões — e pedir uma coluna que não existe não deixa o campo
 * vazio: derruba o SELECT inteiro, e com ele o cadastro de produtos do cliente. Toda coluna
 * que não está em todas as bases passa por aqui.
 *
 * <p>MEDIDO 18/12/2026, no dicionário de {@code _DadosRSV.mdf} (R M Sistemas, loja RSV):
 * {@code dbo.tab_estoque} traz a classificação como TEXTO — {@code MarcaEstoque},
 * {@code GrupoEstoque}, {@code SubGrupoEstoque}, {@code ClasseEstoque} — e a locação em três
 * formas possíveis. O mesmo arquivo tem ainda um cadastro de produto com FKs
 * ({@code ID_MARCA, ID_GRUPO, ID_SUBGRUPO, ID_FABRICANTE, ID_LOCACAO}) e as tabelas
 * {@code TAB_MARCA}, {@code TAB_GRUPO}, {@code TAB_FABRICANTE}, {@code TAB_LOCACAO}. Qual
 * dos dois lados está populado NÃO foi verificado: o cliente mandou o {@code .mdf} sem o
 * {@code .ldf} e o banco não abre sem ele. Por isso o texto é o caminho preferido (é o que os
 * steps do RM sempre leram) e a FK entra só onde o texto não existe.
 */
final class RmColunas {

    private static final Logger LOG = Logger.getLogger(RmColunas.class.getName());

    private RmColunas() { }

    /** A tabela/coluna existe nesta base? Compara sem caixa: o catálogo não é consistente. */
    static boolean tem(Connection ms, String tabela, String coluna) {
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE UPPER(TABLE_NAME) = UPPER('" + tabela + "') "
                + "AND UPPER(COLUMN_NAME) = UPPER('" + coluna + "')");
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException e) {
            return false;
        } finally { fecha(rs); fecha(st); }
    }

    /** Primeira das candidatas que existe em {@code dbo.tab_estoque}, ou {@code null}. */
    static String colunaEstoque(Connection ms, String... candidatas) {
        for (int i = 0; i < candidatas.length; i++) {
            if (tem(ms, "tab_estoque", candidatas[i])) return candidatas[i];
        }
        return null;
    }

    /**
     * Expressão que devolve o texto da coluna, ou constante vazia quando ela não existe.
     * O alias fica por conta de quem chama.
     */
    static String texto(String coluna, int tamanho) {
        return coluna == null
            ? "CAST('' AS VARCHAR(" + tamanho + "))"
            : "CAST(e." + coluna + " AS VARCHAR(" + tamanho + "))";
    }

    /** Chave de deduplicação dos nomes de classificação: sem espaço sobrando, sem caixa. */
    static String chave(String nome) {
        return nome == null ? "" : nome.trim().replaceAll("\\s+", " ").toUpperCase();
    }

    static void avisaAusente(String step, String eixo, String... candidatas) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < candidatas.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(candidatas[i]);
        }
        LOG.warning("[" + step + "] esta base nao tem " + eixo + " em tab_estoque (procurei "
            + sb + "). Os produtos ficam na linha padrao do LC.");
    }

    private static void fecha(AutoCloseable c) {
        if (c != null) { try { c.close(); } catch (Exception ignored) { } }
    }
}

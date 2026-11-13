package br.com.lcsistemas.syspdv.adaptador;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Diferencia CLIPP (legado) de CLIPP STORE / CLIP PRO pela impressão digital do banco.
 *
 * <p><b>Por que existe:</b> os dois têm schema quase igual — as 9 tabelas que o Clipp legado lê
 * (TB_CLIENTE, TB_CLI_PF, TB_CLI_PJ, TB_ESTOQUE, TB_EST_GRUPO, TB_EST_PRODUTO, TB_EST_SUBGRUPO,
 * TB_FORNECEDOR, TB_UNI_MEDIDA) são um <b>subconjunto</b> das 15 do Pro. Pelo nome do arquivo
 * (CLIPP.FDB nos dois casos) não dá para saber qual é, e escolher errado custa caro:
 * <ul>
 *   <li>escolher <b>clipp</b> num banco Pro deixa contas a receber, a pagar e lotes de fora —
 *       no caso real testado, 7.652 títulos a receber e 562 a pagar simplesmente não migrariam;</li>
 *   <li>escolher <b>clippro</b> num banco legado quebra nas tabelas que não existem.</li>
 * </ul>
 *
 * <p><b>Regra:</b> se o banco tem qualquer uma das tabelas exclusivas do Pro, é Pro. Consulta o
 * catálogo do próprio Firebird ({@code RDB$RELATIONS}), então não depende de tentar e falhar.
 */
final class DetectorClipp {

    private static final Logger LOG = Logger.getLogger(DetectorClipp.class.getName());

    /** Tabelas que só existem no Clipp Store / Clip Pro. */
    private static final String[] EXCLUSIVAS_PRO = {
        "TB_EST_IDENTIFICADOR", "TB_CONTA_RECEBER", "TB_CONTA_PAGAR", "TB_LOTE"
    };

    private DetectorClipp() {}

    /**
     * @return true quando o banco tem marca de Clipp Store / Clip Pro. Em caso de dúvida
     *         (catálogo ilegível) devolve false e o sistema escolhido no portal é mantido.
     */
    static boolean ehClipPro(Connection fb) {
        List<String> achadas = tabelasExclusivasPresentes(fb);
        if (achadas.isEmpty()) return false;
        LOG.info("[DetectorClipp] marcas de Clip Pro no banco: " + achadas);
        return true;
    }

    /**
     * O que a sondagem viu — <b>e se ela conseguiu ver</b>.
     *
     * <p>Lista vazia tem dois significados opostos: "este banco é o Clipp legado" e "não
     * consegui ler o catálogo". Enquanto havia duas opções na tela, confundir os dois era
     * simétrico. Com <b>uma entrada só</b> no portal, deixou de ser: a queda passaria a ser
     * sempre para o motor legado, que não migra contas a receber, a pagar nem lotes — e some
     * com elas sem erro nenhum. Por isso a leitura do catálogo é reportada à parte.
     */
    static final class Impressao {
        /** Tabelas exclusivas do Pro encontradas; vazia num banco legado. */
        final List<String> marcasPro;
        /** false quando o {@code RDB$RELATIONS} não pôde ser lido — aí nada se conclui. */
        final boolean catalogoLegivel;

        Impressao(List<String> marcasPro, boolean catalogoLegivel) {
            this.marcasPro = marcasPro;
            this.catalogoLegivel = catalogoLegivel;
        }

        boolean ehPro()     { return catalogoLegivel && !marcasPro.isEmpty(); }
        boolean ehLegado()  { return catalogoLegivel && marcasPro.isEmpty(); }
    }

    /** Sonda o catálogo do Firebird e devolve o que viu, dizendo se conseguiu ver. */
    static Impressao sondar(Connection fb) {
        if (fb == null) return new Impressao(new ArrayList<String>(), false);
        Statement st = null; ResultSet rs = null;
        try {
            StringBuilder inList = new StringBuilder();
            for (String t : EXCLUSIVAS_PRO) {
                if (inList.length() > 0) inList.append(", ");
                inList.append('\'').append(t).append('\'');
            }
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT TRIM(RDB$RELATION_NAME) FROM RDB$RELATIONS "
                + "WHERE RDB$SYSTEM_FLAG = 0 AND TRIM(RDB$RELATION_NAME) IN (" + inList + ")");
            List<String> achadas = new ArrayList<String>();
            while (rs.next()) {
                String n = rs.getString(1);
                if (n != null) achadas.add(n.trim());
            }
            return new Impressao(achadas, true);
        } catch (SQLException e) {
            LOG.warning("[DetectorClipp] não foi possível ler RDB$RELATIONS: " + e.getMessage());
            return new Impressao(new ArrayList<String>(), false);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignore) {}
            if (st != null) try { st.close(); } catch (SQLException ignore) {}
        }
    }

    /** Tabelas exclusivas do Pro que existem neste banco (para o log dizer o porquê). */
    static List<String> tabelasExclusivasPresentes(Connection fb) {
        List<String> out = new ArrayList<String>();
        if (fb == null) return out;
        StringBuilder inList = new StringBuilder();
        for (String t : EXCLUSIVAS_PRO) {
            if (inList.length() > 0) inList.append(", ");
            inList.append('\'').append(t).append('\'');
        }
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT TRIM(RDB$RELATION_NAME) FROM RDB$RELATIONS "
                + "WHERE RDB$SYSTEM_FLAG = 0 AND TRIM(RDB$RELATION_NAME) IN (" + inList + ")");
            while (rs.next()) {
                String n = rs.getString(1);
                if (n != null) out.add(n.trim());
            }
        } catch (SQLException e) {
            LOG.warning("[DetectorClipp] não foi possível ler RDB$RELATIONS: " + e.getMessage());
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignore) {}
            if (st != null) try { st.close(); } catch (SQLException ignore) {}
        }
        return out;
    }
}

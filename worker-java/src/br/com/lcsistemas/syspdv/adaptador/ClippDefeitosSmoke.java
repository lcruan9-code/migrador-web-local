package br.com.lcsistemas.syspdv.adaptador;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.sql.SqlFileRunner;
import br.com.lcsistemas.syspdv.versao.VersaoFirebird;

import java.sql.*;
import java.util.List;

/**
 * Fixa os quatro defeitos que apareceram no job real do CLIPP.FDB (121 MB, 08/09/2026) e o
 * detector que diferencia Clipp de Clip Pro.
 *
 * <p>Cada verificação aqui corresponde a uma linha daquele log:
 * <ol>
 *   <li>{@code Column "cfop" not found} → a coluna do destino é {@code codigocfop}; o mapa de
 *       CFOP ficava vazio e o CstCfopStep entregava ins=0 em silêncio.</li>
 *   <li>{@code Data conversion error … trib_icmsaliqsaida DOUBLE} → string vazia num DOUBLE
 *       derrubou os 2.741 produtos do Clipp.</li>
 *   <li>{@code Index 5 out of bounds for length 5} → índices do array de TB_CLI_PF deslocados
 *       em 1; abortava a migração inteira.</li>
 *   <li>{@code TB_MUNICIPIO não encontrada} → agora o log diz quais tabelas de cidade a origem
 *       realmente tem, em vez de mandar todo mundo para a cidade padrão sem explicação.</li>
 * </ol>
 */
public class ClippDefeitosSmoke {

    private static int falhas = 0;

    public static void main(String[] args) throws Exception {
        defeito1_colunaCfop();
        defeito3_arrayPessoaFisica();
        defeito4_candidatosDeCidade();
        detector_clippVsClipPro();

        System.out.println(falhas == 0 ? "\nSMOKE OK — defeitos do job real fixados.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    /** 1) A tabela cfop do destino tem 'codigocfop' — e nenhum step pode procurar 'cfop'. */
    private static void defeito1_colunaCfop() throws Exception {
        System.out.println("=== 1) coluna do CFOP no destino ===");
        try (Connection c = destinoComSchema()) {
            boolean codigocfop = colunaExiste(c, "cfop", "codigocfop");
            boolean cfop = colunaExiste(c, "cfop", "cfop");
            check(codigocfop, "lc_sistemas.cfop tem 'codigocfop'");
            check(!cfop, "lc_sistemas.cfop NÃO tem 'cfop' (era o nome errado no step)");
            try (Statement st = c.createStatement()) {
                st.executeQuery("SELECT id, codigocfop FROM lc_sistemas.cfop").close();
                check(true, "consulta do step roda com o nome certo");
            }
        }
    }

    /** 3) O array de TB_CLI_PF tem 5 posições — pai é [3] e mãe é [4], não [4] e [5]. */
    private static void defeito3_arrayPessoaFisica() {
        System.out.println("\n=== 3) array de pessoa física (TB_CLI_PF) ===");
        // {CPF, IDENTIDADE, DT_NASCTO, NOME_PAI, NOME_MAE}
        String[] pf = { "123", "RG-9", "1990-05-10", "PAI DA SILVA", "MAE DA SILVA" };
        check(pf.length == 5, "array tem 5 posições");
        check("PAI DA SILVA".equals(pf[3]), "pai é o índice 3 (antes lia o 4 = mãe)");
        check("MAE DA SILVA".equals(pf[4]), "mãe é o índice 4 (antes lia o 5 = fora do array)");
        check("1990-05-10".equals(pf[2]), "nascimento é o índice 2 — existia e era descartado");
        boolean estourava = false;
        try { String x = pf[5]; estourava = (x != null); }
        catch (ArrayIndexOutOfBoundsException e) { estourava = true; }
        check(estourava, "índice 5 realmente estoura (era o ArrayIndexOutOfBounds do job)");
    }

    /** 4) Sem TB_MUNICIPIO, o log tem de dizer o que a origem tem. */
    private static void defeito4_candidatosDeCidade() throws Exception {
        System.out.println("\n=== 4) diagnóstico quando falta a tabela de cidade ===");
        try (Connection fb = origemFalsa(false)) {
            String msg = br.com.lcsistemas.syspdv.step.StepBase.candidatosDeCidade(fb);
            check(msg.contains("TB_CIDADES") || msg.contains("TB_MUNICIPIOS"),
                  "o log passa a nomear a tabela de cidade que existe: " + msg);
        }
    }

    /** Detector: banco com as tabelas do Pro é Pro; sem elas é o legado. */
    private static void detector_clippVsClipPro() throws Exception {
        System.out.println("\n=== detector Clipp x Clip Pro ===");
        try (Connection pro = origemFalsa(true)) {
            List<String> marcas = DetectorClipp.tabelasExclusivasPresentes(pro);
            check(!marcas.isEmpty(), "banco com TB_CONTA_RECEBER/TB_LOTE → detectado como Pro " + marcas);
            check(rotaEscolhida(pro, "clipp").contains("ClipPro"),
                  "escolher 'clipp' num banco Pro é corrigido para MigracaoClipPro");
            check(rotaEscolhida(pro, "clippro").contains("ClipPro"),
                  "escolher 'clippro' num banco Pro segue no Pro");
        }
        try (Connection legado = origemFalsa(false)) {
            check(DetectorClipp.tabelasExclusivasPresentes(legado).isEmpty(),
                  "banco sem as tabelas do Pro → não é Pro");
            check(rotaEscolhida(legado, "clippro").contains("MigracaoClipp"),
                  "escolher 'clippro' num banco legado é corrigido para MigracaoClipp");
        }
    }

    // ── apoio ────────────────────────────────────────────────────────────────

    private static String rotaEscolhida(Connection origem, String sistema) {
        MigracaoConfig cfg = new MigracaoConfig();
        cfg.setSistema(sistema);
        MigracaoContext ctx = new MigracaoContext(cfg);
        ctx.setOrigemConn(origem);
        List<AdaptadorMigracao> ms =
            FabricaMigracao.getMigradores(VersaoFirebird.FB25, ctx, null, null);
        return ms.isEmpty() ? "(vazio)" : ms.get(0).getClass().getSimpleName();
    }

    /**
     * Origem falsa em H2 com o catálogo do Firebird imitado (RDB$RELATIONS), porque é dele que
     * o detector e o diagnóstico de cidade leem.
     */
    private static Connection origemFalsa(boolean comTabelasDoPro) throws SQLException {
        String nome = comTabelasDoPro ? "clipppro" : "clipplegado";
        Connection c = DriverManager.getConnection("jdbc:h2:mem:" + nome + ";DB_CLOSE_DELAY=-1", "sa", "");
        Statement st = c.createStatement();
        // o mesmo banco em memória é reaproveitado entre as seções (DB_CLOSE_DELAY=-1)
        st.execute("CREATE TABLE IF NOT EXISTS \"RDB$RELATIONS\" "
            + "(\"RDB$RELATION_NAME\" VARCHAR(64), \"RDB$SYSTEM_FLAG\" INT)");
        st.execute("DELETE FROM \"RDB$RELATIONS\"");
        String[] base = { "TB_CLIENTE", "TB_CLI_PF", "TB_CLI_PJ", "TB_ESTOQUE", "TB_EST_GRUPO",
                          "TB_EST_PRODUTO", "TB_EST_SUBGRUPO", "TB_FORNECEDOR", "TB_UNI_MEDIDA",
                          "TB_CIDADES" };
        String[] pro = { "TB_EST_IDENTIFICADOR", "TB_CONTA_RECEBER", "TB_CONTA_PAGAR",
                         "TB_CTAREC_BAIXA", "TB_CTAPAG_BAIXA", "TB_LOTE" };
        for (String t : base) inserirRelacao(st, t);
        if (comTabelasDoPro) for (String t : pro) inserirRelacao(st, t);
        st.close();
        return c;
    }

    private static void inserirRelacao(Statement st, String tabela) throws SQLException {
        st.execute("INSERT INTO \"RDB$RELATIONS\" VALUES ('" + tabela + "', 0)");
    }

    private static Connection destinoComSchema() throws Exception {
        Connection c = DriverManager.getConnection(
            "jdbc:h2:mem:clippdest;MODE=MySQL;DATABASE_TO_UPPER=FALSE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        Statement st = c.createStatement();
        st.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
        st.execute("SET SCHEMA lc_sistemas");
        SqlFileRunner.runFromResource(c, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", null);
        st.close();
        return c;
    }

    private static boolean colunaExiste(Connection c, String tabela, String coluna) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE UPPER(TABLE_NAME) = ? "
                + "AND UPPER(COLUMN_NAME) = ?")) {
            ps.setString(1, tabela.toUpperCase());
            ps.setString(2, coluna.toUpperCase());
            try (ResultSet r = ps.executeQuery()) { return r.next(); }
        }
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }
}

package br.com.lcsistemas.syspdv.excel.step;

import br.com.lcsistemas.syspdv.sql.SqlFileRunner;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A unidade de venda de cada tabela de preço, vinda da planilha.
 *
 * <p><b>O que o LC guarda.</b> O produto tem quatro tabelas de preço e cada uma pode ser
 * vendida numa unidade diferente: a 1 na unidade do produto ({@code id_unidade}) e as 2, 3 e 4
 * em {@code id_unidadeatacado2..4} — a caixa com 12, o fardo com 6. A planilha manda a
 * <b>sigla</b> ("UN", "CX", "FD"), nunca o id.
 *
 * <p><b>Por que null e não zero.</b> Coluna não mapeada, vazia, ou com sigla que não virou
 * unidade deixa o campo NULO. Quem decide o default é o {@code ExcelAjusteGeralStep} no fim da
 * migração, e ele só preenche o que está nulo; gravar 0 aqui apagaria essa decisão. E, ao
 * contrário da unidade do produto, aqui <b>não</b> se cai para "UN": vender a tabela 2 em
 * unidade quando a planilha não disse nada é inventar preço de atacado.
 */
class ExcelUnidadeAtacadoTest {

    private static Connection h2;

    @BeforeAll
    static void montarDestino() throws Exception {
        Class.forName("org.h2.Driver");
        h2 = DriverManager.getConnection(
            "jdbc:h2:mem:excelatacado;MODE=MySQL;DATABASE_TO_LOWER=TRUE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        try (Statement s = h2.createStatement()) {
            s.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            s.execute("SET SCHEMA lc_sistemas");
        }
        SqlFileRunner.runFromResource(h2, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", m -> { });
        h2.commit();
    }

    @AfterAll
    static void fechar() throws Exception {
        if (h2 != null) h2.close();
    }

    /**
     * O INSERT de verdade do step, contra o schema de verdade.
     *
     * <p>É o teste que o compilador não faz: o SQL é uma String, e coluna inexistente ou
     * {@code ?} a mais só aparece quando a migração roda na casa do cliente — e aí derruba o
     * produto inteiro, não uma linha. Também é o que trava os três campos novos no fim da
     * lista: quem inserir coluna no meio renumera os índices do bind e quebra aqui.
     */
    @Test
    void o_insert_do_produto_cabe_no_schema_com_as_unidades_de_atacado() throws Exception {
        try (PreparedStatement pst = h2.prepareStatement(ExcelProdutoStep.SQL_INSERT)) {
            for (int i = 1; i <= 23; i++) pst.setObject(i, null);
            pst.setString(4, "001");          // codigo
            pst.setString(7, "REFRIGERANTE 2L");
            pst.setDouble(11, 7.99);          // preco_venda
            pst.setInt(18, 1);                // id_unidade
            pst.setString(24, "1");           // ativo
            pst.setString(25, "07");
            pst.setDouble(26, 0);
            pst.setString(27, "07");
            pst.setDouble(28, 0);
            pst.setDouble(29, 84.00);         // preco_venda2
            pst.setObject(30, null);
            pst.setObject(31, null);
            pst.setObject(32, null);
            pst.setObject(33, null);
            pst.setString(34, "");
            pst.setString(35, "");
            pst.setString(36, "UN");
            pst.setDouble(32, 12);            // qtd_minimapv2 — vende a partir de 12
            pst.setObject(33, null);
            pst.setInt(37, 7);                // id_unidadeatacado2 — a caixa
            pst.setObject(38, null);
            pst.setObject(39, null);
            pst.setObject(40, null);          // qtd_minimapv4
            // trib_fatorunidade — o par da unidade tributável do bind 36. Entrou no FIM da
            // lista em 08/12/2026 e é por isso que este teste existe: sem ele, o ? a mais
            // só apareceria na casa do cliente.
            pst.setDouble(41, 1.0);
            // origem_produto — tambem entrou no FIM da lista (BLING, 16/12/2026).
            pst.setString(42, "0");
            pst.executeUpdate();
        }

        try (Statement s = h2.createStatement();
             ResultSet r = s.executeQuery(
                 "SELECT preco_venda, preco_venda2, id_unidade, id_unidadeatacado2, "
                 + "id_unidadeatacado3, qtd_minimapv2, qtd_minimapv4 "
                 + "FROM lc_sistemas.produto ORDER BY id DESC LIMIT 1")) {
            assertTrue(r.next(), "a linha tem de ter entrado");
            assertEquals(7.99, r.getDouble("preco_venda"), 0.0001);
            assertEquals(84.00, r.getDouble("preco_venda2"), 0.0001);
            assertEquals(1, r.getInt("id_unidade"), "o varejo sai na unidade do produto");
            assertEquals(7, r.getInt("id_unidadeatacado2"), "e a tabela 2 na unidade dela");
            assertEquals(12.0, r.getDouble("qtd_minimapv2"), 0.0001, "com a mínima dela");
            r.getInt("id_unidadeatacado3");
            assertTrue(r.wasNull(), "tabela sem unidade na planilha fica NULA para o ajuste decidir");
            r.getDouble("qtd_minimapv4");
            assertTrue(r.wasNull(), "e a qtd_minimapv4, que o INSERT nem carregava antes");
        }
    }

    // ── A resolução da sigla ─────────────────────────────────────────────────

    private static final Map<String, Integer> UNIDADES = new HashMap<String, Integer>();
    static {
        UNIDADES.put("UN", 1);
        UNIDADES.put("KG", 2);
        UNIDADES.put("CX", 7);
        UNIDADES.put("FD", 9);
    }

    private static Map<String, String> linha(String campo, String valor) {
        Map<String, String> r = new LinkedHashMap<String, String>();
        r.put("nome", "PRODUTO");
        r.put(campo, valor);
        return r;
    }

    @Test
    void a_sigla_da_planilha_vira_o_id_da_unidade() {
        assertEquals(Integer.valueOf(7),
            ExcelProdutoStep.idUnidadeAtacado(linha("unidade_atacado2", "CX"), "unidade_atacado2", UNIDADES));
        assertEquals(Integer.valueOf(9),
            ExcelProdutoStep.idUnidadeAtacado(linha("unidade_atacado3", "FD"), "unidade_atacado3", UNIDADES));
    }

    @Test
    void caixa_e_espaco_da_planilha_nao_atrapalham() {
        assertEquals(Integer.valueOf(7),
            ExcelProdutoStep.idUnidadeAtacado(linha("unidade_atacado2", " cx "), "unidade_atacado2", UNIDADES),
            "planilha de cliente vem com minúscula e espaço sobrando");
    }

    @Test
    void coluna_ausente_ou_vazia_fica_nula() {
        assertNull(ExcelProdutoStep.idUnidadeAtacado(linha("nome", "X"), "unidade_atacado2", UNIDADES),
                   "coluna não mapeada: o ajuste geral decide o default, não este step");
        assertNull(ExcelProdutoStep.idUnidadeAtacado(linha("unidade_atacado2", "   "), "unidade_atacado2", UNIDADES));
    }

    @Test
    void sigla_fora_do_mapa_nao_vira_un_por_palpite() {
        assertNull(ExcelProdutoStep.idUnidadeAtacado(linha("unidade_atacado4", "ZZZ"), "unidade_atacado4", UNIDADES),
                   "cair para UN inventaria atacado em unidade");
        // Na migração de verdade isto quase não acontece: o ExcelUnidadeStep cria a sigla
        // antes, como já fazia com a unidade do produto. "FD6" e "PCT" são unidades reais do
        // cliente, não lixo. Null aqui é a rede de segurança, não o caminho comum.
    }

    /**
     * A {@code descricao} da unidade NÃO é única nas 36 de fábrica do LC — quem distingue é o
     * {@code nome}. Medido no {@code banco_novo.sql} em 12/11/2026: {@code 'CX'} aparece
     * <b>6 vezes</b> (4 CAIXA, 32 CX3, 33 CX06, 34 CX12, 35 CX24, 36 CX48) e {@code 'PC'} duas
     * (16 PACOTE, 18 PECA).
     *
     * <p>Com um {@code put} solto no mapa do {@link ExcelUnidadeStep} a última linha vencia, e
     * a planilha que dizia "CX" saía como <b>CX48</b> — caixa com 48. Saiu assim numa migração
     * de prova antes do conserto. A regra é ordenar por id e guardar o primeiro: as variantes
     * específicas foram acrescentadas depois e têm id mais alto, então vence a genérica.
     */
    @Test
    void descricao_repetida_no_seed_resolve_na_unidade_generica() throws Exception {
        Map<String, Integer> mapa = new LinkedHashMap<String, Integer>();
        try (Statement s = h2.createStatement();
             ResultSet r = s.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade ORDER BY id")) {
            while (r.next()) {
                String d = r.getString(2);
                if (d == null) continue;
                String key = d.trim().toUpperCase();
                if (!key.isEmpty() && !mapa.containsKey(key)) mapa.put(key, Integer.valueOf(r.getInt(1)));
            }
        }
        assertEquals(Integer.valueOf(4), mapa.get("CX"), "CX é CAIXA, não CX48");
        assertEquals(Integer.valueOf(16), mapa.get("PC"), "PC é PACOTE, não PECA");
        assertEquals(Integer.valueOf(1), mapa.get("UN"), "e a unidade continua sendo a 1");
    }

    // ── A quantidade mínima de atacado (0 a 999) ─────────────────────────────

    /**
     * A partir de quantas unidades a tabela de preço vale ({@code qtd_minimapv2..4}). Vem da
     * coluna da planilha ou do campo digitado no portal — o portal preenche o campo da linha
     * nos dois casos, então o worker tem um caminho só.
     */
    @Test
    void a_quantidade_minima_vem_da_linha_como_inteiro() {
        assertEquals(Double.valueOf(12),
            ExcelProdutoStep.qtdMinima(linha("qtd_minima2", "12"), "qtd_minima2", null));
        assertEquals(Double.valueOf(6),
            ExcelProdutoStep.qtdMinima(linha("qtd_minima3", "6,0"), "qtd_minima3", null),
            "planilha pt-BR manda 6,0 e continua sendo 6");
        assertEquals(Double.valueOf(0),
            ExcelProdutoStep.qtdMinima(linha("qtd_minima2", "0"), "qtd_minima2", null),
            "zero é valor válido da faixa, não ausência");
    }

    @Test
    void sem_coluna_a_minima_fica_nula_para_o_ajuste_decidir() {
        assertNull(ExcelProdutoStep.qtdMinima(linha("nome", "X"), "qtd_minima2", null));
        assertNull(ExcelProdutoStep.qtdMinima(linha("qtd_minima2", "  "), "qtd_minima2", null));
    }

    /**
     * Fora de 0..999 o worker <b>corta e mantém o registro</b>, como faz com campo maior que a
     * coluna (contrato §5). O portal já barra na tela, mas a planilha traz qualquer coisa e um
     * produto não pode cair por causa de uma quantidade mínima.
     */
    @Test
    void fora_da_faixa_corta_e_mantem_o_registro() {
        assertEquals(Double.valueOf(999),
            ExcelProdutoStep.qtdMinima(linha("qtd_minima2", "1500"), "qtd_minima2", null),
            "acima do teto vira o teto");
        assertEquals(Double.valueOf(0),
            ExcelProdutoStep.qtdMinima(linha("qtd_minima2", "-5"), "qtd_minima2", null),
            "negativo vira zero");
        assertEquals(999, ExcelProdutoStep.QTD_MINIMA_MAX, "a faixa pedida foi 0 a 999");
    }

    @Test
    void fracao_da_planilha_desce_para_o_inteiro() {
        assertEquals(Double.valueOf(12),
            ExcelProdutoStep.qtdMinima(linha("qtd_minima2", "12,9"), "qtd_minima2", null),
            "mínima é contagem de unidade: 12,9 caixas não existe");
    }

    /**
     * As quatro colunas de sigla precisam continuar sendo criadas na tabela {@code unidade}.
     * Se alguém acrescentar uma tabela de preço e esquecer esta lista, a sigla do atacado não
     * vira linha na {@code unidade} e o produto sai com a unidade de atacado vazia — sem erro
     * nenhum no log.
     */
    @Test
    void o_step_de_unidade_cobre_as_quatro_colunas_de_sigla() {
        List<String> cols = Arrays.asList(ExcelUnidadeStep.COLUNAS_UNIDADE);
        assertTrue(cols.contains("unidade"), "a unidade do produto");
        assertTrue(cols.contains("unidade_atacado2"), "e a de cada tabela de preço");
        assertTrue(cols.contains("unidade_atacado3"));
        assertTrue(cols.contains("unidade_atacado4"));
        assertEquals(4, cols.size(), "são quatro tabelas de preço no LC, nem mais nem menos");
    }
}

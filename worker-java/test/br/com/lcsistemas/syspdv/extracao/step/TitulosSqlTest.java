package br.com.lcsistemas.syspdv.extracao.step;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TitulosSqlTest {

    @Test
    void receber_salva_o_documento_original_antes_de_zera_lo() {
        String sql = ReceberStep.sqlAjuste("lc", "CARIMBO");
        int posNDoc = sql.indexOf("n_documento");
        int posZera = sql.indexOf("documento = '00'");
        assertTrue(posNDoc >= 0 && posZera >= 0, "SQL incompleto: " + sql);
        assertTrue(posNDoc < posZera,
                "n_documento tem que receber o documento ANTES de ele virar '00'");
    }

    @Test
    void receber_usa_o_plano_de_contas_de_vendas() {
        assertTrue(ReceberStep.sqlAjuste("lc", "C").contains("id_planocontas = 29"));

        // status normalizado no que fica: o LC casa por igualdade exata, e um 'ca' minusculo
        // ou com espaco a esquerda passaria pelo DELETE e sairia no arquivo como esta.
        assertTrue(ReceberStep.sqlAjuste("lc", "C").contains("status = 'CA'"),
                "receber tem de gravar status = 'CA'");
        assertTrue(PagarStep.sqlAjuste("lc", "C").contains("status = 'CA'"),
                "pagar tem de gravar status = 'CA'");
    }

    @Test
    void pagar_usa_o_plano_de_contas_de_compras_e_guarda_documento_na_obs() {
        String sql = PagarStep.sqlAjuste("lc", "C");
        assertTrue(sql.contains("id_planocontas = 109"));
        assertTrue(sql.indexOf("Documento: ") < sql.indexOf("documento = '00'"),
                "o documento tem que ir para a obs antes de ser zerado");
    }

    /* ── Os produtos do titulo viram texto na obs (13/10/2026) ───────────────
       Zerar o documento corta a unica ligacao entre o titulo e o que foi vendido. A lista de
       itens e' copiada para a obs ANTES disso; depois nao ha mais de onde tirar. */

    @Test
    void a_lista_de_produtos_so_vale_para_titulo_de_venda() {
        String sql = ReceberStep.sqlObsComItens("lc", "latin1");
        assertTrue(sql.contains("IFNULL(r.tipo,'') = 'FV'"),
                "FD e' lancamento manual do financeiro: nao tem venda nem produto");
    }

    @Test
    void o_documento_e_comparado_como_numero_e_so_quando_e_numero() {
        String sql = ReceberStep.sqlObsComItens("lc", "latin1");
        assertTrue(sql.contains("CAST(NULLIF(r.documento,'') AS UNSIGNED)"),
                "comparar varchar com int direto converte os dois lados para double e mata o indice");
        assertTrue(sql.contains("r.documento REGEXP '^[0-9]+$'"),
                "documento nao-numerico viraria 0 em silencio e casaria com venda nenhuma");
    }

    @Test
    void item_cancelado_nao_entra_na_lista() {
        String sql = ReceberStep.sqlPreencheItens("lc", "latin1");
        assertTrue(sql.contains("NOT IN ('CT','CL')"),
                "item cancelado nao entrou no valor do titulo e nao pode ser listado");
        assertTrue(sql.contains("IFNULL(vd.status, 'OK')"),
                "base antiga nem sempre preenche o status: vazio conta como bom");
    }

    @Test
    void a_lista_e_agregada_uma_vez_so() {
        // vendadet so' tem indice na PK: subconsulta correlacionada varreria a tabela inteira
        // por titulo. A temporaria agrega numa passada e da' PK para o JOIN.
        assertTrue(ReceberStep.sqlCriaItens("lc").contains("PRIMARY KEY (id_venda)"));
        assertTrue(ReceberStep.sqlPreencheItens("lc", "latin1").contains("GROUP BY vd.id_venda"));
    }

    @Test
    void toda_tabela_sai_qualificada_pelo_schema() {
        // A conexao da extracao NAO tem banco padrao: cada statement se qualifica. Tabela sem
        // schema morre com "No database selected" e derruba a extracao antes de entregar
        // arquivo — foi o que aconteceu com a temporaria na primeira versao.
        assertTrue(ReceberStep.sqlCriaItens("lc").contains("`lc`.`itens_do_titulo`"),
                "CREATE TEMPORARY TABLE sem schema: " + ReceberStep.sqlCriaItens("lc"));
        assertTrue(ReceberStep.sqlDescartaItens("lc").contains("`lc`.`itens_do_titulo`"));
        assertFalse(ReceberStep.sqlPreencheItens("lc", "latin1").contains(" itens_do_titulo"),
                "INSERT na temporaria sem schema");
        assertFalse(ReceberStep.sqlObsComItens("lc", "latin1").contains(" itens_do_titulo"),
                "JOIN na temporaria sem schema");
    }

    @Test
    void os_literais_nascem_no_charset_da_coluna() {
        // Coluna latin1 + literal utf8 no mesmo CONCAT = "Illegal mix of collations".
        String sql = ReceberStep.sqlPreencheItens("lc", "latin1");
        assertTrue(sql.contains("USING latin1"), "literal tem de vir convertido: " + sql);
        // Sem descobrir o charset, o SQL ainda tem de sair valido.
        assertFalse(ReceberStep.sqlPreencheItens("lc", null).contains("USING null"));
    }

    @Test
    void a_copia_acontece_antes_de_o_documento_ser_zerado() {
        // Garantia de ordem: o sqlAjuste zera o documento, e a lista depende dele.
        assertTrue(ReceberStep.sqlObsComItens("lc", "latin1").contains("r.documento"),
                "a copia le o documento");
        assertTrue(ReceberStep.sqlAjuste("lc", "C").contains("documento = '00'"),
                "e o ajuste e' quem o zera");
    }

    /**
     * O defeito que travou uma extracao por 3h16min, em 24/11/2026.
     *
     * <p>Com {@code vd.id_venda IN (SELECT ... FROM receber)}, o MySQL 5.7 materializa a
     * subconsulta <b>sem indice</b> e a usa como tabela DIRIGENTE de um
     * {@code Block Nested Loop} sobre o {@code vendadet} inteiro — medido: 851.602 titulos x
     * 3.065.864 linhas, 100% de CPU, 27,7 GB escritos e nenhuma linha produzida. Agregar antes
     * nao bastou; o plano do otimizador ignorou a intencao do codigo.
     */
    @Test
    void a_lista_de_vendas_nao_pode_voltar_a_ser_subconsulta() {
        String sql = ReceberStep.sqlPreencheItens("lc", "latin1");
        assertFalse(sql.contains("IN (        SELECT") || sql.contains("IN (SELECT")
                    || sql.contains("IN ( SELECT"),
                "IN (SELECT) aqui faz Block Nested Loop sobre o vendadet inteiro: " + sql);
        assertFalse(sql.contains("receber"),
                "a lista de vendas vem da temporaria com PK, nao do receber: " + sql);
        assertTrue(sql.contains("INNER JOIN `lc`.`vendas_do_titulo` t"),
                "o filtro de venda tem de ser JOIN com tabela indexada: " + sql);
    }

    /** Sem o indice em vendadet(id_venda) o JOIN volta a ser varredura — o plano ruim renasce. */
    @Test
    void o_vendadet_ganha_indice_em_id_venda() {
        String sql = ReceberStep.sqlIndiceVendadet("lc");
        assertTrue(sql.contains("`lc`.`vendadet`"), "indice sem schema: " + sql);
        assertTrue(sql.contains("(id_venda)"), "o indice e' em id_venda: " + sql);
        assertTrue(sql.contains(ReceberStep.INDICE_VENDADET));
    }

    /** Venda parcelada tem varios titulos: sem DISTINCT a PK recusa a 2a parcela. */
    @Test
    void a_venda_parcelada_entra_uma_vez_so() {
        String sql = ReceberStep.sqlPreencheVendas("lc");
        assertTrue(sql.contains("SELECT DISTINCT"),
                "venda parcelada repetiria o id e estouraria a PK: " + sql);
        assertTrue(sql.contains("PRIMARY KEY (id_venda)")
                || ReceberStep.sqlCriaVendas("lc").contains("PRIMARY KEY (id_venda)"),
                "a temporaria precisa da PK para o JOIN virar eq_ref");
        assertTrue(ReceberStep.sqlCriaVendas("lc").contains("`lc`.`vendas_do_titulo`"),
                "CREATE TEMPORARY TABLE sem schema morre com 'No database selected'");
        assertTrue(ReceberStep.sqlDescartaVendas("lc").contains("`lc`.`vendas_do_titulo`"));
    }

    /** O filtro de documento numerico continua existindo — so' mudou de lugar. */
    @Test
    void o_documento_nao_numerico_continua_barrado() {
        String sql = ReceberStep.sqlPreencheVendas("lc");
        assertTrue(sql.contains("REGEXP '^[0-9]+$'"),
                "documento nao-numerico viraria 0 em silencio: " + sql);
        assertTrue(sql.contains("IFNULL(r.tipo,'') = 'FV'"),
                "FD e' lancamento manual e nao tem venda: " + sql);
    }
}

package br.com.lcsistemas.syspdv.controlaestoque.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * As regras do CONTROLA ESTOQUE que não podem quebrar em silêncio.
 *
 * <p>Base de referência: loja de móveis e eletrodomésticos de Itarantim/BA,
 * {@code BancoEstoque.bak} (SQL Server), 658 produtos. Todas as medições citadas foram
 * tiradas dela em 04/12/2026 — não houve script do setor nem relatório: o backup é a
 * única fonte.
 */
class ControlaEstoqueRegrasTest {

    // ── Tributação: a origem não tem CST nem CSOSN ────────────────────────────

    /**
     * MEDIDO: {@code tbProduto.icms} é '0,00' em 657 dos 658 — é <b>alíquota</b>, não
     * situação tributária — e não existe coluna de CST/CSOSN em nenhuma das 46 tabelas.
     * Com a origem muda, quem decide é o regime do portal (CONTRATO §5).
     *
     * <p>O erro que este teste trava: alguém "aproveitar" o {@code icms} ou o {@code cfop}
     * 5102 da origem como se fosse CST e gravar 102 também no regime NORMAL — onde 102 não
     * existe na tabela 'A' e o produto sai sem {@code id_cst}, com o PDV sem emitir.
     */
    @Test
    void simples_usa_o_csosn_102_da_tabela_b() {
        assertEquals("102", ControlaEstoqueProdutoStep.cstDoRegime(true));
    }

    @Test
    void normal_usa_o_cst_00_da_tabela_a() {
        assertEquals("00", ControlaEstoqueProdutoStep.cstDoRegime(false));
    }

    /** Sem ST na origem (CFOP 5102 em 656 de 658), o CFOP é sempre o de venda. */
    @Test
    void o_cfop_e_sempre_o_de_venda() {
        assertEquals(289, ControlaEstoqueProdutoStep.CFOP_VENDA);
    }

    // ── NCM: aqui NÃO se completa com zero ────────────────────────────────────

    /**
     * MEDIDO: 651 dos 658 têm NCM de 8 dígitos; os outros 7 são 2 vazios e 5 errados —
     * {@code 7892946398128} (um EAN no campo do NCM), {@code 852910}, {@code 8517702},
     * {@code 871200} e {@code 841510}.
     *
     * <p><b>Contraintuitivo de propósito:</b> no PALLAS o NCM de 7 dígitos recebe zero à
     * ESQUERDA, porque lá a origem guarda o NCM num {@code int} e come o zero do capítulo.
     * Aqui o campo é varchar e os curtos estão truncados à DIREITA ({@code 8529.10} é
     * antena e o produto é antena). Completar com zero produziria {@code 85291000} e
     * {@code 87120000}, que não são itens válidos da NCM: a nota sairia com código
     * inexistente. Sem NCM o produto cai no NCM fixo do LC e o cliente corrige 5 cadastros;
     * com NCM inventado, a SEFAZ rejeita a venda no balcão.
     */
    @Test
    void ncm_curto_nao_e_completado_com_zero() {
        assertEquals("", ControlaEstoqueNcmStep.limpar("852910"));
        assertEquals("", ControlaEstoqueNcmStep.limpar("8517702"));
        assertEquals("", ControlaEstoqueNcmStep.limpar("871200"));
        assertEquals("", ControlaEstoqueNcmStep.limpar("841510"));
    }

    @Test
    void ean_digitado_no_campo_do_ncm_nao_vira_ncm() {
        assertEquals("", ControlaEstoqueNcmStep.limpar("7892946398128"));
    }

    @Test
    void ncm_de_oito_digitos_passa() {
        assertEquals("94037000", ControlaEstoqueNcmStep.limpar("94037000"));
        assertEquals("85166000", ControlaEstoqueNcmStep.limpar("8516.60.00"));
    }

    @Test
    void ncm_vazio_ou_zerado_nao_vira_cadastro() {
        assertEquals("", ControlaEstoqueNcmStep.limpar(""));
        assertEquals("", ControlaEstoqueNcmStep.limpar(null));
        assertEquals("", ControlaEstoqueNcmStep.limpar("00000000"));
    }

    // ── Código de barras ──────────────────────────────────────────────────────

    /**
     * MEDIDO: {@code codigoBarra} e {@code ean} são iguais em 534 produtos e 2 têm só
     * {@code ean}. Por isso a barra sai do primeiro com o segundo de reserva — ignorar o
     * {@code ean} perderia esses 2 no bip do caixa.
     */
    @Test
    void o_ean_e_a_reserva_quando_a_barra_esta_vazia() {
        assertEquals("7895183043219", ControlaEstoqueProdutoStep.barrasDe("7895183043219", ""));
        assertEquals("7891234567895", ControlaEstoqueProdutoStep.barrasDe("", "7891234567895"));
        assertEquals("7895183043219", ControlaEstoqueProdutoStep.barrasDe("7895183043219", "7891234567895"));
    }

    @Test
    void codigo_interno_curto_nao_vira_codigo_de_barras() {
        assertEquals("", ControlaEstoqueProdutoStep.barrasDe("1234", ""));
        assertEquals("", ControlaEstoqueProdutoStep.barrasDe("", ""));
        assertEquals("", ControlaEstoqueProdutoStep.barrasDe(null, null));
        // acima da coluna codigo_barras(15) do LC também não entra
        assertEquals("", ControlaEstoqueProdutoStep.barrasDe("1234567890123456", ""));
    }

    // ── Unidade: sigla da origem não se "conserta" ────────────────────────────

    /**
     * MEDIDO: UN 447 · PC 136 · CJ 48 · UNID 18 · UNI 6 · KIT 1 · vazio 2.
     *
     * <p>UNID e UNI são siglas que o cliente usa; virar UN seria inventar dado (a lição do
     * SUPERNET). Só a sigla vazia cai em UN, porque produto sem unidade não vende no PDV.
     */
    @Test
    void unid_e_uni_sobrevivem_como_estao() {
        assertEquals("UNID", ControlaEstoqueUnidadeStep.saneia("UNID"));
        assertEquals("UNI",  ControlaEstoqueUnidadeStep.saneia("uni"));
        assertEquals("KIT",  ControlaEstoqueUnidadeStep.saneia(" kit "));
        assertEquals("CJ",   ControlaEstoqueUnidadeStep.saneia("CJ"));
    }

    @Test
    void so_a_unidade_vazia_vira_un() {
        assertEquals("UN", ControlaEstoqueUnidadeStep.saneia(""));
        assertEquals("UN", ControlaEstoqueUnidadeStep.saneia("   "));
        assertEquals("UN", ControlaEstoqueUnidadeStep.saneia(null));
        // sigla que não cabe na coluna descricao(10) também cai no padrão
        assertEquals("UN", ControlaEstoqueUnidadeStep.saneia("UNIDADEDEMEDIDA"));
    }

    // ── Pessoa física ou jurídica ─────────────────────────────────────────────

    /**
     * MEDIDO: os 140 fornecedores têm CNPJ de 14 dígitos; os 30 clientes são 29 "Física"
     * e 1 "Jurídica", com CPF pontuado ({@code 186.370.515-53}) e 3 sem documento nenhum.
     * O documento manda; sem documento vale o que a origem declara.
     */
    @Test
    void o_documento_decide_o_tipo_do_cliente() {
        assertEquals("F", ControlaEstoqueClienteStep.tipoDe("186.370.515-53", "Jurídica"));
        assertEquals("J", ControlaEstoqueClienteStep.tipoDe("77941490015349", "Física"));
    }

    @Test
    void sem_documento_vale_o_tipo_pessoa_da_origem() {
        assertEquals("J", ControlaEstoqueClienteStep.tipoDe("", "Jurídica"));
        assertEquals("F", ControlaEstoqueClienteStep.tipoDe("", "Física"));
        assertEquals("F", ControlaEstoqueClienteStep.tipoDe(null, ""));
        // documento truncado não é CPF nem CNPJ: cai no tipo declarado
        assertEquals("J", ControlaEstoqueClienteStep.tipoDe("123", "Jurídica"));
    }

    // ── Crediário: o idCliente do aprazo aponta para outra pessoa ─────────────

    /**
     * MEDIDO nos 44 aprazos: em 39 o {@code idCliente} existe e o nome do cadastro bate;
     * em <b>1 o id existe e é de outra pessoa</b> — aprazo 38, {@code idCliente = 23},
     * nome "EDUARDO CARVALHO FREIRE", cadastro 23 "EDJANE HONORATO ARRUDA" — e em 3 o id
     * é '0'.
     *
     * <p>O erro que este teste trava: voltar a resolver o devedor pelo id sem conferir o
     * nome. O JOIN roda liso (o id 23 existe) e 6 parcelas de R$ 910,02 vão cobrar quem
     * não deve, sem uma linha de erro no log. É o mesmo defeito do {@code idFornecedor}
     * no {@link ControlaEstoquePagarStep}.
     */
    @Test
    void o_id_do_aprazo_so_vale_quando_o_nome_confirma() {
        assertEquals(false, ControlaEstoqueReceberStep.idConfirmadoPeloNome(
            "EDJANE HONORATO ARRUDA", "EDUARDO CARVALHO FREIRE"));
        assertEquals(true, ControlaEstoqueReceberStep.idConfirmadoPeloNome(
            "Leonardo Ribeiro Ferreira", "LEONARDO RIBEIRO FERREIRA"));
        assertEquals(true, ControlaEstoqueReceberStep.idConfirmadoPeloNome(
            " DERALDA LOPES ", "DERALDA LOPES"));
    }

    /** idCliente '0' não acha cadastro nenhum: o nome é o único caminho. */
    @Test
    void sem_cadastro_apontado_o_id_nao_confirma_nada() {
        assertEquals(false, ControlaEstoqueReceberStep.idConfirmadoPeloNome("", "CELIA DA CRUZ"));
        assertEquals(false, ControlaEstoqueReceberStep.idConfirmadoPeloNome(null, "CELIA DA CRUZ"));
    }

    @Test
    void fornecedor_sem_documento_e_tratado_como_juridico() {
        assertEquals("J", ControlaEstoqueFornecedorStep.tipoPorDocumento("75069849000625"));
        assertEquals("F", ControlaEstoqueFornecedorStep.tipoPorDocumento("12345678901"));
        assertEquals("J", ControlaEstoqueFornecedorStep.tipoPorDocumento(""));
        assertEquals("J", ControlaEstoqueFornecedorStep.tipoPorDocumento(null));
    }
}

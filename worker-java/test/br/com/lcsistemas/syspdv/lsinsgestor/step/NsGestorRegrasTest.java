package br.com.lcsistemas.syspdv.lsinsgestor.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras dos steps do LSI NS GESTOR que não dependem de banco.
 *
 * <p>Números da base de referência (out/2026, Firebird ODS 11, .FDB de 72,6 MB): 593
 * tabelas, 116 produtos, 340 clientes, 17 fornecedores, e no financeiro <b>369 parcelas a
 * receber (R$ 226.165,84)</b> e <b>80 a pagar (R$ 422.435,92)</b> em aberto.
 */
class NsGestorRegrasTest {

    @Test
    void o_titulo_aponta_direto_para_o_cadastro_e_nunca_para_a_ponte() {
        // ID_PESSOA e' o CLIENTE.ID no tipo R e o FORNECEDOR.ID no tipo P. Quem diz isso sao
        // as views do proprio sistema (VW_LST_CONTAS_RECEBER faz INNER JOIN CLIENTE ON
        // CL.ID = C.ID_PESSOA; a de pagar faz o mesmo com FORNECEDOR) e a nota fiscal, que
        // confirma o cliente em 65 de 65 titulos abertos da base Firebird e em 11.330 de
        // 11.341 da SQL Server — e a ponte, em ZERO.
        //
        // A primeira versao deste pacote usou IDCLIENTEFORNECEDOR como ponte e pendurou os
        // titulos nas pessoas erradas. Esta trava existe para isso nao voltar.
        String receber = NsGestorPessoas.sqlContasAbertas(NsGestorPessoas.TIPO_RECEBER);
        String pagar   = NsGestorPessoas.sqlContasAbertas(NsGestorPessoas.TIPO_PAGAR);

        assertFalse(receber.toUpperCase().contains("IDCLIENTEFORNECEDOR"));
        assertFalse(pagar.toUpperCase().contains("IDCLIENTEFORNECEDOR"));
        assertTrue(receber.contains("p.TIPO = 'R'"));
        assertTrue(pagar.contains("p.TIPO = 'P'"));
        // O ID_PESSOA tem de vir na projecao: e' ele que acha o cadastro.
        assertTrue(receber.contains("p.ID_PESSOA"));
        assertTrue(pagar.contains("p.ID_PESSOA"));
    }

    @Test
    void o_registro_de_sistema_nao_e_cadastro_e_a_comparacao_e_de_nome_inteiro() {
        // O balcao desta base e' o cliente 1 "CLIENTE CONSUMIDOR" e o fornecedor 1 e'
        // "FORNECEDOR PADRAO" (fantasia "EMPRESA PADRAO"). Nenhum dos dois e' pessoa.
        assertTrue(NsGestorUtil.ehRegistroDeSistema("CLIENTE CONSUMIDOR", ""));
        assertTrue(NsGestorUtil.ehRegistroDeSistema("FORNECEDOR PADRAO", "EMPRESA PADRAO"));
        assertTrue(NsGestorUtil.ehRegistroDeSistema("", "PADRAO"));
        // Nome de gente que contem a palavra nao pode cair junto.
        assertFalse(NsGestorUtil.ehRegistroDeSistema("GILSON MONTEIRO CARNEIRO", ""));
        assertFalse(NsGestorUtil.ehRegistroDeSistema("PADARIA CONSUMIDOR LTDA", ""));
        assertFalse(NsGestorUtil.ehRegistroDeSistema("MATEUS SUPERMERCADOS S.A.", ""));
    }

    @Test
    void o_documento_so_entra_com_tamanho_de_cpf_ou_cnpj() {
        assertEquals("12345678901", NsGestorUtil.documento("123.456.789-01"));
        assertEquals("12345678000199", NsGestorUtil.documento("12.345.678/0001-99"));
        // O balcao desta base vem com 14 zeros.
        assertEquals("", NsGestorUtil.documento("00000000000000"));
        assertEquals("", NsGestorUtil.documento("123456789"));
        assertEquals("", NsGestorUtil.documento(""));
        assertEquals("", NsGestorUtil.documento(null));
    }

    @Test
    void o_ibge_so_vale_com_sete_digitos() {
        // Das 18 linhas de CIDADE, 14 tem 7 digitos, 3 estao vazias e MANACAPURU tem 8
        // (13026013), que nao e' codigo de IBGE nenhum. Chutar um de 7 inventaria
        // municipio: essas caem na cidade padrao do portal.
        assertEquals(Integer.valueOf(1302603), NsGestorUtil.ibge("1302603"));
        assertNull(NsGestorUtil.ibge("13026013"));
        assertNull(NsGestorUtil.ibge(""));
        assertNull(NsGestorUtil.ibge(null));
        assertNull(NsGestorUtil.ibge("0000000"));
    }

    @Test
    void a_tributacao_sai_do_regime_porque_a_origem_nao_tem_cst() {
        // CST e CSOSN sao CHAR(4) com o valor '0' em 34 produtos e NULL em 82, e as
        // tabelas LEI_FISCAL_CST e CSTICMS_PRODUTO estao vazias. O substring(csosn,2,3) do
        // script do setor devolve espaco — por isso o produto sai sem CST na migracao
        // feita a' mao.
        assertEquals("102", NsGestorUtil.codigoTributario(true));
        assertEquals("00",  NsGestorUtil.codigoTributario(false));
        // Nenhum dos dois e' substituicao: o CFOP fica 289 nos dois regimes.
        assertFalse(NsGestorUtil.ehSubstituicao(NsGestorUtil.codigoTributario(true)));
        assertFalse(NsGestorUtil.ehSubstituicao(NsGestorUtil.codigoTributario(false)));
        assertTrue(NsGestorUtil.ehSubstituicao("500"));
        assertTrue(NsGestorUtil.ehSubstituicao("60"));
    }

    @Test
    void o_codigo_de_barras_que_nao_cabe_entra_vazio() {
        // Os 107 GTINs da base tem 13 ou 14 digitos e cabem; a trava e' para a proxima base.
        assertEquals("7891129551435", NsGestorUtil.codigoBarras("7891129551435"));
        assertEquals("78911295514351", NsGestorUtil.codigoBarras("78911295514351"));
        assertEquals("", NsGestorUtil.codigoBarras("7891129551435123"));
        assertEquals("", NsGestorUtil.codigoBarras(""));
        assertEquals("", NsGestorUtil.codigoBarras(null));
    }

    @Test
    void a_parcela_sai_no_formato_do_lc() {
        assertEquals("1/1", NsGestorReceberStep.parcela("1", Integer.valueOf(1)));
        assertEquals("3/10", NsGestorReceberStep.parcela("3", Integer.valueOf(10)));
        // Total menor que a parcela nao faz sentido: vale a propria parcela.
        assertEquals("4/4", NsGestorReceberStep.parcela("4", Integer.valueOf(2)));
        assertEquals("1/1", NsGestorReceberStep.parcela("", null));
        assertEquals("1/1", NsGestorReceberStep.parcela(null, Integer.valueOf(5)));
        assertEquals("1/1", NsGestorReceberStep.parcela("0", Integer.valueOf(3)));
    }

    @Test
    void o_telefone_nao_vai_para_a_observacao() {
        // O script do setor monta a obs com FONE-1, FONE-2, FAX, CELULAR e CONTATO e deixa
        // as colunas proprias vazias. Aqui a obs leva so' o que nao tem coluna no destino.
        String obs = NsGestorPessoas.observacao("FALAR COM JOAO", "SALA 2");
        assertEquals("CONTATO: FALAR COM JOAO | COMPL: SALA 2", obs);
        assertFalse(obs.contains("FONE"));
        assertEquals("", NsGestorPessoas.observacao("", ""));
        assertEquals("CONTATO: FALAR COM JOAO", NsGestorPessoas.observacao("FALAR COM JOAO", ""));
    }

    @Test
    void o_filtro_de_titulo_aberto_usa_data_e_situacao() {
        // SITUACAO_PARCELA: 1 EM ABERTO, 2 PAGO, 3 CANCELADO, 4 RENEGOCIADO. O status mora
        // no detalhe, nao na parcela (la' a coluna existe e e' NULL nas 349 linhas).
        String filtro = NsGestorPessoas.filtroAberto("d");
        assertTrue(filtro.contains("d.DATA_PAGAMENTO IS NULL"));
        assertTrue(filtro.contains("d.ID_SITUACAO_PARCELA IN (1, 4)"));
    }

    @Test
    void telefone_so_de_zeros_nao_e_telefone() {
        // limparTelefone tira o que nao e' digito, e zero e' digito: o '0000000000' de um
        // cadastro da base SQL Server ia inteiro para o campo de telefone do LC.
        assertEquals("", NsGestorUtil.telefone("0000000000"));
        assertEquals("", NsGestorUtil.telefone("00"));
        assertEquals("", NsGestorUtil.telefone(""));
        assertEquals("", NsGestorUtil.telefone(null));
        assertEquals("9881127278", NsGestorUtil.telefone("9881127278"));
        assertEquals("4007 2565", NsGestorUtil.telefone("4007 2565"));
    }

    @Test
    void o_valor_nao_estoura_o_double_12_4_do_destino() {
        assertEquals(272165.21, NsGestorUtil.clamp(272165.21), 0.0001);
        assertEquals(99999999.9999, NsGestorUtil.clamp(1e12), 0.0001);
        assertEquals(0.0, NsGestorUtil.clamp(Double.NaN), 0.0001);
    }
}

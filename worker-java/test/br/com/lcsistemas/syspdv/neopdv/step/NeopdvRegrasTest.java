package br.com.lcsistemas.syspdv.neopdv.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do NEOPDV que não dependem de banco.
 *
 * <p>Os números e exemplos vêm do banco do cliente (mar/2023): 833 produtos, 1.360 códigos de
 * barras em 737 deles, 51 departamentos, 70 fornecedores, 4 clientes e 393 linhas de
 * FLUXOCAIXA.
 */
class NeopdvRegrasTest {

    /** A grade 3 do banco de referência — "TEMPEROS", com o nome de cada posição. */
    private static String[] gradeTemperos() {
        String[] g = new String[NeoProdutoStep.GRADE_POSICOES];
        g[0] = "BAIANO"; g[1] = "BICARBONAT"; g[2] = "OREGANO"; g[3] = "COLORAU";
        g[4] = "LOURO";  g[5] = "CRAVO";
        return g;
    }

    @Test
    void o_codigo_de_barras_com_posicao_de_grade_vira_variacao_no_nome() {
        // O produto 642 tem 10 codigos de barras, um por tempero.
        assertEquals("TEMPEROS - OREGANO", NeoProdutoStep.nomeComVariacao(
            "TEMPEROS", gradeTemperos(),
            new NeoProdutoStep.Variacao("7897878499189", 3, 0), null));
        assertEquals("TEMPEROS - COLORAU", NeoProdutoStep.nomeComVariacao(
            "TEMPEROS", gradeTemperos(),
            new NeoProdutoStep.Variacao("7897878499141", 4, 0), null));
    }

    @Test
    void codigo_de_barras_sem_grade_mantem_o_nome_do_produto() {
        // O caso de quase todo o banco: varios codigos de barras do MESMO item (o produto 314
        // tem 22 codigos do mesmo suco). Repetir o nome e' o esperado.
        assertEquals("SUCO TANG SABORES 25 G", NeoProdutoStep.nomeComVariacao(
            "SUCO TANG SABORES 25 G", null,
            new NeoProdutoStep.Variacao("7622300861148", 0, 0), null));
        // Produto com grade, mas o codigo nao aponta posicao nenhuma.
        assertEquals("TEMPEROS", NeoProdutoStep.nomeComVariacao(
            "TEMPEROS", gradeTemperos(),
            new NeoProdutoStep.Variacao("7897878499134", 0, 0), null));
    }

    @Test
    void a_cor_tambem_entra_no_nome() {
        Map<Integer, String> cores = new HashMap<Integer, String>();
        cores.put(Integer.valueOf(1), "AZUL");
        assertEquals("CAMISETA - AZUL", NeoProdutoStep.nomeComVariacao(
            "CAMISETA", null, new NeoProdutoStep.Variacao("789", 0, 1), cores));
        // Tamanho e cor juntos, nessa ordem.
        assertEquals("TEMPEROS - LOURO - AZUL", NeoProdutoStep.nomeComVariacao(
            "TEMPEROS", gradeTemperos(), new NeoProdutoStep.Variacao("789", 5, 1), cores));
    }

    @Test
    void posicao_de_grade_fora_do_intervalo_nao_quebra() {
        assertEquals("TEMPEROS", NeoProdutoStep.nomeComVariacao(
            "TEMPEROS", gradeTemperos(), new NeoProdutoStep.Variacao("789", 99, 0), null));
        assertEquals("TEMPEROS", NeoProdutoStep.nomeComVariacao(
            "TEMPEROS", gradeTemperos(), new NeoProdutoStep.Variacao("789", 10, 0), null));
    }

    @Test
    void ncm_so_vale_com_oito_digitos() {
        assertEquals("22021000", NeoUtil.normNcm("2202.10.00"));
        assertEquals("", NeoUtil.normNcm("00000000"));
        assertEquals("", NeoUtil.normNcm("0"));
        assertEquals("", NeoUtil.normNcm(null));
    }

    @Test
    void codigo_de_barras_maior_que_a_coluna_do_lc_nao_entra_torto() {
        // codigo_barras do LC e' varchar(15); no banco de referencia o maior tem 14.
        assertEquals("7622300861148", NeoUtil.barras("7622300861148", 15));
        assertEquals("", NeoUtil.barras("1234567890123456789", 15));
    }

    @Test
    void balanca_e_origem_seguem_o_script() {
        // SCRIPT: if(usabalanca='0','N','S').
        assertEquals("N", NeoProdutoStep.balanca("0"));
        assertEquals("N", NeoProdutoStep.balanca(""));
        assertEquals("S", NeoProdutoStep.balanca("1"));
        // ORIGEMPROD vem '0' nos 833 produtos; vazio tambem e' nacional.
        assertEquals("0", NeoProdutoStep.origem(""));
        assertEquals("0", NeoProdutoStep.origem(null));
        assertEquals("1", NeoProdutoStep.origem("1"));
    }

    @Test
    void balcao_e_homologacao_nao_sao_clientes() {
        // Dos 4 cadastros do banco, 3 sao de sistema: dois "AO CONSUMIDOR" e o de homologacao
        // de NF-e. So' o SANDRO e' cliente de verdade.
        assertTrue(NeoClienteStep.ehCadastroDeSistema("AO CONSUMIDOR"));
        assertTrue(NeoClienteStep.ehCadastroDeSistema(
            "NF-E EMITIDA EM AMBIENTE DE HOMOLOGACAO - SEM VALOR FISCAL"));
        assertFalse(NeoClienteStep.ehCadastroDeSistema("SANDRO"));
    }

    @Test
    void receber_e_pagar_saem_da_mesma_tabela_por_lados_opostos() {
        // A FLUXOCAIXA e' o livro-caixa: cliente de um lado, fornecedor do outro.
        assertTrue(NeoReceberStep.SQL_EM_ABERTO.contains("CODCLIENTE"));
        assertFalse(NeoReceberStep.SQL_EM_ABERTO.contains("CODFORNECEDOR"));
        assertTrue(NeoPagarStep.SQL_EM_ABERTO.contains("CODFORNECEDOR"));
        assertFalse(NeoPagarStep.SQL_EM_ABERTO.contains("CODCLIENTE"));
        // Em aberto e' o que nao tem baixa — a SITUACAO 0 do NEOPDV e' justamente a baixada.
        assertTrue(NeoReceberStep.SQL_EM_ABERTO.contains("DATAPAGTO IS NULL"));
        assertTrue(NeoPagarStep.SQL_EM_ABERTO.contains("DATAPAGTO IS NULL"));
    }

    @Test
    void venda_a_vista_em_dinheiro_nao_e_titulo() {
        // As 377 linhas sem baixa do banco de referencia sao vendas de balcao: o NEOPDV nao
        // carimba DATAPAGTO na linha do PDV, so' na de fechamento do dia. Sem este corte
        // viravam R$ 12.373,55 de fiado que nao existe.
        String sql = NeoReceberStep.sqlEmAberto(Integer.valueOf(1), Integer.valueOf(1));
        assertTrue(sql.contains("NOT (COALESCE(CODTIPOPAGTO,0) = 1"), sql);
        assertTrue(sql.contains("COALESCE(CODFORMAPAGTO,0) = 1)"), sql);
        assertTrue(sql.contains("DATAPAGTO IS NULL"));
    }

    @Test
    void fiado_cheque_cartao_e_pix_continuam_entrando() {
        // A TIPOPAGTO do NEOPDV tem 1 DINHEIRO, 2 CHEQUE, 3/4 CARTAO, 5 PIX, 6 FIADO. O corte
        // e' so' no par dinheiro + a vista; o resto nao e' tocado pelo filtro.
        String sql = NeoReceberStep.sqlEmAberto(Integer.valueOf(1), Integer.valueOf(1));
        assertFalse(sql.contains("CODTIPOPAGTO,0) = 6"));
        assertFalse(sql.contains("CODTIPOPAGTO,0) <> 1"), "o filtro nao pode excluir tudo que nao e' dinheiro");
    }

    @Test
    void sem_as_tabelas_de_apoio_o_filtro_volta_a_so_olhar_a_baixa() {
        // Cliente que nao tenha TIPOPAGTO/FORMAPAGTO nao pode perder o contas a receber.
        assertEquals(NeoReceberStep.SQL_EM_ABERTO, NeoReceberStep.sqlEmAberto(null, null));
        assertEquals(NeoReceberStep.SQL_EM_ABERTO, NeoReceberStep.sqlEmAberto(Integer.valueOf(1), null));
    }

    @Test
    void parcela_usa_o_total_que_a_origem_informa() {
        assertEquals("1/1", NeoReceberStep.parcela(1, 1));
        assertEquals("2/3", NeoReceberStep.parcela(2, 3));
        // Origem sem total (ou com total menor que a parcela) fecha em si mesma.
        assertEquals("3/3", NeoReceberStep.parcela(3, 0));
        assertEquals("1/1", NeoReceberStep.parcela(0, 0));
    }
}

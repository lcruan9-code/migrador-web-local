package br.com.lcsistemas.syspdv.torge.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras dos steps do TORGE que não dependem de banco.
 *
 * <p>Números do ZIP de referência (out/2026): 795 títulos para 18 nomes de cliente, 25 clientes
 * no SQLite, 7.604 produtos.
 */
class TorgeStepsTest {

    @Test
    void o_titulo_acha_o_cliente_por_nome_normalizado() {
        // O relatorio de contas a receber NAO traz codigo nem CPF — so' o nome. Acento, caixa
        // e espaco repetido nao podem separar o titulo do seu dono.
        assertEquals(TorgeUtil.chaveNome("Jose Roberto Pereira de Melo"),
                     TorgeUtil.chaveNome("JOSE ROBERTO PEREIRA DE MELO"));
        assertEquals(TorgeUtil.chaveNome("CONCEIÇÃO"), TorgeUtil.chaveNome("CONCEICAO"));
        assertEquals(TorgeUtil.chaveNome("MARIA  DE   FATIMA"), TorgeUtil.chaveNome("MARIA DE FATIMA"));
        assertEquals("", TorgeUtil.chaveNome(null));
    }

    @Test
    void nomes_diferentes_continuam_diferentes() {
        assertFalse(TorgeUtil.chaveNome("MIKAEL SILVA").equals(TorgeUtil.chaveNome("SANDRA SILVA")));
    }

    @Test
    void a_parcela_sai_do_fim_do_documento() {
        // O TORGE grava DNF000000632-01.
        assertEquals("1/1", TorgeReceberStep.parcela("DNF000000632-01"));
        assertEquals("2/2", TorgeReceberStep.parcela("DNF000000452-02"));
        assertEquals("1/1", TorgeReceberStep.parcela("DNF000000632"));
        assertEquals("1/1", TorgeReceberStep.parcela(""));
        assertEquals("1/1", TorgeReceberStep.parcela("DNF000000632-XX"));
    }

    @Test
    void o_balcao_nao_e_cliente() {
        // O TORGE grava o consumidor de balcao com documento '0'.
        assertTrue(TorgeClienteStep.ehBalcao("CONSUMIDOR", "0"));
        assertTrue(TorgeClienteStep.ehBalcao("CONSUMIDOR FINAL", "00000"));
        assertFalse(TorgeClienteStep.ehBalcao("DONA GLORIA", "09914013287"));
    }

    @Test
    void ncm_e_cest_so_valem_com_o_tamanho_certo() {
        assertEquals("22021000", TorgeProdutoStep.soDigitos("22021000", 8));
        assertEquals("", TorgeProdutoStep.soDigitos("00000000", 8));
        assertEquals("", TorgeProdutoStep.soDigitos("2202100", 8));
        assertEquals("2805000", TorgeProdutoStep.soDigitos("2805000", 7));
        assertEquals("", TorgeProdutoStep.soDigitos("", 7));
    }

    @Test
    void origem_vazia_e_nacional() {
        // A ORIGEM da mercadoria vem vazia nos 7.604 produtos do banco de referencia.
        assertEquals("0", TorgeProdutoStep.origemDe(""));
        assertEquals("0", TorgeProdutoStep.origemDe(null));
        assertEquals("1", TorgeProdutoStep.origemDe("1"));
    }

    @Test
    void o_custo_sai_do_rotulo_da_linha_de_precos() {
        // No relatorio o custo vem numa SEGUNDA linha, em campos "Rotulo : R$9,99".
        String[] linha = { "Preço Custo : R$4,49", "", "", "", "",
                           "Custo Médio : R$1,20", "", "", "", "Preço : R$6,25" };
        assertEquals(4.49, TorgeUtil.valorDoRotulo(linha, "Preço Custo"), 0.001);
        assertEquals(1.20, TorgeUtil.valorDoRotulo(linha, "Custo Médio"), 0.001);
        // Rotulo que nao existe na linha nao inventa valor.
        assertEquals(0.0, TorgeUtil.valorDoRotulo(linha, "Atacado"), 0.001);
    }

    @Test
    void a_linha_de_titulo_e_a_que_tem_data_de_emissao() {
        // O cabecalho do relatorio (empresa, CNPJ, IE, periodo) nao tem data na coluna 5.
        String[] titulo = new String[18];
        java.util.Arrays.fill(titulo, "");
        titulo[5] = "09/02/2026";
        titulo[6] = "JANILSON CONCEICAO";
        String[] cabecalho = new String[18];
        java.util.Arrays.fill(cabecalho, "");
        cabecalho[0] = "CNPJ: 38.006.512/0001-38";

        java.util.List<String[]> linhas = new java.util.ArrayList<String[]>();
        linhas.add(cabecalho);
        linhas.add(titulo);
        assertEquals(1, TorgeUtil.linhasDeTitulo(linhas).size());
        assertEquals("JANILSON CONCEICAO",
            TorgeUtil.col(TorgeUtil.linhasDeTitulo(linhas).get(0), TorgeReceberStep.COL_CLIENTE));
    }

    @Test
    void coluna_fora_do_tamanho_da_linha_nao_estoura() {
        String[] curta = { "a", "b" };
        assertEquals("", TorgeUtil.col(curta, 11));
        assertEquals("b", TorgeUtil.col(curta, 1));
        assertEquals("", TorgeUtil.col(null, 0));
    }
}

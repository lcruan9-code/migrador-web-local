package br.com.lcsistemas.syspdv.torge;

import br.com.lcsistemas.syspdv.util.Descompactador;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras de leitura do TORGE que não dependem de banco.
 *
 * <p>Os números vêm do ZIP de referência (out/2026): 7.604 produtos e 25 clientes no SQLite,
 * 795 títulos e 7.602 produtos nos relatórios CSV, 33 fornecedores no PDF.
 */
class TorgeRegrasTest {

    @Test
    void o_zip_do_torge_escolhe_o_banco_e_nao_o_maior_arquivo() {
        // O ZIP leva o .db JUNTO com os relatorios, e o ListagemProdutos.csv (1,5 MB) chega
        // perto do banco (2,5 MB). Como o descompactador devolve o MAIOR arquivo aceito, um
        // cliente com banco pequeno faria o worker tentar abrir uma planilha como SQLite.
        assertFalse(Descompactador.extensoesDoSistema("torge").contains(".csv"),
            "o .csv nao pode disputar com o banco no ZIP do TORGE");
        assertTrue(Descompactador.extensoesDoSistema("torge").contains(".db"));
        // Os demais sistemas seguem com a lista inteira.
        assertTrue(Descompactador.extensoesDoSistema("siac").contains(".dbf"));
        assertTrue(Descompactador.extensoesDoSistema("navivendas").contains(".csv"));
    }

    @Test
    void dinheiro_do_relatorio_usa_virgula_decimal() {
        // O relatorio exporta "R$3,25" e "R$1.234,56": ponto e' milhar, virgula e' decimal —
        // o contrario do que o parse padrao espera.
        assertEquals(3.25, RelatorioCsv.dinheiro("R$3,25"), 0.001);
        assertEquals(1234.56, RelatorioCsv.dinheiro("R$1.234,56"), 0.001);
        assertEquals(0.0, RelatorioCsv.dinheiro(""), 0.001);
        assertEquals(0.0, RelatorioCsv.dinheiro(null), 0.001);
    }

    @Test
    void numero_simples_do_relatorio_usa_ponto_decimal() {
        // Ja' a QUANTIDADE do mesmo relatorio vem com ponto: "-68.5".
        assertEquals(-68.5, RelatorioCsv.numero("-68.5"), 0.001);
        assertEquals(0.0, RelatorioCsv.numero("0.0"), 0.001);
    }

    @Test
    void as_aspas_triplas_do_exportador_saem_fora() {
        // O exportador do TORGE grava o valor como \"\"\"128\"\"\".
        assertEquals("128", RelatorioCsv.limpar("\"\"\"128\"\"\""));
        assertEquals("1", RelatorioCsv.limpar("\"\"\"1\"\"\""));
        assertEquals("ABC", RelatorioCsv.limpar(" ABC "));
    }

    @Test
    void data_do_relatorio_vira_formato_do_banco() {
        assertEquals("2026-02-09", RelatorioCsv.data("09/02/2026"));
        assertEquals("", RelatorioCsv.data("DNF000000632-01"));
        assertEquals("", RelatorioCsv.data(""));
        assertTrue(RelatorioCsv.ehData("11/03/2026"));
        assertFalse(RelatorioCsv.ehData("JANILSON CONCEICAO"));
    }

    @Test
    void o_nome_do_fornecedor_perde_o_cabecalho_e_a_entidade_html() {
        // O cabecalho se repete a cada pagina do PDF e gruda no nome do primeiro da pagina;
        // e o exportador escapa o "&" como entidade: "SAMPAIO &AMP; MORAES".
        assertEquals("SAMPAIO & MORAES LTDA",
            RelatorioPdf.limparNome("Ativo: SAMPAIO &AMP; MORAES LTDA"));
        assertEquals("I.C.MELO & CIA LTDA", RelatorioPdf.limparNome("I.C.MELO &AMP; CIA LTDA"));
        assertEquals("ARCOM S A", RelatorioPdf.limparNome("  ARCOM S A  "));
    }

    @Test
    void telefone_repetido_nas_duas_colunas_nao_vira_celular() {
        // O relatorio imprime o mesmo numero em TELEFONE e CELULAR quando so' ha' um.
        String[] iguais = RelatorioPdf.fones("9192127083 9192127083");
        assertEquals("9192127083", iguais[0]);
        assertEquals("", iguais[1], "numero repetido nao e' um segundo telefone");
        // Dois numeros diferentes entram nos dois campos.
        String[] dois = RelatorioPdf.fones("9137247600 91999887766");
        assertEquals("9137247600", dois[0]);
        assertEquals("91999887766", dois[1]);
        // Fornecedor sem telefone (3 dos 33 do relatorio).
        assertEquals("", RelatorioPdf.fones("")[0]);
    }
}

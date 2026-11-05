package br.com.lcsistemas.syspdv.supernet.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras de leitura do SUPERNET que não se adivinham pelo nome da coluna.
 *
 * <p>Os números citados vêm da base de referência medida em 05/11/2026 (6.314 produtos, 283
 * clientes, 28.605 faturas).
 */
class SupernetRegrasTest {

    /**
     * {@code '00000000'} é como o SUPERNET grava "produto sem NCM" — 4.387 dos 6.314 produtos
     * estão assim. Se esse código virasse um NCM no cadastro do LC, 4.387 produtos ficariam
     * pendurados num NCM que a SEFAZ rejeita na NF-e. O mesmo vale para o CEST zerado.
     */
    @Test
    void codigo_so_de_zeros_nao_e_codigo() {
        assertTrue(SnUtil.codigoUtil("22021000", 8), "NCM de verdade entra");
        assertFalse(SnUtil.codigoUtil("00000000", 8), "o zerado do SUPERNET nao e NCM");
        assertFalse(SnUtil.codigoUtil("", 8));
        assertFalse(SnUtil.codigoUtil(null, 8));
        assertFalse(SnUtil.codigoUtil("2202", 8), "4 digitos e capitulo/posicao, nao NCM");

        assertTrue(SnUtil.codigoUtil("0300700", 7), "CEST comecando com zero continua valendo");
        assertFalse(SnUtil.codigoUtil("0000000", 7));
    }

    /**
     * Código de cadastro do SUPERNET tem zeros à esquerda ({@code '000046'}) e as duas pontas da
     * ligação são varchar. Virar inteiro perderia o formato e quebraria o casamento com o
     * título, que é feito texto contra texto.
     */
    @Test
    void a_chave_de_cadastro_preserva_os_zeros_a_esquerda() {
        assertEquals("000046", SnUtil.chave("000046"));
        assertEquals("000046", SnUtil.chave(" 000046 "));
        assertEquals("", SnUtil.chave(null));
        assertEquals("", SnUtil.chave("   "));
    }

    /**
     * {@code fisica} da origem é lixo: nos 283 clientes há 224 vazios, 'F' em 50, 'M' em 2 e
     * ainda 'G', 'P', 'A', 'J', 'E', 'C' e '3'. Jogar isso direto no {@code tipo} do LC — que é
     * varchar(1) e só entende F ou J — gravaria 'G' e '3' no cadastro do cliente.
     */
    @Test
    void o_tipo_de_pessoa_nao_sai_da_coluna_fisica_sozinha() {
        assertEquals("J", SupernetFornecedorStep.tipoPessoa("J", ""));
        assertEquals("F", SupernetFornecedorStep.tipoPessoa("F", ""));
        assertEquals("F", SupernetFornecedorStep.tipoPessoa("G", ""), "lixo vira fisica");
        assertEquals("F", SupernetFornecedorStep.tipoPessoa("3", ""));
        assertEquals("F", SupernetFornecedorStep.tipoPessoa("", ""));
        assertEquals("F", SupernetFornecedorStep.tipoPessoa(null, "12345678901"), "CPF e fisica");
        assertEquals("J", SupernetFornecedorStep.tipoPessoa("", "05438377000140"),
            "14 digitos e CNPJ: jurídica, mesmo com fisica vazio");
        assertEquals("J", SupernetFornecedorStep.tipoPessoa("", "05.438.377/0001-40"),
            "com pontuacao tambem");
    }

    /**
     * O balcão não migra (contrato §5). No SUPERNET ele sai por dois caminhos: pelo nome e pela
     * coluna {@code consumidor = 'S'}, que é a marca do próprio sistema. Na base de referência as
     * duas apontam para a mesma linha (codigo 000001, "CONSUMIDOR").
     */
    @Test
    void o_balcao_nao_entra() {
        assertTrue(SupernetClienteStep.ehBalcao("CONSUMIDOR", ""));
        assertTrue(SupernetClienteStep.ehBalcao("CONSUMIDOR FINAL", ""));
        assertTrue(SupernetClienteStep.ehBalcao("BALCAO", ""));
        assertTrue(SupernetClienteStep.ehBalcao("JOAO GUEDES", "S"),
            "a marca consumidor='S' da origem basta, mesmo com nome de gente");
        assertFalse(SupernetClienteStep.ehBalcao("JOAO GUEDES", ""));
        assertFalse(SupernetClienteStep.ehBalcao("JOAO GUEDES", "N"));
    }

    /** {@code sexo_adi} do LC é por extenso; a origem guarda a inicial. */
    @Test
    void sexo_vai_por_extenso() {
        assertEquals("Feminino",  SupernetClienteStep.sexo("F"));
        assertEquals("Masculino", SupernetClienteStep.sexo("m"));
        assertEquals("", SupernetClienteStep.sexo(""));
        assertEquals("", SupernetClienteStep.sexo(null));
    }

    /**
     * Produto sem unidade não entra no PDV. O vazio vira UN — o script do setor faz o mesmo.
     * O resto vai como está: as siglas tortas (UMD, UUN, UBD) não são adivinhadas, ver o javadoc
     * do {@link SupernetUnidadeStep}.
     */
    @Test
    void unidade_vazia_vira_UN_e_o_resto_vai_como_esta() {
        assertEquals("UN",  SupernetUnidadeStep.normalizar(""));
        assertEquals("UN",  SupernetUnidadeStep.normalizar("   "));
        assertEquals("UN",  SupernetUnidadeStep.normalizar(null));
        assertEquals("UND", SupernetUnidadeStep.normalizar("und"));
        assertEquals("UN",  SupernetUnidadeStep.normalizar(" UN"), "o espaco some, a sigla nao");
        assertEquals("UMD", SupernetUnidadeStep.normalizar("UMD"), "nao se corrige o que parece erro");
        assertEquals("KG",  SupernetUnidadeStep.normalizar("kg"));
    }

    /** Regra do script do setor: qualquer coisa preenchida em {@code balanca} liga a balança. */
    @Test
    void balanca_liga_com_qualquer_valor_preenchido() {
        assertEquals("S", SupernetProdutoStep.podeBalanca("S"));
        assertEquals("S", SupernetProdutoStep.podeBalanca("X"));
        assertEquals("N", SupernetProdutoStep.podeBalanca(""));
        assertEquals("N", SupernetProdutoStep.podeBalanca(null));
    }

    /** {@code parcela} é varchar(6) no destino. Toda a base de referência é 1/1. */
    @Test
    void a_parcela_cabe_em_seis_caracteres() {
        assertEquals("1/1",   SupernetReceberStep.parcela("1", "1"));
        assertEquals("3/12",  SupernetReceberStep.parcela("3", "12"));
        assertEquals("1/1",   SupernetReceberStep.parcela(null, null), "sem numero, parcela unica");
        assertEquals("1/1",   SupernetReceberStep.parcela("0", "0"));
        assertEquals("1/1",   SupernetReceberStep.parcela("1234", "5678"), "nao cabe: volta a 1/1");
    }

    /**
     * O lojista digita "ITAETE" e o LC guarda "Itaetê". Sem tirar acento e caixa, as 10 variações
     * de ITAETE da base caíam todas no padrão do portal.
     */
    @Test
    void o_nome_da_cidade_compara_sem_acento_e_sem_caixa() {
        assertEquals("ITAETE", SupernetCidadeResolver.normalizar("Itaetê"));
        assertEquals("ITAETE", SupernetCidadeResolver.normalizar(" itaete "));
        assertEquals("SAO PAULO", SupernetCidadeResolver.normalizar("São  Paulo"));
        assertEquals("MOGI MIRIM", SupernetCidadeResolver.normalizar("Mogi-Mirim"));
        assertEquals("", SupernetCidadeResolver.normalizar(null));
    }
}

package br.com.lcsistemas.syspdv.pallas.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * As regras do PALLAS que não podem quebrar em silêncio.
 *
 * <p>Base de referência: KEROBIS DOCES E CIA (Quissamã/RJ), dump MariaDB 10.2 de 02/12/2026,
 * 9.257 produtos. Todas as medições abaixo foram tiradas dela em 03/12/2026.
 */
class PallasRegrasTest {

    // ── Tributação: a origem só tem CSOSN ─────────────────────────────────────

    /**
     * MEDIDO: {@code produto.icms_cst} guarda CSOSN — 9.158 produtos em '102', 98 em '500' e
     * 1 vazio. Não existe coluna de CST da tabela 'A' em lugar nenhum da origem.
     *
     * <p>Copiar o valor direto acerta no SIMPLES e <b>erra calado no NORMAL</b>: '102' e '500'
     * não existem na tabela 'A' do LC e o produto sai sem {@code id_cst} — o PDV não emite.
     * Por isso o CONTRATO §5 manda ramificar pelo regime do portal, nunca por heurística.
     */
    @Test
    void simples_mantem_o_csosn_da_origem() {
        PallasProdutoStep.CstCfop r = PallasProdutoStep.resolverCstCfop("102", true);
        assertEquals("102", r.codigo);
        assertEquals(PallasProdutoStep.CFOP_VENDA, r.cfop);
    }

    @Test
    void normal_nao_recebe_o_csosn_da_origem() {
        // O erro que este teste trava: devolver '102' aqui.
        PallasProdutoStep.CstCfop r = PallasProdutoStep.resolverCstCfop("102", false);
        assertEquals("00", r.codigo);
        assertEquals(PallasProdutoStep.CFOP_VENDA, r.cfop);
    }

    /**
     * Os 98 produtos com ST. Perder a substituição faz o PDV cobrar ICMS que já foi retido
     * na entrada — é o defeito mais caro desta tradução, e o CFOP tem de acompanhar.
     */
    @Test
    void a_st_sobrevive_nos_dois_regimes() {
        PallasProdutoStep.CstCfop simples = PallasProdutoStep.resolverCstCfop("500", true);
        assertEquals("500", simples.codigo);
        assertEquals(PallasProdutoStep.CFOP_ST, simples.cfop);

        PallasProdutoStep.CstCfop normal = PallasProdutoStep.resolverCstCfop("500", false);
        assertEquals("60", normal.codigo);
        assertEquals(PallasProdutoStep.CFOP_ST, normal.cfop);
    }

    /** Outro cliente do PALLAS pode gravar o 60 da tabela 'A' no mesmo campo. */
    @Test
    void o_60_na_origem_tambem_e_st() {
        assertEquals("500", PallasProdutoStep.resolverCstCfop("60", true).codigo);
        assertEquals("60",  PallasProdutoStep.resolverCstCfop("60", false).codigo);
        assertEquals(PallasProdutoStep.CFOP_ST, PallasProdutoStep.resolverCstCfop("60", false).cfop);
    }

    @Test
    void os_demais_csosn_tem_equivalente_na_tabela_a() {
        assertEquals("101", PallasProdutoStep.resolverCstCfop("101", true).codigo);
        assertEquals("00",  PallasProdutoStep.resolverCstCfop("101", false).codigo);
        assertEquals("103", PallasProdutoStep.resolverCstCfop("103", true).codigo);
        assertEquals("40",  PallasProdutoStep.resolverCstCfop("103", false).codigo);
        assertEquals("300", PallasProdutoStep.resolverCstCfop("300", true).codigo);
        assertEquals("41",  PallasProdutoStep.resolverCstCfop("300", false).codigo);
        assertEquals("400", PallasProdutoStep.resolverCstCfop("400", true).codigo);
        assertEquals("40",  PallasProdutoStep.resolverCstCfop("400", false).codigo);
        assertEquals("900", PallasProdutoStep.resolverCstCfop("900", true).codigo);
        assertEquals("90",  PallasProdutoStep.resolverCstCfop("900", false).codigo);
    }

    /** O produto sem CSOSN (1 na base) cai no tributado do regime, nunca em nulo. */
    @Test
    void csosn_vazio_ou_desconhecido_cai_no_tributado_do_regime() {
        assertEquals("102", PallasProdutoStep.resolverCstCfop("", true).codigo);
        assertEquals("00",  PallasProdutoStep.resolverCstCfop("", false).codigo);
        assertEquals("102", PallasProdutoStep.resolverCstCfop(null, true).codigo);
        assertEquals("00",  PallasProdutoStep.resolverCstCfop("777", false).codigo);
        assertEquals(PallasProdutoStep.CFOP_VENDA, PallasProdutoStep.resolverCstCfop(null, true).cfop);
    }

    // ── CST de PIS/COFINS ─────────────────────────────────────────────────────

    /**
     * MEDIDO: {@code pis_cst} é '49' em 9.256 produtos e '07' em 1. "00" não é CST de PIS
     * válido na NFC-e; vazio e zero viram 99 (outras operações).
     */
    @Test
    void cst_de_pis_zero_ou_vazio_vira_99() {
        assertEquals("49", PallasProdutoStep.cstPisCofins("49"));
        assertEquals("07", PallasProdutoStep.cstPisCofins("07"));
        assertEquals("07", PallasProdutoStep.cstPisCofins("7"));
        assertEquals("99", PallasProdutoStep.cstPisCofins(""));
        assertEquals("99", PallasProdutoStep.cstPisCofins(null));
        assertEquals("99", PallasProdutoStep.cstPisCofins("0"));
        assertEquals("99", PallasProdutoStep.cstPisCofins("00"));
    }

    // ── Código de barras: o cod_aux vem com lixo colado ───────────────────────

    /**
     * MEDIDO: 8 dos 9.257 {@code cod_aux} têm texto grudado no EAN, como
     * {@code 7896968301340UN19601}. O prefixo numérico recupera o código de barras; sem isso
     * o produto entra sem barras e não é bipado no caixa.
     *
     * <p>E menos de 8 dígitos não é EAN: é código interno no campo errado, e virar
     * {@code codigo_barras} faz o PDV achar o produto errado ao bipar.
     */
    @Test
    void o_ean_e_recuperado_do_cod_aux_sujo() {
        assertEquals("7896968301340", PallasProdutoStep.barrasDe("7896968301340UN19601"));
        assertEquals("7891234567895", PallasProdutoStep.barrasDe("7891234567895"));
    }

    @Test
    void codigo_interno_curto_nao_vira_codigo_de_barras() {
        assertEquals("", PallasProdutoStep.barrasDe("1234"));
        assertEquals("", PallasProdutoStep.barrasDe("ABC"));
        assertEquals("", PallasProdutoStep.barrasDe(""));
        assertEquals("", PallasProdutoStep.barrasDe(null));
        // acima da coluna codigo_barras(15) do LC também não entra
        assertEquals("", PallasProdutoStep.barrasDe("1234567890123456"));
    }

    @Test
    void prefixo_numerico_para_no_primeiro_nao_digito() {
        assertEquals("", PallasUtil.prefixoNumerico("UN7896968301340"));
        assertEquals("789", PallasUtil.prefixoNumerico("789-6968"));
        assertEquals("", PallasUtil.prefixoNumerico(null));
    }

    // ── NCM: o zero que o int da origem comeu ─────────────────────────────────

    /**
     * MEDIDO: {@code produto.ncm_codigo} é {@code int} e 349 produtos vêm com 7 dígitos.
     * O zero perdido é o da <b>esquerda</b>, provado pelo próprio produto: 4011010 é
     * "LEITE UHT INTEGRAL MACUCO 1L", capítulo 04 → 04011010. Completar pela direita
     * (40110100) daria um NCM de outro capítulo e a nota sai com tributação errada.
     */
    @Test
    void ncm_de_sete_digitos_recebe_o_zero_a_esquerda() {
        assertEquals("04011010", PallasNcmStep.recompor("4011010"));
        assertEquals("01012100", PallasNcmStep.recompor("1012100"));
        assertEquals("22021000", PallasNcmStep.recompor("22021000"));
    }

    @Test
    void ncm_invalido_nao_vira_cadastro() {
        assertEquals("", PallasNcmStep.recompor(""));
        assertEquals("", PallasNcmStep.recompor(null));
        assertEquals("", PallasNcmStep.recompor("0"));
        assertEquals("", PallasNcmStep.recompor("00000000"));
        assertEquals("", PallasNcmStep.recompor("123"));
        assertEquals("", PallasNcmStep.recompor("123456789"));
    }

    // ── CEST ──────────────────────────────────────────────────────────────────

    @Test
    void cest_so_entra_com_sete_digitos() {
        assertEquals("1700600", PallasCestStep.limpar("1700600"));
        assertEquals("1700600", PallasCestStep.limpar("17.006.00"));
        assertEquals("", PallasCestStep.limpar(""));
        assertEquals("", PallasCestStep.limpar(null));
        assertEquals("", PallasCestStep.limpar("0000000"));
        assertEquals("", PallasCestStep.limpar("170060"));
    }

    // ── Pessoa física ou jurídica ─────────────────────────────────────────────

    /**
     * MEDIDO: {@code fisica_juridica_cli} existe, mas o documento é a prova — há cadastro
     * marcado como física com CNPJ de 14 dígitos. O documento manda; a flag só decide quando
     * não há documento (76 dos 211 estão sem).
     */
    @Test
    void o_documento_decide_o_tipo_antes_da_flag() {
        assertEquals("J", PallasEntidade.tipoPorDocumento("11222333000181", 0));
        assertEquals("F", PallasEntidade.tipoPorDocumento("12345678901", 1));
        assertEquals("J", PallasEntidade.tipoPorDocumento("11.222.333/0001-81", 0));
    }

    @Test
    void sem_documento_vale_a_flag_da_origem() {
        assertEquals("J", PallasEntidade.tipoPorDocumento("", 1));
        assertEquals("F", PallasEntidade.tipoPorDocumento("", 0));
        assertEquals("F", PallasEntidade.tipoPorDocumento(null, 0));
        // documento truncado não é CPF nem CNPJ: cai na flag
        assertEquals("F", PallasEntidade.tipoPorDocumento("123", 0));
    }
}

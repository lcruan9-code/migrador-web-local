package br.com.lcsistemas.syspdv.hardclub.step;

import br.com.lcsistemas.syspdv.config.RegistroSistemas;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras do HARDCLUB que não dependem de banco. Medições de 14/12/2026 (dump cumbica).
 */
class HardclubRegrasTest {

    /**
     * O dump não tem CREATE DATABASE nem USE: quem nomeia o schema é o registro.
     *
     * <p>Até 18/12/2026 os steps liam uma constante {@code HcUtil.SCHEMA = "cumbica"} e este
     * teste existia para travar as duas pontas. Agora quem manda é a sonda
     * ({@link br.com.lcsistemas.syspdv.hardclub.HardclubVariante}), que procura no catálogo
     * quem tem {@code cadprod} — o backup da loja Tiburcio chega com o cabeçalho dizendo
     * outro nome, e o cliente avisou que ele muda. O registro continua sendo quem cria o
     * schema, então o nome dele é o fallback da sonda: os dois têm de seguir iguais.
     */
    @Test
    void o_schema_do_registro_e_o_fallback_da_sonda() {
        assertEquals("cumbica", RegistroSistemas.origem("hardclub").database);
        assertEquals("mysqldump", RegistroSistemas.origem("hardclub").tipo);
        assertEquals(RegistroSistemas.origem("hardclub").database,
                     br.com.lcsistemas.syspdv.hardclub.HardclubVariante.SCHEMA_FALLBACK);
    }

    /** A geração nova (Tiburcio) nomeia o grupo; a antiga (Cumbica), o subgrupo. */
    @Test
    void a_categoria_sai_do_nivel_que_tem_nome() {
        assertEquals("COD_GRUPO",
            br.com.lcsistemas.syspdv.hardclub.HardclubVariante.paraTeste(true, false, false).colunaCategoria());
        assertEquals("COD_SGRUPO",
            br.com.lcsistemas.syspdv.hardclub.HardclubVariante.paraTeste(false, true, true).colunaCategoria());
    }

    /** Pedir REFERENCIA onde ela não existe derruba o SELECT — e com ele o cadastro. */
    @Test
    void referencia_vira_constante_quando_a_coluna_nao_existe() {
        assertEquals("'' AS REFERENCIA", br.com.lcsistemas.syspdv.hardclub.HardclubVariante.paraTeste(true, false, false).exprReferencia());
        assertEquals("REFERENCIA",       br.com.lcsistemas.syspdv.hardclub.HardclubVariante.paraTeste(false, true, true).exprReferencia());
    }

    // ── Tributação: decisão do Ruan, TOTFISCAL 'FF' OU CFOP 540x ──────────────────────

    @Test
    void totfiscal_ff_e_st_mesmo_com_cfop_5102() {
        // 12.018 produtos são FF com CFOP 5102: o totalizador do cupom manda.
        assertTrue(HcUtil.temSt("FF", "5102"));
    }

    @Test
    void cfop_5405_e_st_mesmo_sem_totfiscal() {
        assertTrue(HcUtil.temSt("0", "5405"));
        assertTrue(HcUtil.temSt("", "5401"));
        // Os typos medidos (54050, 55405) também são venda com ST.
        assertTrue(HcUtil.temSt("04", "54050"));
        assertTrue(HcUtil.temSt("04", "55405"));
    }

    @Test
    void tributado_quando_nenhum_sinal_de_st() {
        assertFalse(HcUtil.temSt("0", "5102"));
        assertFalse(HcUtil.temSt("TA", "5102,"));
        assertFalse(HcUtil.temSt(null, null));
        // Os valores 04 e 49 do campo CST não são código de ICMS e não viram isento.
        assertFalse(HcUtil.temSt("04", ""));
        assertFalse(HcUtil.temSt("49", "5102"));
    }

    /** O regime decide a tabela; ST nunca vira 102 no SIMPLES (ICMS cobrado em dobro). */
    @Test
    void codigo_tributario_pelo_regime() {
        assertEquals("500", HcUtil.codigoTributario(true, true));
        assertEquals("102", HcUtil.codigoTributario(true, false));
        assertEquals("60",  HcUtil.codigoTributario(false, true));
        assertEquals("00",  HcUtil.codigoTributario(false, false));
        assertEquals(355, HcUtil.cfop(true));
        assertEquals(289, HcUtil.cfop(false));
    }

    @Test
    void aliquota_absurda_vira_zero() {
        // 13 produtos com ICMS 180 (o 18 com um zero a mais).
        assertEquals(0.0, HcUtil.aliquota(180), 0.0);
        assertEquals(18.0, HcUtil.aliquota(18), 0.0);
        assertEquals(0.0, HcUtil.aliquota(-1), 0.0);
    }

    @Test
    void ncm_so_com_8_digitos() {
        assertEquals("33079000", HcUtil.ncm(" 33079000 "));
        assertEquals("", HcUtil.ncm("NC"));          // 552 produtos
        assertEquals("", HcUtil.ncm("3004906"));     // 7 dígitos
        assertEquals("", HcUtil.ncm("3004906900"));  // 10 dígitos
        assertEquals("", HcUtil.ncm(null));
    }

    @Test
    void origem_fora_de_0_a_8_e_nacional() {
        assertEquals("1", HcUtil.origem("1"));
        assertEquals("0", HcUtil.origem(""));
        assertEquals("0", HcUtil.origem("X"));
        assertEquals("0", HcUtil.origem("10"));
    }

    // ── Cadastro ─────────────────────────────────────────────────────────────────────

    /** A máscara vazia da tela não é documento: 4.512 dos 4.683 CPFs são ".   .   -". */
    @Test
    void mascara_vazia_nao_vira_documento() {
        assertEquals("", HcUtil.doc(".   .   -"));
        assertEquals("", HcUtil.doc(".   .   /    -"));
        assertEquals("", HcUtil.doc("-"));
        assertEquals("", HcUtil.doc("000.000.000-00"));
        assertEquals("12345678901", HcUtil.doc("123.456.789-01"));
    }

    @Test
    void fabricante_marcador_de_nao_sei_fica_vazio() {
        assertEquals("", HcUtil.fabricante("A Verificar"));   // 487
        assertEquals("", HcUtil.fabricante("A"));             // 330
        assertEquals("", HcUtil.fabricante("  "));
        assertEquals("EMS", HcUtil.fabricante(" EMS "));
    }

    @Test
    void fabricante_normalizado_junta_grafias() {
        assertEquals(HcUtil.normalizar("Neo Química"), HcUtil.normalizar("NEO  QUIMICA"));
    }

    /** Datas em texto, nos dois formatos que a base mistura. */
    @Test
    void data_le_iso_e_dd_mm_aaaa() {
        assertEquals("2024-02-29", HcUtil.data("2024-02-29"));
        assertEquals("2024-02-29", HcUtil.data("29/02/2024"));
        assertEquals("2024-02-29", HcUtil.data("2024-02-29 00:00:00"));
        assertNull(HcUtil.data(""));
        assertNull(HcUtil.data("0000-00-00"));
        assertNull(HcUtil.data("  /  /    "));
    }

    /**
     * O devedor é o par (empresa, matrícula): o mesmo COD_FUNC existe em várias empresas
     * (714 códigos) e é outra pessoa em 712 deles.
     */
    @Test
    void chave_do_cliente_e_o_par_empresa_matricula() {
        assertEquals("00009|000000000000718",
            HardclubClienteStep.chave(" 00009 ", "000000000000718"));
        assertFalse(HardclubClienteStep.chave("00009", "1")
            .equals(HardclubClienteStep.chave("00011", "1")));
    }

    @Test
    void sexo_por_extenso() {
        assertEquals("FEMININO", HardclubClienteStep.sexo("F"));
        assertEquals("MASCULINO", HardclubClienteStep.sexo("m"));
        assertEquals("", HardclubClienteStep.sexo(null));
    }

    @Test
    void cidade_sem_uf_cai_no_padrao_do_portal() {
        int[] r = HcUtil.cidade("GUARULHOS", "", 777, 88);
        assertEquals(777, r[0]);
        assertEquals(88, r[1]);
        r = HcUtil.cidade("-", "SP", 777, 88);
        assertEquals(777, r[0]);
    }
}

package br.com.lcsistemas.syspdv.siscomsql;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * As conversões do "SISCOM" em SQL Server 2000 que já deram errado uma vez.
 *
 * <p>O CEST é {@code decimal} nesta origem, e isso produziu <b>dois defeitos na primeira
 * versão do step</b>, pegos na conferência contra a base real em 19/11/2026:
 *
 * <ol>
 *   <li>o 0103400 chega como {@code "103400.0"}, e extrair só os dígitos dava
 *       {@code "1034000"} — sete dígitos, portanto <b>parecia válido</b>. Um CEST errado não
 *       falha na migração: falha na NFC-e do balcão do cliente, semanas depois;</li>
 *   <li>o {@code 0} de "sem CEST" (1.925 produtos) virava {@code "0000000"}, e os 8.211
 *       produtos saíam com CEST.</li>
 * </ol>
 */
class SiscomSqlUtilTest {

    /** O decimal da origem não pode virar um dígito a mais. */
    @Test
    void o_ponto_decimal_nao_pode_virar_digito() {
        assertEquals("0103400", SiscomSqlUtil.cestNormalizado("103400.0"),
            "o .0 do decimal nao e' digito do CEST");
        assertEquals("0103400", SiscomSqlUtil.cestNormalizado("103400"));
        assertEquals("0104000", SiscomSqlUtil.cestNormalizado("104000.0"));
        assertEquals("0103410", SiscomSqlUtil.cestNormalizado("103410.0"));
    }

    /** Zero é ausência de CEST — nos 1.925 produtos da base real. */
    @Test
    void zero_e_ausencia_e_nao_cest_zerado() {
        assertEquals("", SiscomSqlUtil.cestNormalizado("0"));
        assertEquals("", SiscomSqlUtil.cestNormalizado("0.0"));
        assertEquals("", SiscomSqlUtil.cestNormalizado(""));
        assertEquals("", SiscomSqlUtil.cestNormalizado(null));
    }

    /** Dígito de menos é digitação errada: 13 produtos. Não se inventa o que falta. */
    @Test
    void cest_curto_demais_nao_e_completado() {
        assertEquals("", SiscomSqlUtil.cestNormalizado("10340.0"), "5 digitos");
        assertEquals("", SiscomSqlUtil.cestNormalizado("1034.0"), "4 digitos");
        assertEquals("", SiscomSqlUtil.cestNormalizado("5405.0"));
        assertEquals("", SiscomSqlUtil.cestNormalizado("4.0"));
    }

    /** CEST que já vem com os 7 dígitos passa inteiro. */
    @Test
    void cest_de_sete_digitos_passa_direto() {
        assertEquals("0103400", SiscomSqlUtil.cestNormalizado("0103400"));
        assertEquals("2810300", SiscomSqlUtil.cestNormalizado("2810300"));
        assertEquals("", SiscomSqlUtil.cestNormalizado("12345678"), "8 digitos nao e' CEST");
    }

    /** A cidade do fornecedor casa por nome: "Imperatriz" do sistema antigo e "IMPERATRIZ" do LC. */
    @Test
    void a_cidade_casa_sem_acento_e_sem_caixa() {
        assertEquals(SiscomSqlUtil.chaveCidade("Imperatriz", "ma"),
                     SiscomSqlUtil.chaveCidade("IMPERATRIZ", "MA"));
        assertEquals(SiscomSqlUtil.chaveCidade("SAO PAULO", "SP"),
                     SiscomSqlUtil.chaveCidade("São Paulo", "sp"));
        assertEquals("BRASILIA|DF", SiscomSqlUtil.chaveCidade(" Brasília ", " df "));
    }

    /** Documento, CEP e telefone entram só com dígito. */
    @Test
    void digitos_tira_a_mascara() {
        assertEquals("62139613000161", SiscomSqlUtil.digitos("62.139.613/0001-61"));
        assertEquals("65911570", SiscomSqlUtil.digitos("65911-570"));
        assertEquals("", SiscomSqlUtil.digitos(null));
    }
}

package br.com.lcsistemas.syspdv.ourofarma.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras de leitura do VSM que não dependem de banco: nome do schema, acento, lista de
 * controlados, situação do produto e a data zero.
 */
class OurofarmaRegrasTest {

    /**
     * <b>A armadilha que mataria a migração em silêncio.</b> O script do setor fala em
     * {@code ouro_farma}; o dump manda {@code USE `myouro`}. Apontar para o nome do script
     * daria zero registro, sem erro nenhum.
     */
    @Test
    void o_schema_e_o_do_dump_nao_o_do_script() {
        assertEquals("myouro", OfUtil.SCHEMA);
    }

    /**
     * O acento torto que a base tem de verdade: {@code DERMAGLÓS} está guardado em UTF-8
     * ({@code c3 93}) dentro de coluna cp1252, e o JDBC entrega {@code DERMAGLÃ“S}.
     */
    @Test
    void remonta_o_utf8_guardado_em_coluna_cp1252() {
        // Ã“ e' exatamente o que o JDBC devolveu na medicao: 'Ã' + '“' (cp1252 0x93).
        String comoOJdbcEntrega = "DERMAGLÃ“S CRE CORPORAL 175G";
        assertEquals("DERMAGLÓS CRE CORPORAL 175G", OfUtil.txt(comoOJdbcEntrega));
    }

    /**
     * <b>A trava que importa mais que o conserto.</b> A mesma coluna tem 363 nomes em cp1252
     * de um byte, que o JDBC já entrega certos. Mexer neles seria estragar o que funciona —
     * foi por isso que o {@code CONVERT} no SQL foi descartado (devolvia NULL em 361 deles).
     */
    @Test
    void nao_mexe_no_acento_que_ja_esta_certo() {
        assertEquals("ADOCYL ADOÇANTE DIETETIC 200ML",
            OfUtil.txt("ADOCYL ADOÇANTE DIETETIC 200ML"));
        assertEquals("ÁGAR-ÁGAR FITOWAY C/60 CAPS",
            OfUtil.txt("ÁGAR-ÁGAR FITOWAY C/60 CAPS"));
        assertEquals("ALCOOL GEL 70º HYGIPART 440G",
            OfUtil.txt("ALCOOL GEL 70º HYGIPART 440G"));
    }

    /**
     * Caso real medido: {@code ALCOOL GEL HIG. P/ MÃOS FIXED}, onde o {@code Ã} é seguido de
     * {@code O} ({@code c3 4f}) — sequência que <b>não</b> é UTF-8 possível. O nome tem a
     * marca do problema mas não é o problema, e tem de passar intacto.
     */
    @Test
    void texto_com_A_til_que_nao_e_utf8_passa_intacto() {
        String comoEsta = "ALCOOL GEL HIG. P/ MÃOS FIXED";
        assertEquals(comoEsta, OfUtil.txt(comoEsta));
    }

    @Test
    void texto_vazio_e_nulo_nao_explodem() {
        assertEquals("", OfUtil.txt((String) null));
        assertEquals("", OfUtil.txt("   "));
        assertEquals("ABC", OfUtil.txt("  ABC  "));
    }

    /**
     * A lista de controlados: o VSM guarda duas letras, o LC mostra por extenso. As siglas
     * medidas são C1 (1.873), B1 (440), AN (200), A2, A1, B2, C2, A3, C5, C4, D1 e um '['.
     */
    @Test
    void portaria_de_controlado_vira_a_tarja_por_extenso() {
        assertEquals("R. AMARELA: A1", OfUtil.portaria("A1"));
        assertEquals("R. AZUL: B1",    OfUtil.portaria("B1"));
        assertEquals("R. BRANCA: C1",  OfUtil.portaria("C1"));
        assertEquals("R. BRANCA: C5",  OfUtil.portaria("C5"));
        // Sem portaria: fica vazio, nao vira tarja de nada.
        assertEquals("", OfUtil.portaria(""));
        assertEquals("", OfUtil.portaria(null));
        // Siglas que a traducao do script nao cobre (AN, D1 e o '[') passam como vieram —
        // melhor que sumir com a marca de controlado.
        assertEquals("AN", OfUtil.portaria("AN"));
        assertEquals("D1", OfUtil.portaria("D1"));
        assertEquals("[",  OfUtil.portaria("["));
    }

    /** Toda tarja montada cabe em {@code produto.portaria_med}, que é varchar(15). */
    @Test
    void a_tarja_cabe_na_coluna_do_destino() {
        String[] siglas = {"A1", "A2", "A3", "B1", "B2", "C1", "C2", "C3", "C4", "C5",
                           "AN", "D1", "["};
        for (String s : siglas) {
            assertTrue(OfUtil.portaria(s).length() <= 15,
                "tarja maior que varchar(15) para a sigla " + s);
        }
    }

    /**
     * {@code SITUACAO='X'} (1 produto em 54.415) entra <b>inativo</b> em vez de sumir: o
     * cliente não perde cadastro, e a origem continua sendo respeitada.
     */
    @Test
    void produto_excluido_na_origem_entra_inativo_nao_some() {
        assertEquals("0", OfUtil.ativo("X"));
        assertEquals("1", OfUtil.ativo("A"));
        assertEquals("1", OfUtil.ativo(""));
        assertEquals("1", OfUtil.ativo(null));
    }

    /**
     * A data zero vira NULL <b>na origem</b>, em SQL. Sem isso o driver MySQL moderno
     * ({@code zeroDateTimeBehavior=EXCEPTION}) lança ao ler {@code pendentes.DATAHORAVENDA},
     * que é {@code NOT NULL DEFAULT '0000-00-00'}.
     */
    @Test
    void data_zero_vira_null_na_propria_consulta() {
        String sql = OfUtil.dataSql("p.DTCADASTRO");
        assertTrue(sql.contains("NULLIF"), "sem NULLIF o 0000-00-00 chega ao driver: " + sql);
        assertTrue(sql.contains("'0000-00-00'"), "a data zero tem de estar no NULLIF: " + sql);
        assertTrue(sql.contains("p.DTCADASTRO"), "a coluna sumiu da expressao: " + sql);
    }

    @Test
    void inteiro_le_codigo_ibge_como_texto() {
        assertEquals(3543402, OfUtil.inteiro("3543402"));
        assertEquals(0, OfUtil.inteiro(null));
        assertEquals(0, OfUtil.inteiro(""));
        assertEquals(0, OfUtil.inteiro("12345678901234"));   // longo demais para int
    }
}

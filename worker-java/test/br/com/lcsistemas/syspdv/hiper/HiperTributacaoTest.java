package br.com.lcsistemas.syspdv.hiper;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * A tributação de ICMS do HIPER — o que o produto leva para o LC.
 *
 * <p><b>O defeito que isto fecha.</b> Até 17/11/2026 o {@code HiperProdutoStep} não gravava
 * {@code id_cst}, {@code id_cfop} nem {@code trib_icmsaliqsaida}. Sem esses três campos o
 * {@code GrupoTributacaoStep} colapsa a loja inteira num grupo só — foi o mesmo defeito achado
 * na planilha do SEBRAE em 16/11/2026, onde 38 grupos viravam 1.
 *
 * <p><b>Os números são da base real</b> (COMERCIAL DIAS, 1.150 produtos, medida em 17/11/2026):
 * 593 produtos com CST 60 / CSOSN 500 / 0% (substituição tributária), 458 com CST 00 / CSOSN 102
 * / 19%, 8 com CST 40 / CSOSN 102 / 0%, e <b>91 sem regra própria</b>, que caem na regra padrão
 * da UF.
 *
 * <p>Os ids de {@code lc_sistemas.cst} usados aqui são os do {@code banco_novo.sql}: tabela A
 * (regime NORMAL) 00=1, 40=5, 41=6, 60=9 · tabela B (SIMPLES) 102=15, 300=20, 500=22, 900=23.
 */
class HiperTributacaoTest {

    private static Map<String, Integer> cstDoLc() {
        Map<String, Integer> m = new HashMap<String, Integer>();
        m.put("A|00", 1); m.put("A|10", 2); m.put("A|20", 3); m.put("A|30", 4);
        m.put("A|40", 5); m.put("A|41", 6); m.put("A|50", 7); m.put("A|51", 8);
        m.put("A|60", 9); m.put("A|90", 12);
        m.put("B|90", 13); m.put("B|101", 14); m.put("B|102", 15); m.put("B|103", 16);
        m.put("B|300", 20); m.put("B|400", 21); m.put("B|500", 22); m.put("B|900", 23);
        return m;
    }

    private static HiperTributacao comRegras(boolean simples, HiperTributacao.Regra padrao,
                                             Object... paresIdRegra) {
        Map<String, HiperTributacao.Regra> m = new HashMap<String, HiperTributacao.Regra>();
        for (int i = 0; i < paresIdRegra.length; i += 2) {
            m.put((String) paresIdRegra[i], (HiperTributacao.Regra) paresIdRegra[i + 1]);
        }
        return HiperTributacao.paraTeste(m, padrao, simples, cstDoLc());
    }

    /** As três combinações que existem na base real, no regime SIMPLES. */
    @Test
    void simples_usa_o_csosn_da_origem() {
        HiperTributacao t = comRegras(true, null,
            "1", new HiperTributacao.Regra("60", "500", 0.0),    // 593 produtos
            "2", new HiperTributacao.Regra("00", "102", 19.0),   // 458 produtos
            "3", new HiperTributacao.Regra("40", "102", 0.0));   // 8 produtos

        HiperTributacao.Resultado st = t.resolver("1");
        assertEquals(Integer.valueOf(22), st.idCst, "CSOSN 500");
        assertEquals(HiperTributacao.CFOP_ST, st.idCfop, "ST leva CFOP 355");
        assertEquals(0.0, st.aliquotaIcms, 0.0001, "ICMS já retido: 0%");

        HiperTributacao.Resultado tributado = t.resolver("2");
        assertEquals(Integer.valueOf(15), tributado.idCst, "CSOSN 102");
        assertEquals(HiperTributacao.CFOP_NORMAL, tributado.idCfop);
        assertEquals(19.0, tributado.aliquotaIcms, 0.0001,
            "a alíquota vem da origem — é ela que separa os grupos de tributação");

        assertEquals(Integer.valueOf(15), t.resolver("3").idCst, "CST 40 com CSOSN 102 segue o CSOSN");
    }

    /** O mesmo produto, se o cliente for regime NORMAL, vale pelo CST. */
    @Test
    void normal_usa_o_cst_da_origem() {
        HiperTributacao t = comRegras(false, null,
            "1", new HiperTributacao.Regra("60", "500", 0.0),
            "2", new HiperTributacao.Regra("00", "102", 19.0),
            "3", new HiperTributacao.Regra("40", "102", 0.0));

        assertEquals(Integer.valueOf(9), t.resolver("1").idCst, "CST 60");
        assertEquals(HiperTributacao.CFOP_ST, t.resolver("1").idCfop);
        assertEquals(Integer.valueOf(1), t.resolver("2").idCst, "CST 00");
        assertEquals(HiperTributacao.CFOP_NORMAL, t.resolver("2").idCfop);
        assertEquals(19.0, t.resolver("2").aliquotaIcms, 0.0001);
        assertEquals(Integer.valueOf(5), t.resolver("3").idCst, "CST 40");
    }

    /**
     * A origem guarda NÚMERO: o CST 00 chega como 0. Sem o zero à esquerda o join com
     * {@code codigotributario} não casa e todo produto tributado integralmente cairia no
     * default — 458 produtos nesta base.
     */
    @Test
    void o_zero_a_esquerda_que_a_origem_perde() {
        assertEquals("00", HiperTributacao.normalizar("0"));
        assertEquals("01", HiperTributacao.normalizar("1"));
        assertEquals("60", HiperTributacao.normalizar("60"));
        assertEquals("500", HiperTributacao.normalizar("500"));
        assertEquals("", HiperTributacao.normalizar(null));

        HiperTributacao t = comRegras(false, null, "1", new HiperTributacao.Regra("0", "", 19.0));
        assertEquals(Integer.valueOf(1), t.resolver("1").idCst, "0 é o CST 00, não um código solto");
    }

    /**
     * O de-para defensivo do script do setor: base que guardou o código do OUTRO regime na
     * coluna. Não acontece no COMERCIAL DIAS (os valores são 0, 40 e 60), mas é a regra escrita
     * e é o que protege o próximo cliente.
     */
    @Test
    void codigo_do_outro_regime_na_coluna_errada() {
        assertEquals("60", HiperTributacao.deParaNormal("500"), "CSOSN 500 vira CST 60");
        assertEquals("41", HiperTributacao.deParaNormal("400"), "CSOSN 400 vira CST 41");
        assertEquals("00", HiperTributacao.deParaNormal("102"), "CSOSN 102 vira CST 00");
        assertEquals("00", HiperTributacao.deParaNormal(""), "sem código: tributado integralmente");

        assertEquals("102", HiperTributacao.deParaSimples("0", ""));
        assertEquals("102", HiperTributacao.deParaSimples("10", ""));
        assertEquals("102", HiperTributacao.deParaSimples("20", ""));
        assertEquals("300", HiperTributacao.deParaSimples("40", ""), "isento/imune");
        assertEquals("300", HiperTributacao.deParaSimples("51", ""));
        assertEquals("500", HiperTributacao.deParaSimples("60", ""), "ST do CST vira ST do CSOSN");
        assertEquals("900", HiperTributacao.deParaSimples("90", ""));
        assertEquals("102", HiperTributacao.deParaSimples("", "00"),
            "sem CSOSN, o CST entra no lugar e cai no default do Simples");
    }

    /**
     * Os 91 produtos (de 1.150) que não têm regra própria caem na regra PADRÃO da UF — que é a
     * tabela que o próprio Hiper usa para isso. Sem ela iriam com 0% de ICMS, que é o oposto do
     * que a loja cobra.
     */
    @Test
    void produto_sem_regra_propria_cai_na_padrao_da_uf() {
        HiperTributacao.Regra padrao = new HiperTributacao.Regra("00", "", 12.0);
        HiperTributacao t = comRegras(true, padrao, "1", new HiperTributacao.Regra("60", "500", 0.0));

        HiperTributacao.Resultado r = t.resolver("999");   // produto sem linha na personalizada
        assertEquals(Integer.valueOf(15), r.idCst, "CST 00 no Simples é o CSOSN 102");
        assertEquals(HiperTributacao.CFOP_NORMAL, r.idCfop);
        assertEquals(12.0, r.aliquotaIcms, 0.0001, "a alíquota da regra padrão, não zero");
    }

    /** Sem regra própria E sem regra padrão: o default do regime, nunca nulo. */
    @Test
    void sem_regra_nenhuma_vale_o_default_do_regime() {
        HiperTributacao.Resultado simples = comRegras(true, null).resolver("1");
        assertEquals(Integer.valueOf(15), simples.idCst, "CSOSN 102");
        assertEquals(HiperTributacao.CFOP_NORMAL, simples.idCfop);
        assertEquals(0.0, simples.aliquotaIcms, 0.0001);

        HiperTributacao.Resultado normal = comRegras(false, null).resolver("1");
        assertEquals(Integer.valueOf(1), normal.idCst, "CST 00");
        assertNotNull(normal.idCst, "nunca devolve CST nulo — o produto tem de ter situação");
    }

    /**
     * Código que não existe na tabela do LC não pode derrubar o produto nem deixá-lo sem
     * situação: cai no default do regime, como o script manda.
     */
    @Test
    void codigo_desconhecido_cai_no_default_sem_quebrar() {
        HiperTributacao t = comRegras(true, null, "1", new HiperTributacao.Regra("77", "777", 5.0));
        HiperTributacao.Resultado r = t.resolver("1");
        assertEquals(Integer.valueOf(15), r.idCst, "777 não existe na tabela B: vira 102");
        assertEquals(5.0, r.aliquotaIcms, 0.0001, "mas a alíquota medida continua valendo");
    }
}

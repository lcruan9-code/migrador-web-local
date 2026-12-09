package br.com.lcsistemas.syspdv.excel.step;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * A regra do par <b>uTrib + qTrib</b> na importação por planilha.
 *
 * <h3>O defeito que estes testes travam</h3>
 * Até 08/12/2026 o {@code ExcelProdutoStep} gravava {@code trib_unidadetributavel} sempre —
 * com {@code 'UN'} fixo quando a planilha não trazia a coluna — e <b>nunca</b> gravava
 * {@code trib_fatorunidade}, que nem estava na lista do INSERT. O
 * {@code ExcelAjusteGeralStep} então zerava o fator. Resultado: <b>todo</b> produto migrado
 * por Excel saía com unidade tributável preenchida e fator 0.
 *
 * <p>Na NF-e o {@code qTrib} sai de {@code qCom × trib_fatorunidade}. Fator 0 com unidade
 * preenchida gera {@code qTrib = 0}, e a SEFAZ rejeita a nota. O operador reportou isso a
 * partir do campo em 08/12/2026 e decidiu: <b>sem quantidade, sem unidade</b>.
 *
 * <p>Sem estes testes a regressão é silenciosa — o INSERT não reclama, a migração termina
 * com erros=0, e o problema só aparece na primeira nota que a loja tenta emitir.
 */
class ExcelUnidadeTributavelTest {

    private static Map<String, String> linha(String unidade, String qtd) {
        Map<String, String> r = new HashMap<String, String>();
        if (unidade != null) r.put("unidade_tributavel", unidade);
        if (qtd != null) r.put("qtd_tributavel", qtd);
        return r;
    }

    // ── O fator ───────────────────────────────────────────────────────────────

    /** Coluna ausente ou vazia não é fator zero: é ausência de informação. */
    @Test
    void sem_coluna_de_quantidade_nao_ha_fator() {
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", null)));
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "")));
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "   ")));
    }

    /**
     * Zero e negativo devolvem {@code null}, não o próprio número.
     *
     * <p><b>Contraintuitivo:</b> guardar o 0 pareceria mais fiel à planilha. Mas 0 gravado
     * fica indistinguível de um fator legítimo e leva a unidade junto — que é exatamente a
     * nota rejeitada. Nulo faz a unidade cair junto, que é a regra do par.
     */
    @Test
    void fator_zero_ou_negativo_nao_vale() {
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "0")));
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "0,00")));
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "-1")));
    }

    /** Texto que não é número também não vira fator. */
    @Test
    void texto_nao_vira_fator() {
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "N/A")));
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "-")));
    }

    /** Número válido passa, inclusive com vírgula decimal pt-BR e fracionário. */
    @Test
    void fator_valido_passa() {
        assertEquals(1.0,   ExcelProdutoStep.fatorUnidadeTributavel(linha("UN", "1")).doubleValue(),   0.0001);
        assertEquals(12.0,  ExcelProdutoStep.fatorUnidadeTributavel(linha("UN", "12")).doubleValue(),  0.0001);
        assertEquals(0.5,   ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "0,5")).doubleValue(), 0.0001);
        assertEquals(1.25,  ExcelProdutoStep.fatorUnidadeTributavel(linha("KG", "1.25")).doubleValue(), 0.0001);
    }

    // ── A unidade só sai acompanhada ──────────────────────────────────────────

    /**
     * O caso do defeito: planilha com a unidade mapeada e sem quantidade nenhuma. A unidade
     * tem de sair VAZIA — decisão do operador em 08/12/2026.
     */
    @Test
    void unidade_sem_quantidade_nao_e_migrada() {
        Map<String, String> r = linha("KG", null);
        assertNull(ExcelProdutoStep.fatorUnidadeTributavel(r));
        assertEquals("", ExcelProdutoStep.unidadeTributavel(r, null));
    }

    /** Com fator válido, a unidade vai como está na planilha. */
    @Test
    void unidade_com_quantidade_e_migrada() {
        Map<String, String> r = linha("kg", "0,5");
        Double f = ExcelProdutoStep.fatorUnidadeTributavel(r);
        assertNotNull(f);
        assertEquals("KG", ExcelProdutoStep.unidadeTributavel(r, f));
    }

    /**
     * Não existe mais o default {@code 'UN'}: planilha sem a coluna da unidade não ganha
     * unidade inventada, mesmo que alguém tenha informado uma quantidade. Adivinhar a
     * unidade fiscal é o tipo de palpite que vira rejeição na SEFAZ.
     */
    @Test
    void sem_coluna_de_unidade_nao_se_inventa_unidade() {
        Map<String, String> r = linha(null, "1");
        assertEquals("", ExcelProdutoStep.unidadeTributavel(r, Double.valueOf(1)));
    }

    /** Fator zero derruba a unidade pelo mesmo caminho do fator ausente. */
    @Test
    void fator_zero_derruba_a_unidade() {
        Map<String, String> r = linha("KG", "0");
        assertEquals("", ExcelProdutoStep.unidadeTributavel(r, ExcelProdutoStep.fatorUnidadeTributavel(r)));
    }

    /** Espaço em volta da sigla não impede a migração, e a sigla sobe para maiúscula. */
    @Test
    void sigla_com_espaco_e_minuscula_normaliza() {
        Map<String, String> r = linha("  un  ", "2");
        assertEquals("UN", ExcelProdutoStep.unidadeTributavel(r, Double.valueOf(2)));
    }
}

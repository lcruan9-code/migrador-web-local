package br.com.lcsistemas.syspdv.hos.step;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * As regras que só o HOS tem — e as três armadilhas que esta origem prepara.
 *
 * <p>Medições citadas: base da BENDITA FARMA, {@code CADASTRO.FDB}, 10/11/2026.
 */
class HosRegrasTest {

    // ── 1. Código é DOUBLE, e isso estraga código de barras ──────────────────

    /**
     * <b>A armadilha principal do sistema.</b> {@code COD_BARRA} é DOUBLE PRECISION. Lido
     * como texto, o EAN-13 {@code 7896026170635} volta {@code "7.896026170635E12"} — o
     * produto chega ao LC com um código que não bipa em caixa nenhum. São 63.408 produtos
     * com código de barras nesta base.
     */
    @Test
    void codigo_de_barras_nao_pode_virar_notacao_cientifica() {
        assertEquals("7896026170635", HosUtil.numeroDe(Double.valueOf(7.896026170635E12)));
        assertEquals("7898560664311", HosUtil.numeroDe(Double.valueOf(7.898560664311E12)));
        // E o que o getString devolveria, para deixar o defeito à vista:
        assertEquals("7.896026170635E12", String.valueOf(7.896026170635E12));
    }

    /** EAN-8 e código interno curto não podem ganhar nem perder dígito. */
    @Test
    void numero_pequeno_atravessa_inteiro() {
        assertEquals("78901919", HosUtil.numeroDe(Double.valueOf(78901919d)));
        assertEquals("6", HosUtil.numeroDe(Double.valueOf(6d)));
        assertEquals("147280", HosUtil.numeroDe(Integer.valueOf(147280)));
    }

    /**
     * Zero é como esta origem grava "não tem" — 2.409 produtos estão assim no código de
     * barras. Vira vazio, e não o texto "0", que o LC trataria como um código de verdade.
     */
    @Test
    void zero_e_nulo_viram_vazio() {
        assertEquals("", HosUtil.numeroDe(Double.valueOf(0d)));
        assertEquals("", HosUtil.numeroDe(null));
    }

    // ── 2. CEST perde o zero à esquerda ───────────────────────────────────────

    /**
     * {@code CODIGO_CEST} também é DOUBLE, então {@code 0300504} está gravado {@code 300504}
     * — 11 produtos na base medida. Sem o zero de volta, nenhum deles casa com a tabela CEST,
     * que guarda os 7 dígitos.
     */
    @Test
    void cest_de_seis_digitos_recupera_o_zero() {
        assertEquals("0300504", HosUtil.cest7("300504"));
        assertEquals("0100100", HosUtil.cest7("100100"));
    }

    /** Quem já tem 7 dígitos passa intacto: são 1.507 produtos. */
    @Test
    void cest_de_sete_digitos_fica_como_esta() {
        assertEquals("0300504", HosUtil.cest7("0300504"));
        assertEquals("2806400", HosUtil.cest7("2806400"));
    }

    /**
     * Os marcadores de "sem CEST" da origem ({@code 0} e {@code 0000000}) não viram CEST.
     *
     * <p>E, principalmente: <b>valor com menos de 6 dígitos também não</b>. Completar
     * {@code 17097} até sete daria {@code 0017097} — um código fiscal que ninguém cadastrou.
     * Este caso existe na base medida, junto com outros 9 que não casam com a tabela CEST da
     * origem. Ficar sem CEST é o resultado certo; inventar um não é.
     */
    @Test
    void o_que_nao_e_cest_nao_vira_cest() {
        assertEquals("", HosUtil.cest7("0"));
        assertEquals("", HosUtil.cest7("0000000"));
        assertEquals("", HosUtil.cest7(""));
        assertEquals("", HosUtil.cest7(null));
        assertEquals("", HosUtil.cest7("17097"));      // 5 digitos: nao se completa
        assertEquals("", HosUtil.cest7("13005040"));   // 8 digitos: nao e' CEST
    }

    /**
     * Já um valor de 7 dígitos é CEST pela forma, mesmo que não exista na tabela da origem —
     * {@code 1300504} é um desses. Entra como está: quem decide se o código vale é a SEFAZ,
     * não o migrador.
     */
    @Test
    void sete_digitos_entra_mesmo_sem_casar_com_a_tabela_da_origem() {
        assertEquals("1300504", HosUtil.cest7("1300504"));
    }

    // ── 3. Balcão não se migra, mas cliente de verdade sim ───────────────────

    /** Os três cadastros de balcão medidos na base — o LC já traz o dele (contrato §5). */
    @Test
    void os_tres_balcoes_da_base_ficam_de_fora() {
        assertTrue(HosUtil.ehBalcao("BALCAO"));
        assertTrue(HosUtil.ehBalcao("CONSUMIDOR"));
        assertTrue(HosUtil.ehBalcao("VENDA A PRAZO"));
        // Acento, caixa e espaço sobrando não podem esconder o balcão.
        assertTrue(HosUtil.ehBalcao("  consumidor final "));
        assertTrue(HosUtil.ehBalcao("Balcão"));
    }

    /**
     * <b>A trava que justifica a comparação ser exata.</b> Um {@code startsWith("BALCAO")}
     * apagaria um cliente de verdade chamado "BALCAO DA SORTE" — e o título dele junto.
     */
    @Test
    void cliente_de_verdade_com_nome_parecido_nao_e_balcao() {
        assertFalse(HosUtil.ehBalcao("BALCAO DA SORTE LTDA"));
        assertFalse(HosUtil.ehBalcao("CONSUMIDOR SILVA"));
        assertFalse(HosUtil.ehBalcao("MARIA DA VISTA"));
        assertFalse(HosUtil.ehBalcao(""));
        assertFalse(HosUtil.ehBalcao(null));
    }

    // ── 4. Tributação pelo regime do portal ──────────────────────────────────

    /**
     * Os códigos da origem já são CSOSN: no Simples passam direto. A base só tem dois,
     * 102 (245 linhas) e 500 (27 linhas, a SUBSTITUIÇÃO).
     */
    @Test
    void no_simples_o_codigo_da_origem_passa_direto() {
        assertEquals("102", HosTributacao.codigoSimples("102"));
        assertEquals("500", HosTributacao.codigoSimples("500"));
    }

    /**
     * <b>No Regime Normal são outros códigos</b> (contrato §5: tabela A, nunca as duas em
     * sequência). 500 vira 60 — ICMS já retido por substituição; errar isso faz o PDV cobrar
     * de novo um imposto que já foi pago.
     */
    @Test
    void no_normal_o_csosn_vira_cst() {
        assertEquals("00", HosTributacao.codigoNormal("102"));
        assertEquals("60", HosTributacao.codigoNormal("500"));
        assertEquals("41", HosTributacao.codigoNormal("400"));
    }

    /** Sem alíquota casada, cada regime cai no seu próprio padrão. */
    @Test
    void sem_codigo_cada_regime_cai_no_seu_padrao() {
        assertEquals("102", HosTributacao.codigoSimples(""));
        assertEquals("00",  HosTributacao.codigoNormal(""));
    }

    /** O CFOP acompanha o CST: 355 onde há substituição, 289 no resto (contrato §5). */
    @Test
    void cfop_acompanha_a_substituicao_tributaria() {
        assertEquals(355, HosTributacao.resolverCfop("500"));
        assertEquals(355, HosTributacao.resolverCfop("60"));
        assertEquals(289, HosTributacao.resolverCfop("102"));
        assertEquals(289, HosTributacao.resolverCfop(""));
    }

    // ── 5. A alíquota está escrita dentro do texto ───────────────────────────

    /**
     * <b>O que o script do setor não leva.</b> {@code trib_icmsaliqsaida} é a coluna por que
     * o {@code GrupoTributacaoStep} agrupa: sem ela os 65.817 produtos caem num grupo só, com
     * ICMS 0%, e o PDV do cliente para de cobrar o imposto. A alíquota está escrita na
     * própria descrição da origem.
     */
    @Test
    void a_aliquota_sai_do_texto_da_origem() {
        assertEquals(18.0,  HosTributacao.aliquotaIcms("ICMS 18%"), 0.0001);
        assertEquals(7.0,   HosTributacao.aliquotaIcms("ICMS 07%"), 0.0001);
        assertEquals(17.50, HosTributacao.aliquotaIcms("ICMS 17,50%"), 0.0001);
        assertEquals(12.0,  HosTributacao.aliquotaIcms("ICMS 12%"), 0.0001);
    }

    /**
     * As três descrições sem percentual valem 0 — e é o certo: nas duas primeiras não há
     * imposto, e na substituição ele já foi retido antes.
     */
    @Test
    void descricao_sem_percentual_vale_zero() {
        assertEquals(0.0, HosTributacao.aliquotaIcms("ISENTO"), 0.0001);
        assertEquals(0.0, HosTributacao.aliquotaIcms("NÃO INCIDENTE"), 0.0001);
        assertEquals(0.0, HosTributacao.aliquotaIcms("SUBSTITUIÇÃO"), 0.0001);
        assertEquals(0.0, HosTributacao.aliquotaIcms(""), 0.0001);
        assertEquals(0.0, HosTributacao.aliquotaIcms(null), 0.0001);
    }

    // ── 6. Clone de código de barras não duplica estoque ─────────────────────

    /**
     * <b>Defeito pego pela prova contra a base real em 10/11/2026.</b> Um produto com mais de
     * um código de barras vira várias linhas no LC, e cada linha conta no inventário. Com o
     * clone levando o saldo junto, o destino fechou com <b>1.017 unidades a mais</b> do que a
     * origem tem, em só 15 linhas de clone.
     *
     * <p>Mesma regra do OURO FARMA e do VELO: o saldo pertence a uma linha só.
     */
    @Test
    void clone_de_codigo_de_barras_nasce_sem_estoque() {
        assertEquals(37.0, HosUtil.estoqueDaLinha(37.0, true), 0.0001);
        assertEquals(0.0,  HosUtil.estoqueDaLinha(37.0, false), 0.0001);
    }

    // ── 7. Telefone de mentira não vira cadastro ─────────────────────────────

    /**
     * O HOS preenche telefone que não existe com zeros e com {@code 0} — 23 dos 69
     * fornecedores da base estão assim. Gravar isso enche o LC de telefone falso, que o
     * operador só descobre ao ligar.
     */
    @Test
    void telefone_so_de_zero_e_marcador_e_nao_telefone() {
        assertEquals("", HosUtil.telefoneOuVazio("(00)00000-0000"));
        assertEquals("", HosUtil.telefoneOuVazio("0"));
        assertEquals("", HosUtil.telefoneOuVazio("000000"));
        assertEquals("", HosUtil.telefoneOuVazio(""));
        assertEquals("", HosUtil.telefoneOuVazio(null));
    }

    /** Telefone de verdade atravessa — inclusive os dois formatos que a base mistura. */
    @Test
    void telefone_de_verdade_atravessa() {
        assertEquals("(75)9981-4219",  HosUtil.telefoneOuVazio("(75)9981-4219"));
        assertEquals("(75)99986-7243", HosUtil.telefoneOuVazio("(75)99986-7243"));
    }

    // ── 8. Origem do produto vem da base, não de uma medição antiga ──────────────

    /**
     * <b>O que eu tinha errado e a comparação com o script pegou.</b> Eu fixava {@code "0"}
     * porque {@code ORIGEM_CST} vale 0 nos 65.817 produtos da BENDITA FARMA. O HOS tem 10
     * migrações no catálogo: na primeira farmácia com produto importado, a origem existe na
     * base e sair "nacional" é informação fiscal errada — e errada em silêncio, porque
     * nenhuma conferência olha coluna que sempre teve o mesmo valor.
     */
    @Test
    void origem_do_produto_atravessa_quando_e_valida() {
        assertEquals("0", HosUtil.origemProduto(0));   // nacional
        assertEquals("1", HosUtil.origemProduto(1));   // importação direta
        assertEquals("2", HosUtil.origemProduto(2));   // mercado interno, importado
        assertEquals("8", HosUtil.origemProduto(8));   // último código válido
    }

    /**
     * Fora da faixa cai em nacional — mesma saída do script do setor, que descarta o que tem
     * mais de um dígito. Vale porque nesta origem a coluna às vezes recebe um CST inteiro.
     */
    @Test
    void origem_invalida_cai_em_nacional() {
        assertEquals("0", HosUtil.origemProduto(102));
        assertEquals("0", HosUtil.origemProduto(9));
        assertEquals("0", HosUtil.origemProduto(-1));
    }
}

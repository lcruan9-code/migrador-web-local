package br.com.lcsistemas.syspdv.facilsistemas.step;

import java.util.HashMap;
import java.util.Map;

/**
 * Smoke das regras próprias do <b>FACIL SISTEMAS</b>.
 *
 * <p>Cobre o que não dá para conferir por leitura e o que, se quebrar, quebra calado: a
 * leitura do {@code CST_ID} de três dígitos (situação tributária <b>e</b> origem da
 * mercadoria), o de-para dos dois regimes, o CST de PIS/COFINS/IPI que não pode ser cortado
 * pela frente, o código de barras que é numeração interna da loja, e o balcão que não entra
 * no cadastro.
 *
 * <p>Os números citados nas asserções vêm da medição do banco de referência (out/2026,
 * 5.973 produtos) — estão aqui para que uma mudança de regra tenha que encarar o dado real.
 */
public class FacilSistemasSmoke {

    private static int falhas = 0;

    public static void main(String[] args) {
        aFabricaRoteiaOSistema();
        cstIdSeparaOrigemDaSituacao();
        origemDaMercadoria();
        regimeSimplesUsaCsosn();
        cstDeDoisDigitosNaoEhCortadoPelaFrente();
        codigoDeBarras();
        ncmECest();
        balcao();
        telefoneNaoGanhaDddInventado();

        System.out.println(falhas == 0 ? "\nSMOKE OK — regras do FACIL SISTEMAS conformes.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    /**
     * A fábrica entrega o adapter do FACIL, e não a recusa do catálogo.
     *
     * <p>O sistema ficou bloqueado em {@code SEM_VALIDACAO_EM_BANCO_REAL} até a prova contra o
     * banco real (23/10/2026). Promover exige mexer em três lugares — este set, o
     * {@code SISTEMAS} do portal e o {@code sistemasCatalogados.ts} —, e esquecer um deixa o
     * portal e o worker contando histórias diferentes. O {@code GuardaCatalogoSmoke} cobre as
     * duas pontas do catálogo; esta asserção cobre a terceira: que o roteamento existe mesmo.
     */
    private static void aFabricaRoteiaOSistema() {
        br.com.lcsistemas.syspdv.config.MigracaoConfig cfg =
            new br.com.lcsistemas.syspdv.config.MigracaoConfig();
        cfg.setSistema("facilsistemas");
        try {
            java.util.List<br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao> m =
                br.com.lcsistemas.syspdv.adaptador.FabricaMigracao.getMigradores(
                    br.com.lcsistemas.syspdv.versao.VersaoFirebird.DESCONHECIDA,
                    new br.com.lcsistemas.syspdv.core.MigracaoContext(cfg), null, null);
            check(m != null && m.size() == 1, "facilsistemas monta 1 adaptador");
            check(m != null && !m.isEmpty()
                && m.get(0) instanceof br.com.lcsistemas.syspdv.facilsistemas.MigracaoFacilSistemas,
                "facilsistemas -> MigracaoFacilSistemas");
        } catch (RuntimeException e) {
            check(false, "facilsistemas NAO deveria ser recusado: " + e.getMessage());
        }
    }

    /**
     * O {@code CST_ID} tem três dígitos: o primeiro é a origem, os dois últimos a situação.
     *
     * <p>Quem prova é a tabela {@code CST} da própria origem — {@code '100'} é "ESTRANGEIRA -
     * IMPORTACAO DIRETA TRIBUTADA INTEGRALMENTE", ou seja origem 1 + CST 00. Se alguém um dia
     * "simplificar" isto para usar o {@code CST_ID} inteiro, 5.644 produtos nacionais deixam
     * de achar o CST e caem todos no padrão.
     */
    private static void cstIdSeparaOrigemDaSituacao() {
        Map<String, Integer> tabelaA = tabela("00", "20", "40", "41", "60", "90");
        check("00".equals(FsProdutoStep.cstDoCstId("000", tabelaA)), "CST_ID 000 -> CST 00 (3.127 produtos)");
        check("60".equals(FsProdutoStep.cstDoCstId("060", tabelaA)), "CST_ID 060 -> CST 60, a ST (1.583 produtos)");
        check("20".equals(FsProdutoStep.cstDoCstId("020", tabelaA)), "CST_ID 020 -> CST 20 (818 produtos)");
        check("20".equals(FsProdutoStep.cstDoCstId("520", tabelaA)), "CST_ID 520 -> CST 20, origem 5 (114 produtos)");
        check("90".equals(FsProdutoStep.cstDoCstId("090", tabelaA)), "CST_ID 090 -> CST 90 (111 produtos)");
        check("00".equals(FsProdutoStep.cstDoCstId("200", tabelaA)), "CST_ID 200 -> CST 00, origem 2 (90 produtos)");
        check("41".equals(FsProdutoStep.cstDoCstId("041", tabelaA)), "CST_ID 041 -> CST 41 (4 produtos)");
        check("40".equals(FsProdutoStep.cstDoCstId("240", tabelaA)), "CST_ID 240 -> CST 40, origem 2 (3 produtos)");
        // Codigo que a tabela A do destino nao tem cai no padrao, nunca fica sem CST.
        check("00".equals(FsProdutoStep.cstDoCstId("099", tabelaA)), "CST fora da tabela A cai no 00");
        check("00".equals(FsProdutoStep.cstDoCstId("", tabelaA)), "CST_ID vazio cai no 00");
        check("00".equals(FsProdutoStep.cstDoCstId(null, tabelaA)), "CST_ID nulo cai no 00");
    }

    /** A origem da mercadoria: o 1º dígito do {@code CST_ID}, na faixa 0-8 da SEFAZ. */
    private static void origemDaMercadoria() {
        check("0".equals(FsProdutoStep.origemDoCstId("000")), "origem 0 — nacional");
        check("1".equals(FsProdutoStep.origemDoCstId("100")), "origem 1 — importacao direta");
        check("2".equals(FsProdutoStep.origemDoCstId("200")), "origem 2 — adquirida no mercado interno");
        check("5".equals(FsProdutoStep.origemDoCstId("520")), "origem 5 — conteudo de importacao ate 40%");
        check("8".equals(FsProdutoStep.origemDoCstId("820")), "origem 8");
        check("0".equals(FsProdutoStep.origemDoCstId("920")), "digito fora da faixa 0-8 vira 0");
        check("0".equals(FsProdutoStep.origemDoCstId("60")), "CST_ID curto demais nao vira origem 6");
        check("0".equals(FsProdutoStep.origemDoCstId(null)), "CST_ID nulo vira origem 0");
    }

    /**
     * No SIMPLES quem manda é o {@code CSOSN_ID}, e o 500 continua sendo o 500.
     *
     * <p>A base tem 102 (4.389), 500 (1.583) e 900 (1). Se o 500 virasse outra coisa, 1.583
     * produtos de substituição tributária sairiam com o CFOP de venda normal.
     */
    private static void regimeSimplesUsaCsosn() {
        Map<String, Integer> tabelaB = tabela("102", "300", "500", "900");
        check("102".equals(FsProdutoStep.csosnDoScript("102", tabelaB)), "CSOSN 102 preservado");
        check("500".equals(FsProdutoStep.csosnDoScript("500", tabelaB)), "CSOSN 500 preservado — e' a ST");
        check("900".equals(FsProdutoStep.csosnDoScript("900", tabelaB)), "CSOSN 900 preservado");
        check("102".equals(FsProdutoStep.csosnDoScript("", tabelaB)), "CSOSN vazio vira 102 (regra do script)");
        check("102".equals(FsProdutoStep.csosnDoScript(null, tabelaB)), "CSOSN nulo vira 102");
        check("102".equals(FsProdutoStep.csosnDoScript("777", tabelaB)), "CSOSN fora da tabela B cai no 102");
    }

    /**
     * {@code CST_PIS_ID} e companhia são {@code VARCHAR(3)} na origem e {@code varchar(2)} no
     * destino. Cortar pela frente transformaria {@code '099'} em {@code '09'} — outro código.
     */
    private static void cstDeDoisDigitosNaoEhCortadoPelaFrente() {
        check("99".equals(FsUtil.normCstDoisDigitos("099")), "099 -> 99, nao 09");
        check("01".equals(FsUtil.normCstDoisDigitos("001")), "001 -> 01");
        check("49".equals(FsUtil.normCstDoisDigitos("49")), "49 ja' tem dois digitos");
        check("01".equals(FsUtil.normCstDoisDigitos("1")), "1 -> 01, com zero a esquerda");
        check("".equals(FsUtil.normCstDoisDigitos("")), "vazio continua vazio");
        check("".equals(FsUtil.normCstDoisDigitos(null)), "nulo vira vazio");
    }

    /**
     * Código de barras: 8 a 14 dígitos. A base tem 194 produtos com 3 a 6 dígitos, que são
     * numeração interna da loja e no PDV viram leitura errada.
     */
    private static void codigoDeBarras() {
        check("7891528038001".equals(FsUtil.normBarras("7891528038001")), "EAN-13 passa (5.503 produtos)");
        check("".equals(FsUtil.normBarras("1234")), "4 digitos ficam de fora (100 produtos)");
        check("".equals(FsUtil.normBarras("123")), "3 digitos ficam de fora (13 produtos)");
        check("12345678".equals(FsUtil.normBarras("12345678")), "8 digitos passam (91 produtos)");
        check("12345678901234".equals(FsUtil.normBarras("12345678901234")), "14 digitos passam (52 produtos)");
        check("".equals(FsUtil.normBarras("123456789012345")), "15 digitos ficam de fora");
        check("".equals(FsUtil.normBarras("00000000")), "so' zeros vira vazio");
        check("".equals(FsUtil.normBarras(null)), "nulo vira vazio");
    }

    /** NCM só com 8 dígitos, CEST só com 7 — e o zero não vale por preenchimento. */
    private static void ncmECest() {
        check("33061000".equals(FsUtil.normNcm("33061000")), "NCM de 8 digitos passa (5.971 produtos)");
        check("".equals(FsUtil.normNcm("00000000")), "NCM zerado nao vale");
        check("".equals(FsUtil.normNcm("3306100")), "NCM de 7 digitos nao vale");
        check("3306100".equals(FsUtil.normCest("3306100")), "CEST de 7 digitos passa (4.897 produtos)");
        check("".equals(FsUtil.normCest("0")), "CEST '0' nao vale (1 produto)");
        check("".equals(FsUtil.normCest(null)), "CEST nulo nao vale (1.075 produtos)");
    }

    /**
     * O balcão da origem não entra: o LC já traz o seu (contrato seção 5).
     *
     * <p>A comparação é por nome inteiro, nunca por prefixo ou por "contém" — senão
     * "GERALDO JOSE CALDEIRA NETO" (fornecedor 172) sairia do cadastro por causa de "GERAL",
     * e "CONSUMIDORA DE ALIMENTOS" por causa de "CONSUMIDOR".
     */
    private static void balcao() {
        check(FsUtil.ehBalcao("CONSUMIDOR FINAL"), "CONSUMIDOR FINAL e' balcao (cliente 1)");
        check(FsUtil.ehBalcao("SAIDA DE ESTOQUE"), "SAIDA DE ESTOQUE e' balcao (cliente 57)");
        check(FsUtil.ehBalcao("  consumidor final  "), "balcao ignora caixa e espaco");
        check(FsUtil.ehBalcao(""), "nome vazio nao vira cadastro");
        check(!FsUtil.ehBalcao("GERALDO JOSE CALDEIRA NETO"), "GERALDO e' pessoa, nao balcao");
        check(!FsUtil.ehBalcao("GERALDO BANHO E TOSA"), "GERALDO BANHO E TOSA e' cliente de verdade");
        check(!FsUtil.ehBalcao("CONSUMIDORA DE ALIMENTOS LTDA"), "CONSUMIDORA... e' cliente de verdade");
        check(!FsUtil.ehBalcao("ENTRADA DE ESTOQUE"), "ENTRADA DE ESTOQUE fica: e' o fornecedor das compras");
    }

    /**
     * O telefone entra como a origem tem. O script do setor completaria com o DDD 61
     * (Brasília), que é o default do modelo e não o DDD desta loja (CEPs 299xx, ES).
     */
    private static void telefoneNaoGanhaDddInventado() {
        check("32005010".equals(FsUtil.fone("32005010")), "8 digitos sem DDD continuam 8 digitos");
        check("2732005010".equals(FsUtil.fone("(27) 3200-5010")), "mascara sai, DDD existente fica");
        check("".equals(FsUtil.fone(null)), "nulo vira vazio");
        check(FsUtil.foneSemDdd("32005010"), "8 digitos contam como sem DDD");
        check(FsUtil.foneSemDdd("932005010"), "9 digitos contam como sem DDD");
        check(!FsUtil.foneSemDdd("2732005010"), "10 digitos ja' tem DDD");
    }

    /** Uma tabela de CST do destino, com os códigos que importam para o teste. */
    private static Map<String, Integer> tabela(String... codigos) {
        Map<String, Integer> m = new HashMap<String, Integer>();
        for (int i = 0; i < codigos.length; i++) m.put(codigos[i], Integer.valueOf(i + 1));
        return m;
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }
}

package br.com.lcsistemas.syspdv.whitelabel.step;

import br.com.lcsistemas.syspdv.whitelabel.EsquemaWhitelabel;
import br.com.lcsistemas.syspdv.whitelabel.MarcaWhitelabel;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Fixa as regras do motor white-label — o que 29 marcas passaram a depender.
 *
 * <p>Os dois casos que este smoke existe para travar:
 * <ul>
 *   <li><b>A lista fixa de colunas voltar ao SELECT.</b> Era o que impedia uma base Mastersys
 *       de rodar no motor do ATHENAS: {@code precoatacado1} existe em 6 dos 27 scripts, e o
 *       SELECT pedia essa coluna sempre.</li>
 *   <li><b>A tributação voltar a decidir por heurística.</b> O regime vem do portal; deixar o
 *       {@code csosn} preenchido vencer sozinho dá tributação de Simples em empresa do Normal —
 *       erro que só aparece na emissão da nota, meses depois.</li>
 * </ul>
 *
 * <p>Testa funções puras e o texto do SQL montado: é isso que decide, e dá para verificar sem
 * banco nenhum.
 */
public class WhitelabelSmoke {

    private static int falhas = 0;

    public static void main(String[] args) {
        oRegistroDeMarcas();
        aProjecaoAdaptativa();
        oSelectMontadoNasDuasBases();
        aEscadaDePrecos();
        aTributacaoPeloRegime();
        oCsosnNormalizado();
        oCodigoDeBarras();
        oClienteBalcao();
        aUnidadeLixo();

        System.out.println(falhas == 0
            ? "\nSMOKE OK — motor white-label conforme.\n"
            : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    // ── Registro ─────────────────────────────────────────────────────────────

    private static void oRegistroDeMarcas() {
        System.out.println("=== registro de marcas ===");
        check(MarcaWhitelabel.contem("mastersys"), "mastersys e' white-label");
        check(MarcaWhitelabel.contem("athenas"),
              "athenas continua roteada (foi absorvida, nao removida)");
        check(MarcaWhitelabel.contem("MASTERSYS"), "chave e' case-insensitive");
        check(!MarcaWhitelabel.contem("gestores"), "gestores NAO e' white-label");
        check(!MarcaWhitelabel.contem("hiper"), "hiper NAO e' white-label");
        check(!MarcaWhitelabel.contem(null), "null nao quebra");
        check(MarcaWhitelabel.todas().size() >= 29,
              "as 29 marcas levantadas continuam registradas (tem " + MarcaWhitelabel.todas().size() + ")");
    }

    // ── Projeção ─────────────────────────────────────────────────────────────

    private static EsquemaWhitelabel esquemaCom(String tabela, String... cols) {
        Map<String, Set<String>> m = new HashMap<String, Set<String>>();
        m.put(tabela, new HashSet<String>(Arrays.asList(cols)));
        return EsquemaWhitelabel.paraTeste(m);
    }

    private static void aProjecaoAdaptativa() {
        System.out.println("\n=== projecao adaptativa ===");
        EsquemaWhitelabel e = esquemaCom(EsquemaWhitelabel.T_PRODUTO, "codigo", "precovenda");

        eq("codigo AS p_codigo", e.texto(EsquemaWhitelabel.T_PRODUTO, "p_codigo", "codigo"),
           "coluna existente entra pelo nome");
        eq("CAST(NULL AS VARCHAR(1)) AS p_nada", e.texto(EsquemaWhitelabel.T_PRODUTO, "p_nada", "naoexiste"),
           "texto ausente vira NULL TIPADO (NULL solto o Firebird recusa)");
        eq("CAST(NULL AS DOUBLE PRECISION) AS p_x", e.numero(EsquemaWhitelabel.T_PRODUTO, "p_x", "naoexiste"),
           "numero ausente vira NULL tipado");
        eq("CAST(NULL AS DATE) AS p_d", e.data(EsquemaWhitelabel.T_PRODUTO, "p_d", "naoexiste"),
           "data ausente vira NULL tipado");
        eq("precovenda AS p_venda", e.numero(EsquemaWhitelabel.T_PRODUTO, "p_venda", "naoexiste", "precovenda"),
           "usa o primeiro candidato que existe, nao o primeiro da lista");
        check(e.qual(EsquemaWhitelabel.T_PRODUTO, "CODIGO") != null, "comparacao e' case-insensitive");
        check(!e.temTabela(EsquemaWhitelabel.T_RECEBER), "tabela nao declarada conta como ausente");
        check(e.incompleto(), "base sem todas as tabelas e' marcada incompleta (vira WARNING no log)");
    }

    private static void oSelectMontadoNasDuasBases() {
        System.out.println("\n=== o SELECT montado ===");
        // Base "antiga" tipo ATHENAS e base tipo MASTERSYS: o mesmo codigo monta as duas.
        EsquemaWhitelabel athenas = esquemaCom(EsquemaWhitelabel.T_PRODUTO,
            "codigo", "produto", "precocusto", "precovenda", "precoatacado1", "precovenda2");
        EsquemaWhitelabel master = esquemaCom(EsquemaWhitelabel.T_PRODUTO,
            "codigo", "produto", "precocusto", "precovenda", "precovenda1", "precovenda2", "customedio");

        for (int i = 0; i < 2; i++) {
            EsquemaWhitelabel e = (i == 0) ? athenas : master;
            String rot = (i == 0) ? "athenas" : "master";
            String sql = "SELECT " + EsquemaWhitelabel.lista(
                e.texto(EsquemaWhitelabel.T_PRODUTO, "p_codigo", "codigo"),
                e.numero(EsquemaWhitelabel.T_PRODUTO, "p_custo", "precocusto"),
                e.numero(EsquemaWhitelabel.T_PRODUTO, "p_med", "customedio")) + " FROM C000025";

            check(!sql.contains(", ,") && !sql.contains("SELECT ,"), rot + ": sem virgula solta");
            check(!sql.contains("AS  FROM") && !sql.endsWith("AS"), rot + ": sem apelido vazio");
            check(sql.contains(" FROM C000025"), rot + ": FROM preservado");
            check(sql.indexOf("AS p_med") > 0, rot + ": campo ausente ainda e' projetado com apelido");
        }
        // O ponto que quebrava: pedir precoatacado1 numa base que nao tem.
        String sel = master.numero(EsquemaWhitelabel.T_PRODUTO, "pv2", "precoatacado1");
        check(sel.startsWith("CAST(NULL"),
              "base sem precoatacado1 nao pede a coluna — era esse SELECT que quebrava");
    }

    // ── Escada de preços ─────────────────────────────────────────────────────

    private static void aEscadaDePrecos() {
        System.out.println("\n=== escada de precos ===");
        EsquemaWhitelabel athenas = esquemaCom(EsquemaWhitelabel.T_PRODUTO,
            "precovenda", "precoatacado1", "precovenda2", "precovenda3");
        List<String> ea = WlProdutoStep.escadaDisponivel(athenas);
        eq("[precoatacado1, precovenda2, precovenda3]", ea.toString(),
           "base tipo athenas: atacado1 assume o 2o preco (como o script fazia)");

        EsquemaWhitelabel master = esquemaCom(EsquemaWhitelabel.T_PRODUTO,
            "precovenda", "precovenda1", "precovenda2", "precovenda3");
        List<String> em = WlProdutoStep.escadaDisponivel(master);
        eq("[precovenda1, precovenda2, precovenda3]", em.toString(),
           "base tipo mastersys: precovenda1 assume o 2o preco (como o script fazia)");

        EsquemaWhitelabel ambos = esquemaCom(EsquemaWhitelabel.T_PRODUTO,
            "precovenda", "precovenda1", "precoatacado1");
        eq("[precovenda1, precoatacado1]", WlProdutoStep.escadaDisponivel(ambos).toString(),
           "com os dois, precovenda1 tem prioridade");

        EsquemaWhitelabel magra = esquemaCom(EsquemaWhitelabel.T_PRODUTO, "precovenda");
        check(WlProdutoStep.escadaDisponivel(magra).isEmpty(),
              "base so' com preco de venda nao inventa preco extra");
        check(!WlProdutoStep.escadaDisponivel(athenas).contains("precovenda"),
              "o preco de venda base NUNCA entra na escada (viraria preco duplicado)");
    }

    // ── Tributação ───────────────────────────────────────────────────────────

    private static void aTributacaoPeloRegime() {
        System.out.println("\n=== tributacao pelo regime ===");
        // NORMAL le o cst (tirando o digito de origem da frente); SIMPLES le o csosn.
        eq("00", WlProdutoStep.codigoTributario(false, "000", "102"), "NORMAL: cst '000' vira '00'");
        eq("60", WlProdutoStep.codigoTributario(false, "060", "102"), "NORMAL: cst '060' vira '60'");
        eq("102", WlProdutoStep.codigoTributario(true, "000", "102"), "SIMPLES: le o csosn, ignora o cst");
        eq("00", WlProdutoStep.codigoTributario(false, "", ""), "NORMAL sem cst cai em '00'");

        // O caso que o motor do ATHENAS errava: csosn preenchido em empresa do Normal.
        eq("00", WlProdutoStep.codigoTributario(false, "000", "500"),
           "empresa NORMAL com csosn preenchido continua no CST — nao vira Simples");

        eq(WlProdutoStep.CFOP_ST, WlProdutoStep.cfopDe(false, "060", ""),
           "NORMAL com CST 60 (ICMS ja cobrado por ST) vai para CFOP 355");
        eq(WlProdutoStep.CFOP_ST, WlProdutoStep.cfopDe(true, "", "500"),
           "SIMPLES com CSOSN 500 (o equivalente do 60) vai para CFOP 355");
        eq(WlProdutoStep.CFOP_PADRAO, WlProdutoStep.cfopDe(false, "000", ""),
           "CST 00 vai para o CFOP padrao 289");
        eq(WlProdutoStep.CFOP_PADRAO, WlProdutoStep.cfopDe(true, "", "102"),
           "CSOSN 102 vai para o CFOP padrao 289");
        eq(WlProdutoStep.CFOP_PADRAO, WlProdutoStep.cfopDe(false, "061", ""),
           "CST 61 (monofasica de combustivel) NAO e' ST geral — era o id 10 dos scripts velhos");

        eq("07", WlProdutoStep.cstFiscal(""), "PIS/COFINS sem CST cai em 07");
        eq("01", WlProdutoStep.cstFiscal("1"), "PIS/COFINS de um digito e' preenchido a esquerda");
        eq("49", WlProdutoStep.cstFiscal("49"), "PIS/COFINS de dois digitos passa direto");
        eq("0", WlProdutoStep.origem(""), "origem vazia vira nacional (0)");
        eq("3", WlProdutoStep.origem("3"), "origem informada e' respeitada");
    }

    private static void oCsosnNormalizado() {
        System.out.println("\n=== csosn traduzido para o vocabulario do destino ===");
        eq("102", WlProdutoStep.normalizarCsosn(""),     "vazio vira 102");
        eq("102", WlProdutoStep.normalizarCsosn("0"),    "zero vira 102");
        eq("102", WlProdutoStep.normalizarCsosn(null),   "null vira 102");
        eq("500", WlProdutoStep.normalizarCsosn("60"),   "60 vira 500");
        eq("500", WlProdutoStep.normalizarCsosn("5405"), "5405 vira 500");
        eq("400", WlProdutoStep.normalizarCsosn("41"),   "41 vira 400");
        eq("102", WlProdutoStep.normalizarCsosn("102"),  "102 passa direto");
        eq("202", WlProdutoStep.normalizarCsosn("202"),  "codigo desconhecido passa direto");
    }

    // ── Produto: código de barras ────────────────────────────────────────────

    private static void oCodigoDeBarras() {
        System.out.println("\n=== codigo de barras ===");
        eq("789", WlProdutoStep.semZeros("000789"), "zeros a esquerda somem na comparacao");
        eq("0", WlProdutoStep.semZeros("0000"), "so-zeros vira 0, nao vazio");
        eq("0", WlProdutoStep.semZeros(""), "vazio nao quebra");
        check(WlProdutoStep.semZeros("00123").equals(WlProdutoStep.semZeros("123")),
              "barra igual ao codigo e' detectada apesar dos zeros — senao entraria duplicada no LC");
        check(!WlProdutoStep.semZeros("7891234567895").equals(WlProdutoStep.semZeros("123")),
              "EAN de verdade nao e' confundido com o codigo");
    }

    // ── Cliente ──────────────────────────────────────────────────────────────

    private static void oClienteBalcao() {
        System.out.println("\n=== cliente balcao nao migra ===");
        check(WlClienteStep.ehBalcao("CONSUMIDOR FINAL"), "CONSUMIDOR FINAL fica fora");
        check(WlClienteStep.ehBalcao("consumidor final"), "minusculas tambem");
        check(WlClienteStep.ehBalcao("CLIENTE CONSUMIDOR FINAL X"), "variantes com sufixo tambem");
        check(WlClienteStep.ehBalcao("CONSUMIDOR"), "CONSUMIDOR seco fica fora");
        check(WlClienteStep.ehBalcao("CLIENTE FINAL"), "CLIENTE FINAL fica fora");
        check(!WlClienteStep.ehBalcao("CONSUMIDORA MARIA"), "cliente de verdade com nome parecido MIGRA");
        check(!WlClienteStep.ehBalcao("JOAO DA SILVA"), "cliente comum migra");

        eq("11999998888", WlFornecedorStep.primeiroTelefone(14, "", "(11) 99999-8888", "33334444"),
           "pega o primeiro telefone com digitos, pulando o vazio");
        eq("", WlFornecedorStep.primeiroTelefone(14, "", "   ", "-"),
           "sem nenhum digito, devolve vazio em vez de lixo");
    }

    private static void aUnidadeLixo() {
        System.out.println("\n=== unidade ===");
        eq("", WlUnidadeStep.limparUnidade("78"), "resto de digitacao e' descartado");
        eq("", WlUnidadeStep.limparUnidade("%"),  "simbolo solto e' descartado");
        eq("UN", WlUnidadeStep.limparUnidade("un"), "unidade real sobe em maiusculas");
        eq("KG", WlUnidadeStep.limparUnidade(" kg "), "espacos nao contam");
        eq("", WlUnidadeStep.limparUnidade(null), "null nao quebra");
    }

    // ── Verificação ──────────────────────────────────────────────────────────

    private static void eq(Object esperado, Object obtido, String msg) {
        boolean ok = String.valueOf(esperado).equals(String.valueOf(obtido));
        System.out.println((ok ? "  ok    " : "  FALHA ") + msg
            + (ok ? "" : "  (esperava \"" + esperado + "\", veio \"" + obtido + "\")"));
        if (!ok) falhas++;
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok    " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }
}

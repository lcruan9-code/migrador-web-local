package br.com.lcsistemas.syspdv.step;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Validador de GTIN (código de barras) — porta fiel da lógica do programa legado
 * {@code VALIDADOR_GTIN.jar} (LC Sistemas), extraída do bytecode.
 *
 * <p>É um utilitário PURO e sem estado (núcleo, compartilhável entre sistemas): não
 * conecta banco, não muta nada — só responde {@link #valido(String)}. Um código é
 * válido apenas se passar em TODAS as 4 regras (AND):
 * <ol>
 *   <li><b>caractere</b>: só dígitos 0-9 ({@code ^[0-9]+$});</li>
 *   <li><b>comprimento</b>: 8, 12, 13 ou 14 (EAN-8, UPC-A, EAN-13, GTIN-14);</li>
 *   <li><b>dígito verificador</b> (mód-10 GS1): se {@code len==13} → posição par peso 1,
 *       ímpar peso 3; senão (8/12/14) → par peso 3, ímpar peso 1. {@code check = próximo
 *       múltiplo de 10 >= soma, menos soma};</li>
 *   <li><b>prefixo</b>: os 3 primeiros dígitos numa lista fixa de prefixos GS1.</li>
 * </ol>
 *
 * <p>A realocação do código inválido (para codigo/referencia/observacoes) fica no
 * {@code AjusteGeralStep} (pós-processamento de produto). Ver
 * {@code PROMPT_VALIDADOR_GTIN_MIGRADOR_WEB.md} e a memória reference_validador_gtin.
 */
public final class GtinValidator {

    private GtinValidator() {}

    /** Prefixos GS1 válidos (3 dígitos), extraídos do legado — não alterar sem motivo. */
    private static final Set<String> PREFIXOS = carregarPrefixos();

    /** Comprimentos GTIN aceitos. */
    private static boolean comprimentoValido(int len) {
        return len == 8 || len == 12 || len == 13 || len == 14;
    }

    /**
     * True se {@code barras} é um GTIN válido pelas 4 regras GS1 do legado.
     * Não faz limpeza — o chamador deve remover espaços/aspas antes se necessário.
     */
    public static boolean valido(String barras) {
        if (barras == null) return false;
        int len = barras.length();

        // 1. só dígitos
        for (int i = 0; i < len; i++) {
            char ch = barras.charAt(i);
            if (ch < '0' || ch > '9') return false;
        }
        if (len == 0) return false;

        // 2. comprimento
        if (!comprimentoValido(len)) return false;

        // 3. dígito verificador (mód-10 GS1)
        if (!digitoVerificadorOk(barras)) return false;

        // 4. prefixo (3 primeiros dígitos) na lista GS1
        if (len < 3) return false;
        return PREFIXOS.contains(barras.substring(0, 3));
    }

    /**
     * Regra 3 isolada: dígito verificador mód-10 GS1. Assume que {@code barras} já
     * passou pelas regras 1 (só dígitos) e 2 (comprimento).
     */
    private static boolean digitoVerificadorOk(String barras) {
        int len = barras.length();
        int checkInformado = barras.charAt(len - 1) - '0';
        int soma = 0;
        for (int i = 0; i <= len - 2; i++) {
            int digito = barras.charAt(i) - '0';
            int peso;
            if (len == 13) {
                peso = (i % 2 == 0) ? 1 : 3;
            } else {
                peso = (i % 2 == 0) ? 3 : 1;
            }
            soma += digito * peso;
        }
        int arredonda = ((soma + 9) / 10) * 10;   // menor múltiplo de 10 >= soma
        return (arredonda - soma) == checkInformado;
    }

    // =========================================================================
    //  ESCANEÁVEL — regras 1 a 3, sem a lista de prefixos
    // =========================================================================
    /**
     * True se {@code barras} é um GTIN <b>escaneável</b>: passa nas regras 1 (só
     * dígitos), 2 (comprimento 8/12/13/14) e 3 (dígito verificador mód-10 GS1) —
     * mas <b>sem</b> a regra 4 ({@linkplain #valido(String) lista fixa de prefixos}).
     *
     * <p>É este o critério usado pelo {@code AjusteGeralStep} para decidir se o
     * código <b>fica</b> em {@code produto.codigo_barras}. Motivo: a lista de
     * prefixos do legado envelhece (faixas GS1 novas, prefixos de circulação
     * restrita, EAN-8 de uso interno), e um código com comprimento e DV corretos
     * escaneia no PDV independentemente de o prefixo constar da lista. Reprovar
     * por prefixo tirava do campo código que funciona — decisão do Ruan (set/2026).
     *
     * <p>{@link #valido(String)} continua sendo a porta fiel das 4 regras do
     * {@code VALIDADOR_GTIN.jar} e serve para relatório/classificação.
     */
    public static boolean escaneavel(String barras) {
        if (barras == null) return false;
        int len = barras.length();
        if (len == 0) return false;
        for (int i = 0; i < len; i++) {
            char ch = barras.charAt(i);
            if (ch < '0' || ch > '9') return false;
        }
        if (!comprimentoValido(len)) return false;
        return digitoVerificadorOk(barras);
    }

    // =========================================================================
    //  NORMALIZAÇÃO DE ZEROS DE ENCHIMENTO
    // =========================================================================
    /**
     * Remove os zeros de <b>enchimento</b> à esquerda que sistemas antigos gravavam
     * para completar todo código até um comprimento fixo (tipicamente 13), sem
     * apagar os zeros que fazem parte do GTIN de verdade.
     *
     * <p><b>Por que não dá para usar o dígito verificador:</b> no mód-10 da GS1 o
     * peso é aplicado da direita para a esquerda, e zero vezes qualquer peso é zero.
     * Logo um GTIN válido <i>continua válido</i> depois de receber zeros à esquerda —
     * o DV não distingue enchimento de zero real e não serve como critério.
     *
     * <p><b>Critério que funciona — comprimento físico do símbolo.</b> Um leitor só
     * devolve 8 (EAN-8), 12 (UPC-A) ou 13 (EAN-13) dígitos. Então conta-se os dígitos
     * significativos {@code n} (o valor sem nenhum zero à esquerda) e arredonda-se
     * {@code n} <i>para cima</i> no comprimento válido mais próximo; os zeros que
     * sobram até lá são reais, o resto era enchimento:
     * <pre>
     *   n = 13    -> 13   0007891234567895 nao ocorre; 7891234567895 fica intacto
     *   n = 9..12 -> 12   0095188878572 -> 095188878572   (SUCO TAMPICO, UPC-A)
     *   n = 8     ->  8   0000078942653 -> 78942653       (LM FIRST, EAN-8)
     *   n = 1..7  -> cru  0000000000017 -> 17             (id interno: nao e GTIN,
     *                                                      cai na realocação do
     *                                                      AjusteGeralStep)
     *   n = 0     -> ""   0000000000000 -> ""             (sem código de barras)
     * </pre>
     *
     * <p>Só age quando o valor é <b>todo numérico</b>, tem comprimento de enchimento
     * (12, 13 ou 14) e <b>começa com zero</b> — qualquer outra coisa volta intacta.
     * É idempotente: aplicar de novo no resultado não muda nada.
     *
     * @param barras valor cru de {@code produto.codigo_barras} (pode ser nulo)
     * @return o mesmo GTIN no comprimento físico correto, ou o valor original
     *         quando não há enchimento a remover
     */
    public static String normalizar(String barras) {
        if (barras == null) return "";
        String s = barras.trim();
        if (s.isEmpty()) return "";

        int len = s.length();
        // só comprimentos que o enchimento produz; e enchimento sempre começa com '0'
        if (len != 12 && len != 13 && len != 14) return s;
        if (s.charAt(0) != '0') return s;
        for (int i = 0; i < len; i++) {
            char ch = s.charAt(i);
            if (ch < '0' || ch > '9') return s;   // não é numérico: não é enchimento
        }

        int z = 0;
        while (z < len && s.charAt(z) == '0') z++;
        String nucleo = s.substring(z);
        int n = nucleo.length();

        if (n == 0) return "";                    // era só zero: não tem código
        if (n <= 7) return nucleo;                // não existe símbolo com < 8 dígitos

        int alvo = (n <= 8) ? 8 : (n <= 12) ? 12 : (n <= 13) ? 13 : 14;
        StringBuilder sb = new StringBuilder(alvo);
        for (int i = n; i < alvo; i++) sb.append('0');
        return sb.append(nucleo).toString();
    }

    private static Set<String> carregarPrefixos() {
        String raw = "000|002|003|004|005|006|007|008|009|010|011|012|013|014|015|016|017|018|019|020|021|022|023|024|025|026|027|028|029|030|031|032|033|034|035|036|037|038|039|040|041|042|043|044|045|046|047|048|049|050|051|052|053|054|055|056|057|058|059|060|061|062|063|064|065|066|067|068|069|070|071|072|073|074|075|076|077|078|079|080|081|082|083|084|085|086|087|088|089|090|091|092|093|094|095|096|097|098|099|100|101|102|103|104|105|106|107|108|109|110|111|112|113|114|115|116|117|118|119|120|121|122|123|124|125|126|127|128|129|130|131|132|133|134|135|136|137|138|139|200|201|202|203|204|205|206|207|208|209|210|211|212|213|214|215|216|217|218|219|220|221|222|223|224|225|226|227|228|229|230|231|232|233|234|235|236|237|238|239|240|241|242|243|244|245|246|247|248|249|250|251|252|253|254|255|256|257|258|259|260|261|262|263|264|265|266|267|268|269|270|271|272|273|274|275|276|277|278|279|280|281|282|283|284|285|286|287|288|289|290|291|292|293|294|295|296|297|298|299|300|301|302|303|304|305|306|307|308|309|310|311|312|313|314|315|316|322|323|324|325|326|327|328|329|330|331|332|333|334|335|336|337|338|339|340|341|342|343|344|345|346|347|348|349|350|351|352|353|354|355|356|357|358|359|360|361|362|363|364|365|366|367|368|369|370|371|372|373|374|375|376|377|378|379|380|383|385|387|389|400|401|402|403|404|405|406|407|408|409|410|411|412|413|414|415|416|417|418|419|420|421|422|423|424|425|426|427|428|429|430|431|432|433|434|435|436|437|438|439|440|450|451|452|453|454|455|456|457|458|459|490|491|492|493|494|495|496|497|498|499|460|461|462|463|464|465|466|467|468|469|470|471|474|475|476|477|478|479|480|481|482|483|484|485|486|487|488|489|500|501|502|503|504|505|506|507|508|509|520|521|528|529|530|531|535|539|540|541|542|543|544|545|546|547|548|549|560|569|570|571|572|573|574|575|576|577|578|579|590|594|599|600|601|603|604|608|609|611|613|615|616|618|619|620|621|622|623|624|625|626|627|628|629|640|641|642|643|644|645|646|647|648|649|694|695|696|697|698|699|700|701|702|703|704|705|706|707|708|709|729|730|731|732|733|734|735|736|737|738|739|740|741|742|743|744|745|746|750|754|755|759|760|761|762|763|764|765|766|767|768|769|770|771|773|775|777|778|779|780|784|786|789|790|800|801|802|803|804|805|806|807|808|809|810|811|812|813|814|815|816|817|818|819|820|821|822|823|824|825|826|827|828|829|830|831|832|833|834|835|836|837|838|839|840|841|842|843|844|845|846|847|848|849|850|858|859|860|865|867|868|869|870|871|872|873|874|875|876|877|878|879|880|884|885|888|890|893|896|899|900|901|902|903|904|905|906|907|908|909|910|911|912|913|914|915|916|917|918|919|930|931|932|933|934|935|936|937|938|939|940|941|942|943|944|945|946|947|948|949|950|951|955|958|960|961|962|963|964|965|966|967|968|969|977|978|979|980|981|982|983|984|990|991|992|993|994|995|996|997|998|999";
        return new HashSet<>(Arrays.asList(raw.split("\\|")));
    }
}

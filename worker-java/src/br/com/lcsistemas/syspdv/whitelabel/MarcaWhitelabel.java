package br.com.lcsistemas.syspdv.whitelabel;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * As marcas que rodam sobre o mesmo motor white-label (padrão DESTAK/INFORTEC {@code cXXXXXX}).
 *
 * <p><b>Por que uma lista e não 27 pacotes.</b> Levantando os 27 scripts de migração que usam
 * esse padrão, a numeração das tabelas é <b>idêntica em todos</b>: C000017 é sempre grupo,
 * C000025 sempre produto, C000049 sempre receber, e assim por diante. Não há uma marca que
 * chame a mesma coisa por outro número. O que varia é (a) quais entidades o script daquele
 * cliente contemplou e (b) quais colunas opcionais a base tem — e nenhuma das duas é decidida
 * pela marca: são descobertas na origem, em tempo de migração, pelo {@link EsquemaWhitelabel}.
 *
 * <p>Ou seja: <b>não existe código específico por marca</b>. Se existisse, ele viveria aqui e
 * esta classe deixaria de ser uma lista. Enquanto não existir, 27 cópias de 1.200 linhas só
 * garantiriam que uma correção do padrão fosse aplicada 26 vezes e esquecida na 27ª.
 *
 * <p><b>Sobre entidades ausentes no script do cliente.</b> Decisão do Ruan (16/09/2026): um
 * script sem o bloco de contas a pagar quase sempre significa que <i>aquele cliente não pediu</i>,
 * não que o sistema não tenha. Por isso toda marca recebe o pipeline completo e o que manda é
 * a base: se a tabela não existe naquele backup, o step é pulado com a razão no log.
 */
public final class MarcaWhitelabel {

    /** chave do portal → nome que aparece no log do job. */
    private static final Map<String, String> MARCAS = new LinkedHashMap<String, String>();

    static {
        put("agnus",                "Agnus");
        put("arcasistemas",         "ARCA Sistemas");
        put("athenas",              "Athenas — Whitelabel");
        put("bemasoft",             "Bemasoft");
        put("brnotas",              "BR Notas");
        put("delphossistemas",      "Delphos Sistemas");
        put("destaksistemas",       "Destak Sistemas");
        put("elitecomercius",       "Elite Comercius");
        put("elitegerencial",       "Elite Gerencial");
        put("elitepdv",             "Elite PDV");
        put("genesissistemas",      "Genesis Sistemas");
        put("infortec",             "Infortec");
        put("invictos",             "Invictos");
        put("keep",                 "KEEP");
        put("maissimples",          "MAIS Simples");
        put("maissimpplessistemas", "MAIS Simpples Sistemas");
        put("martesys",             "Marte SYS");
        put("mastersys",            "Mastersys");
        put("maxpro",               "Maxpro");
        put("mercurio",             "Mercurio");
        put("perseu",               "Perseu");
        put("r3software",           "R3 Software / R3 Nucleo Whitelabel");
        put("sige",                 "SIGE");
        put("sigem",                "Sigem");
        put("sigempdv",             "Sigem PDV");
        put("siscomerciofirebird",  "Siscomercio - Firebird");
        put("smartsys",             "Smartsys");
        put("tacsoft",              "Tacsoft");
        put("trindade",             "Trindade");
        put("xfarmasysnet",         "Xfarma - Sysnet");
    }

    private static void put(String chave, String nome) { MARCAS.put(chave, nome); }

    private MarcaWhitelabel() {}

    /** Esta chave do portal é uma marca white-label? */
    public static boolean contem(String chave) {
        return chave != null && MARCAS.containsKey(chave.toLowerCase());
    }

    /** Nome de exibição da marca; devolve a própria chave se não for conhecida. */
    public static String nome(String chave) {
        if (chave == null) return "?";
        String n = MARCAS.get(chave.toLowerCase());
        return n != null ? n : chave;
    }

    /** Todas as chaves, na ordem em que foram declaradas. */
    public static Map<String, String> todas() {
        return Collections.unmodifiableMap(MARCAS);
    }
}

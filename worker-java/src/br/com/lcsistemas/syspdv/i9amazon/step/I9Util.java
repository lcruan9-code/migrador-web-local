package br.com.lcsistemas.syspdv.i9amazon.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * I9 AMAZON / I9 EMPRESA — as regras de negócio que não dependem do banco.
 *
 * <p><b>Esta classe nasceu antes da base.</b> O operador ainda não tinha o dump quando o
 * trabalho começou; o que está aqui é o conhecimento do setor, extraído do script
 * `0 - SCRIPT NOVO.txt` que já rodou 49 migrações, numa forma testável. Os <i>steps</i>,
 * que dependem de nome de tabela e de coluna, só serão escritos depois de medir a base —
 * presumir schema já custou caro duas vezes (ver {@code docs/estado/lsinsgestor.md}).
 *
 * <p>Plano completo e perguntas em aberto: {@code docs/estado/i9amazon.md}.
 */
final class I9Util {

    /** Schema do dump MySQL que o setor entrega. */
    static final String ORIGEM = "i9erp";

    /**
     * Cadastros que são registro do sistema, não pessoa. O script exclui exatamente estes
     * três nomes de cliente, e o do meio é literalmente o texto {@code "1"}.
     */
    private static final Set<String> CLIENTES_DE_SISTEMA = new HashSet<String>(Arrays.asList(
        "DIVERSOS", "1", "CONSUMIDOR FINAL", "CONSUMIDOR", "BALCAO", "A VISTA", "GERAL"));

    /** Categorias que o I9 cria sozinho e não viram categoria no LC. */
    private static final Set<String> CATEGORIAS_DE_SISTEMA = new HashSet<String>(Arrays.asList(
        "GERAL", "DIVERSOS", "PADRAO"));

    /** Subcategorias que são lixo de cadastro. */
    private static final Set<String> SUBCATEGORIAS_DE_SISTEMA = new HashSet<String>(Arrays.asList(
        "1", "9999", "0"));

    private I9Util() { }

    static String s(String v) { return v == null ? "" : v.trim(); }

    /** MAIÚSCULA sem acento, para comparar nome com nome. */
    static String nome(String v) {
        String t = Normalizer.normalize(s(v), Normalizer.Form.NFD)
                             .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return t.replaceAll("\\s+", " ").trim().toUpperCase();
    }

    static String soDigitos(String v) {
        String t = s(v);
        StringBuilder sb = new StringBuilder(t.length());
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
        }
        return sb.toString();
    }

    private static boolean soZeros(String digitos) {
        for (int i = 0; i < digitos.length(); i++) {
            if (digitos.charAt(i) != '0') return false;
        }
        return true;
    }

    /** CPF ou CNPJ, só quando o tamanho faz sentido. */
    static String documento(String v) {
        String d = soDigitos(v);
        if (d.length() != 11 && d.length() != 14) return "";
        return soZeros(d) ? "" : d;
    }

    static boolean ehClienteDeSistema(String razaoSocial) {
        return CLIENTES_DE_SISTEMA.contains(nome(razaoSocial));
    }

    static boolean ehCategoriaDeSistema(String nomeCategoria) {
        return CATEGORIAS_DE_SISTEMA.contains(nome(nomeCategoria));
    }

    static boolean ehSubcategoriaDeSistema(String nomeSubcategoria) {
        return SUBCATEGORIAS_DE_SISTEMA.contains(nome(nomeSubcategoria));
    }

    // ── Farmácia (SNGPC) ────────────────────────────────────────────────────────────────
    //
    // Este sistema atende drogaria, e os três de-paras abaixo põem o dado do SNGPC no texto
    // que o LC espera. As colunas de destino são curtas de propósito — portaria_med é
    // varchar(15), med_classeterapeutica varchar(18) e med_unidademedida varchar(7), em que
    // "FRASCOS" cabe exato —, o que confirma que estes textos são os canônicos do LC.

    /** {@code sngpcclasse} → {@code med_classeterapeutica}. */
    static String classeTerapeutica(String sngpcClasse) {
        String v = s(sngpcClasse);
        if (v.isEmpty()) return "";
        if (v.startsWith("1-")) return "ANTIMICROBIANO";
        if (v.startsWith("2-")) return "CONTROLE ESPECIAL";
        return v;
    }

    /**
     * {@code sngpclista} → {@code portaria_med}: a cor da receita.
     *
     * <p>{@code A-1} vira {@code R. AMARELA: A1}, {@code B-2} vira {@code R. AZUL: B2},
     * {@code C-5} vira {@code R. BRANCA: C5}. A letra é que decide a cor.
     */
    static String portariaMed(String sngpcLista) {
        String v = s(sngpcLista).toUpperCase();
        if (v.length() < 3 || v.charAt(1) != '-') return v;

        char letra = v.charAt(0);
        String cor;
        if (letra == 'A')      cor = "R. AMARELA: ";
        else if (letra == 'B') cor = "R. AZUL: ";
        else if (letra == 'C') cor = "R. BRANCA: ";
        else return v;

        return cor + letra + v.substring(2);
    }

    /**
     * {@code sngpcum} → {@code med_unidademedida}.
     *
     * <p>Regra do script: só {@code 2-frasco} vira {@code FRASCOS}; <b>qualquer outra
     * coisa</b> vira {@code CAIXAS}, inclusive vazio.
     */
    static String unidadeMedidaMed(String sngpcUm) {
        return s(sngpcUm).toLowerCase().startsWith("2-frasco") ? "FRASCOS" : "CAIXAS";
    }

    /** {@code sngpcprolongado} → {@code med_usoprolongado}. */
    static String usoProlongado(String sngpcProlongado) {
        String v = nome(sngpcProlongado);
        if (v.startsWith("SIM")) return "SIM";
        if (v.startsWith("NAO")) return "NAO";
        return v.isEmpty() ? "" : v;
    }

    // ── Tributação ──────────────────────────────────────────────────────────────────────

    /** Códigos da tabela B do LC (CSOSN, do Simples Nacional). */
    private static final Set<String> CSOSN = new HashSet<String>(Arrays.asList(
        "101", "102", "103", "201", "202", "203", "300", "400", "500", "900"));

    /** Códigos da tabela A do LC (CST, do regime Normal). */
    private static final Set<String> CST = new HashSet<String>(Arrays.asList(
        "00", "10", "20", "30", "40", "41", "50", "51", "60", "70", "90"));

    /**
     * O código tributário do produto, a partir de {@code cad_trib_icms.icms_cst_nfce}.
     *
     * <p><b>A tabela de tributação da origem guarda os dois mundos.</b> Ela é um catálogo
     * de situações, com linha de Simples e linha de Normal lado a lado — na base medida há
     * desde "SIMPLES NACIONAL TRIBUTADO FAIXA ATE 180 MIL" (CSOSN 102) até "SAIDAS
     * TRIBUTADAS NO REGIME NORMAL 17%" (CST 00). O produto aponta para a linha que o
     * contador daquele cliente escolheu.
     *
     * <p>Então a regra é: <b>se o código da origem já é da tabela do regime, ele vale</b>;
     * só quando vem da outra tabela é que se converte.
     *
     * <ul>
     *   <li>SIMPLES ← CST: 00/10/20 → {@code 102}, 40/50/51 → {@code 300}, 60 →
     *       {@code 500}, 90 → {@code 900}, resto → {@code 102}.</li>
     *   <li>NORMAL ← CSOSN: 500 → {@code 60}, 300/400 → {@code 40}, 900 → {@code 90},
     *       resto → {@code 00}.</li>
     * </ul>
     *
     * <p><b>Por que isto não podia ficar como estava:</b> a primeira versão convertia
     * sempre, e um produto que já vinha com CSOSN 500 (substituição tributária) caía no
     * {@code 102} — perdia a ST e, com ela, o CFOP 355. Na base medida são 14 produtos
     * assim, e o CFOP da própria origem confirma: eles têm {@code cfop_saida_interno =
     * 5405}, que é saída de mercadoria já recolhida por substituição.
     *
     * <p>Quem decide o regime é o portal, nunca heurística (contrato, seção 5).
     */
    static String codigoTributario(String cstOrigem, boolean simples) {
        String c = soDigitos(cstOrigem);
        if (c.length() == 1) c = "0" + c;

        if (simples) {
            if (CSOSN.contains(c)) return c;
            if ("00".equals(c) || "10".equals(c) || "20".equals(c)) return "102";
            if ("40".equals(c) || "50".equals(c) || "51".equals(c)) return "300";
            if ("60".equals(c)) return "500";
            if ("90".equals(c)) return "900";
            return "102";
        }
        if (CST.contains(c)) return c;
        if ("500".equals(c)) return "60";
        if ("300".equals(c) || "400".equals(c)) return "40";
        if ("900".equals(c)) return "90";
        return "00";
    }

    /**
     * O NCM do produto, com oito dígitos.
     *
     * <p>Na base medida 12 produtos têm NCM de <b>7 dígitos</b> — {@code 1041011} e
     * {@code 2099000} —, que é o zero da frente perdido em algum cadastro. Com o zero de
     * volta eles viram {@code 01041011} (ovino) e {@code 02099000} (toucinho), dois NCM
     * reais e, não por acaso, <b>de açougue</b>. Por isso o 7 completa; qualquer outro
     * tamanho não é NCM e entra vazio.
     */
    static String ncm(String v) {
        String d = soDigitos(v);
        if (d.length() == 8) return d;
        if (d.length() == 7) return "0" + d;
        return "";
    }

    /** O de-para código→id da tabela do regime: {@code B} para Simples, {@code A} para Normal. */
    static Map<String, Integer> cstsDoRegime(Connection my, boolean simples) throws SQLException {
        String tabela = simples ? "B" : "A";
        Map<String, Integer> m = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String t = rs.getString(3);
                if (t == null || !tabela.equalsIgnoreCase(t.trim())) continue;
                String codigo = rs.getString(2);
                if (codigo != null && !codigo.trim().isEmpty()) {
                    m.put(codigo.trim(), Integer.valueOf(rs.getInt(1)));
                }
            }
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) { }
            if (st != null) try { st.close(); } catch (SQLException ignored) { }
        }
        return m;
    }

    /** Substituição tributária: CST 60 (tabela A) ou CSOSN 500 (tabela B). */
    static boolean ehSubstituicao(String codigoTributario) {
        String c = s(codigoTributario);
        return "60".equals(c) || "500".equals(c);
    }

    /** CFOP acompanha o CST: 355 na substituição, 289 no resto (contrato, seção 5). */
    static int cfop(String codigoTributario) {
        return ehSubstituicao(codigoTributario) ? 355 : 289;
    }

    // ── Código de balança ───────────────────────────────────────────────────────────────

    /** Não mexe no código (padrão: nem todo cliente do I9 tem balança). */
    static final String BALANCA_NENHUM  = "NENHUM";
    /** Completa para o tamanho válido mais próximo: até 4 vira 4, 5 ou 6 vira 6. */
    static final String BALANCA_PROXIMO = "PROXIMO";
    /** Completa sempre para 6 dígitos. */
    static final String BALANCA_SEIS    = "SEIS";
    /** Completa sempre para 4 dígitos. */
    static final String BALANCA_QUATRO  = "QUATRO";

    /**
     * Completa com zero à esquerda o código que vai para {@code produto.codigo}, para a
     * balança do cliente conseguir ler.
     *
     * <p>Quem escolhe o modo é o <b>operador, no portal</b>, porque depende de como a
     * balança daquele cliente está configurada — e errar o tamanho faz a balança
     * simplesmente não achar o produto.
     *
     * <p>Duas coisas que a experiência do SYSPDV deixou (13/10/2026):
     * <ul>
     *   <li><b>Só zero à esquerda.</b> O operador descreveu uma regra com zero à direita
     *       também, foi implementada, e o cliente desistiu no mesmo dia.</li>
     *   <li><b>Código que já passou do tamanho fica intacto.</b> Completar um código de 7
     *       dígitos daria 8 ou 9, que a balança também não lê — e cortar mudaria o
     *       produto.</li>
     * </ul>
     *
     * <p>Código com letra não é mexido: balança lê número.
     */
    static String codigoBalanca(String codigo, String modo) {
        String c = s(codigo);
        String m = s(modo).toUpperCase();
        if (c.isEmpty() || m.isEmpty() || BALANCA_NENHUM.equals(m)) return c;
        if (!c.equals(soDigitos(c))) return c;

        int alvo;
        if (BALANCA_QUATRO.equals(m))      alvo = 4;
        else if (BALANCA_SEIS.equals(m))   alvo = 6;
        else if (BALANCA_PROXIMO.equals(m)) alvo = c.length() <= 4 ? 4 : 6;
        else return c;

        if (c.length() >= alvo) return c;
        StringBuilder sb = new StringBuilder();
        for (int i = c.length(); i < alvo; i++) sb.append('0');
        return sb.append(c).toString();
    }

    // ── Telefone ────────────────────────────────────────────────────────────────────────

    /**
     * DDD da capital de cada estado, para completar telefone que veio sem DDD.
     *
     * <p>O script do setor usava {@code formatar_telefone(fone, 91)} — o 91 é Belém, do
     * cliente daquela migração. Aqui o DDD sai do <b>estado do cliente</b>, que o portal já
     * informa, em vez de ficar fixo.
     *
     * <p>É a capital de propósito: um estado tem mais de um DDD (o Pará tem 91 e 93, São
     * Paulo vai do 11 ao 19) e a origem não diz a região. Quando o número já vem com DDD,
     * nada disto é usado — ver {@link br.com.lcsistemas.syspdv.step.StepBase#formatarTelefone}.
     *
     * <p>Se outro sistema precisar da mesma tabela, ela sobe para o {@code StepBase}; por
     * ora fica aqui, como manda a regra de isolamento por sistema.
     */
    private static final java.util.Map<String, Integer> DDD_DA_CAPITAL = criarDddDaCapital();

    private static java.util.Map<String, Integer> criarDddDaCapital() {
        java.util.Map<String, Integer> m = new java.util.HashMap<String, Integer>();
        m.put("AC", 68); m.put("AL", 82); m.put("AP", 96); m.put("AM", 92);
        m.put("BA", 71); m.put("CE", 85); m.put("DF", 61); m.put("ES", 27);
        m.put("GO", 62); m.put("MA", 98); m.put("MT", 65); m.put("MS", 67);
        m.put("MG", 31); m.put("PA", 91); m.put("PB", 83); m.put("PR", 41);
        m.put("PE", 81); m.put("PI", 86); m.put("RJ", 21); m.put("RN", 84);
        m.put("RS", 51); m.put("RO", 69); m.put("RR", 95); m.put("SC", 48);
        m.put("SP", 11); m.put("SE", 79); m.put("TO", 63);
        return m;
    }

    /** DDD padrão do estado, ou {@code 0} quando a UF não diz nada (aí não completa nada). */
    static int dddDaUf(String uf) {
        Integer ddd = DDD_DA_CAPITAL.get(nome(uf));
        return ddd == null ? 0 : ddd.intValue();
    }

    /**
     * O telefone como o LC guarda: <b>só dígitos</b>, com o DDD completado quando falta.
     *
     * <p>Não usa o {@code StepBase.formatarTelefone} de propósito: aquele devolve com
     * máscara — {@code (91) 98112-7278} tem 15 caracteres e as colunas de telefone do LC
     * são {@code varchar(14)}. Guardar com máscara estouraria a coluna em todo telefone
     * celular.
     *
     * <p>Regras: tira o que não é dígito; tira o zero de operadora na frente; completa o
     * DDD quando sobram menos de 10 dígitos; e telefone só de zeros entra vazio.
     */
    static String telefoneComDdd(String bruto, int ddd) {
        String d = soDigitos(bruto);
        if (d.isEmpty() || soZeros(d)) return "";
        if (d.startsWith("0") && d.length() > 10) d = d.substring(1);
        if (d.length() < 10 && ddd > 0) d = String.valueOf(ddd) + d;
        return d;
    }

    /** Guarda o {@code double(12,4)} do destino de um valor absurdo da origem. */
    static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        if (v >  99999999.9999) return  99999999.9999;
        if (v < -99999999.9999) return -99999999.9999;
        return v;
    }
}

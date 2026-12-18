package br.com.lcsistemas.syspdv.hardclub.step;

import br.com.lcsistemas.syspdv.sql.ReferenceData;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Leituras do HARDCLUB AUTOMAÇÃO (farmácia; cliente de referência NEOFARMA / DROGARIA JKT,
 * Guarulhos-SP) que se repetem em mais de um step. Nada aqui monta SQL de negócio.
 *
 * <p>Medições citadas nos Javadocs: dump de 14/12/2026, banco {@code cumbica}, 11 tabelas.
 */
final class HcUtil {

    private HcUtil() { }

    /**
     * Schema restaurado no container.
     *
     * <p>O dump ({@code mysqldump 5.5}, cabeçalho {@code Database: cumbica}) <b>não tem</b>
     * {@code CREATE DATABASE} nem {@code USE} — quem cria e nomeia o schema é o
     * {@code GerenciadorMysqlDump}, a partir do {@code RegistroSistemas}. Os dois nomes têm
     * de ser o mesmo. "cumbica" é o nome da loja (filial Cumbica), e foi mantido porque é
     * o que aparece no cabeçalho do dump que o cliente gera.
     */
    /**
     * A variante deste backup, sondada uma vez e guardada no contexto.
     *
     * <p>Cada step chama sem se importar com quem chegou primeiro: a sonda roda na primeira
     * chamada e as outras pegam do contexto.
     */
    static br.com.lcsistemas.syspdv.hardclub.HardclubVariante variante(
            br.com.lcsistemas.syspdv.core.MigracaoContext ctx, java.sql.Connection or) {
        br.com.lcsistemas.syspdv.hardclub.HardclubVariante v =
            ctx.get(br.com.lcsistemas.syspdv.hardclub.HardclubVariante.CHAVE);
        if (v == null) {
            v = br.com.lcsistemas.syspdv.hardclub.HardclubVariante.detectar(or);
            ctx.put(br.com.lcsistemas.syspdv.hardclub.HardclubVariante.CHAVE, v);
        }
        return v;
    }

    /** O schema em que o dump caiu — ver {@link #variante}. */
    static String schema(br.com.lcsistemas.syspdv.core.MigracaoContext ctx,
                         java.sql.Connection or) {
        return variante(ctx, or).schema();
    }

    /** Texto aparado; nunca null. A origem é utf8 e veio sem mojibake (0 casos medidos). */
    static String txt(String v) {
        return v == null ? "" : v.trim();
    }

    /**
     * Data da origem como {@code yyyy-MM-dd}, ou {@code null}.
     *
     * <p>Várias datas do HARDCLUB são <b>varchar</b>, não {@code date}:
     * {@code pdvconv.DATA_VENCIMENTO} vem em ISO em 66.152 linhas, em {@code dd/mm/aaaa} em
     * 4.407 e vazia em 719; {@code funcconv.NASC_FUNC} e {@code INICIO_FUNC} são texto do
     * mesmo jeito. Lê os dois formatos e devolve null no resto — data não tem zero.
     */
    static String data(String v) {
        String s = txt(v);
        if (s.matches("\\d{4}-\\d{2}-\\d{2}.*")) {
            s = s.substring(0, 10);
            return s.startsWith("0000") ? null : s;
        }
        if (s.matches("\\d{2}/\\d{2}/\\d{4}.*")) {
            return s.substring(6, 10) + "-" + s.substring(3, 5) + "-" + s.substring(0, 2);
        }
        return null;
    }

    /**
     * Só os dígitos de um documento, ou vazio quando ele é a <b>máscara vazia</b> da tela.
     *
     * <p>O HARDCLUB grava a máscara mesmo sem o operador digitar nada: {@code ".   .   -"}
     * no CPF (4.512 dos 4.683 beneficiários), {@code ".   .   /    -"} no CNPJ, {@code "-"}
     * no CEP. Extrair os dígitos dessas máscaras dá string vazia, que é o certo. A trava
     * extra é para documento de zeros, que não identifica ninguém.
     */
    static String doc(String v) {
        String d = txt(v).replaceAll("[^0-9]", "");
        return d.matches("0*") ? "" : d;
    }

    /** Nome sem acento, maiúsculo e com espaços simples — para comparar cidade e fabricante. */
    static String normalizar(String v) {
        String s = Normalizer.normalize(txt(v), Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "");
        return s.toUpperCase().replaceAll("\\s+", " ").trim();
    }

    /**
     * {@code {id_cidade, id_estado}} pelo nome da cidade e a UF — a origem não tem código
     * IBGE em nenhuma das três tabelas de cadastro (fornecedores, empconv, funcconv).
     *
     * <p>Sem UF, ou com cidade que não existe na UF, cai no padrão do portal: chutar o
     * estado pelo nome da cidade erraria as homônimas (há "SANTA RITA" em quatro estados).
     */
    static int[] cidade(String nomeCidade, String uf, int cidadeDef, int estadoDef) {
        String nome = normalizar(nomeCidade);
        String sigla = normalizar(uf);
        if (nome.isEmpty() || nome.equals("-") || sigla.length() != 2) {
            return new int[] {cidadeDef, estadoDef};
        }
        int estadoId = ReferenceData.getEstadoId(sigla);
        if (estadoId <= 0) return new int[] {cidadeDef, estadoDef};

        String iduf = null;
        for (String[] e : ReferenceData.getEstados()) {
            if (e[0].equals(String.valueOf(estadoId))) { iduf = e[3]; break; }
        }
        if (iduf == null) return new int[] {cidadeDef, estadoDef};

        int id = ReferenceData.getCidadeId(iduf, nome);
        if (id > 0) return new int[] {id, estadoId};
        for (String[] c : cidadesDoEstado(iduf)) {
            if (normalizar(c[1]).equals(nome)) {
                return new int[] {Integer.parseInt(c[0]), estadoId};
            }
        }
        return new int[] {cidadeDef, estadoDef};
    }

    private static final Map<String, List<String[]>> CIDADES_POR_UF =
        new HashMap<String, List<String[]>>();

    private static synchronized List<String[]> cidadesDoEstado(String iduf) {
        List<String[]> lista = CIDADES_POR_UF.get(iduf);
        if (lista != null) return lista;
        lista = ReferenceData.getCidadesPorIduf(iduf);
        CIDADES_POR_UF.put(iduf, lista);
        return lista;
    }

    // ── Tributação ─────────────────────────────────────────────────────────────────────

    /** CFOP de venda com substituição tributária (contrato §5). */
    static final int CFOP_ST = 355;
    /** CFOP de venda dentro do estado, sem ST. */
    static final int CFOP_PADRAO = 289;

    /**
     * O produto tem ICMS por substituição tributária?
     *
     * <p><b>Decisão do Ruan (14/12/2026):</b> ST quando o {@code TOTFISCAL} é {@code 'FF'} OU
     * o CFOP é da família 540x. Medido nos 19.870 produtos:
     * <ul>
     *   <li>{@code TOTFISCAL} (o totalizador que o PDV imprime no cupom): {@code FF} em
     *       17.122, {@code 0} em 1.546, vazio em 608, {@code 04} em 276, {@code TA} em 221,
     *       {@code 49} em 77;</li>
     *   <li>{@code CFOP}: 5102 em 13.964, <b>5405 em 3.930</b>, vazio em 1.926, 5401 em 32,
     *       mais typos ({@code 55405}, {@code 54050}, {@code 5102,});</li>
     *   <li>o campo {@code CST} é {@code 000} em 17.401 e o {@code CSOSN} é 102 em 19.496 —
     *       os dois "padrão de tela", não informam ST.</li>
     * </ul>
     * Os sinais brigam: há 12.018 produtos {@code FF} com CFOP 5102. Ficou o TOTFISCAL
     * porque é o que vai no cupom todo dia; em drogaria de SP medicamento é ST.
     */
    static boolean temSt(String totfiscal, String cfop) {
        if (txt(totfiscal).toUpperCase().startsWith("F")) return true;
        String c = txt(cfop).replaceAll("[^0-9]", "");
        // 5401/5403/5405 e os typos medidos (54050 e 55405) — todos "venda com ST".
        return c.startsWith("540") || c.equals("55405");
    }

    /**
     * O código tributário do LC para este produto, pelo regime do portal (contrato §5).
     *
     * <p>Sem ST, o padrão é o que a própria origem declara: CSOSN 102 (19.496 produtos) e,
     * no regime normal, CST 00. Os valores {@code 04} (1.763) e {@code 49} (595) do campo
     * {@code CST} <b>não</b> são traduzidos: não são códigos de ICMS válidos, nada na base
     * diz o que significam, e adivinhar "isento" deixaria o PDV sem cobrar imposto.
     */
    static String codigoTributario(boolean simples, boolean st) {
        if (simples) return st ? "500" : "102";
        return st ? "60" : "00";
    }

    static int cfop(boolean st) {
        return st ? CFOP_ST : CFOP_PADRAO;
    }

    /**
     * {@code produto.origem_produto} a partir de {@code cadprod.ORIGEM}.
     *
     * <p>Medido: {@code 0} em 19.864 e {@code 1} em 6. Fora de 0..8 cai no nacional.
     */
    static String origem(String v) {
        String s = txt(v);
        return s.length() == 1 && s.charAt(0) >= '0' && s.charAt(0) <= '8' ? s : "0";
    }

    /**
     * Alíquota de ICMS plausível, ou zero.
     *
     * <p>{@code ICMS} é 18 em 10.331 produtos e 0 em 9.460, mas 13 têm <b>180</b> (o 18
     * digitado com um zero a mais). Alíquota acima de 100% não existe e quebraria o
     * agrupamento do {@code GrupoTributacaoStep}; essas ficam zero e o step avisa.
     */
    static double aliquota(double v) {
        return v < 0 || v > 100 ? 0 : v;
    }

    /** NCM só quando são 8 dígitos: 12.661 produtos; os 552 "NC" e 126 de outro tamanho, não. */
    static String ncm(String clfiscal) {
        String s = txt(clfiscal);
        return s.matches("[0-9]{8}") ? s : "";
    }

    /**
     * Fabricante de verdade, ou vazio para os marcadores de "não sei".
     *
     * <p>{@code DES_FABRICANTE} tem 2.167 valores; {@code "A Verificar"} (487) e {@code "A"}
     * (330) são o operador dizendo que não sabe. Viraria fabricante "A" com 330 produtos.
     */
    static String fabricante(String v) {
        String s = txt(v);
        String n = normalizar(s);
        if (n.isEmpty() || n.equals("A") || n.equals("A VERIFICAR")) return "";
        return s;
    }
}

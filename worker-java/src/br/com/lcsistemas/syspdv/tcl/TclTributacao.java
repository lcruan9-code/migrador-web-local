package br.com.lcsistemas.syspdv.tcl;

import br.com.lcsistemas.syspdv.core.MigracaoContext;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * TCL ERP — a tributação de ICMS do produto, lida da PRÓPRIA ORIGEM.
 *
 * <p><b>Por que não é um de-para chumbado.</b> O script do setor grava id_cst/id_cfop/alíquota
 * fixos por {@code id_grupo_tributario}, de 1 a 6. Medido na base real em 18/11/2026, isso
 * erra de duas formas:
 *
 * <ol>
 *   <li>a base usa os grupos 1, 2, 3, 4, 5 e <b>7</b> — e <b>não usa o 6</b>. Os <b>39
 *       produtos</b> do grupo 7 sairiam com {@code id_cst} e {@code id_cfop} NULOS;</li>
 *   <li>o script deslocou o mapeamento em um: deu ao grupo 6 o CSOSN 400, que na origem é do
 *       grupo <b>7</b> (NÃO TRIBUTADO). O 6 é ISENTO, CSOSN 300.</li>
 * </ol>
 *
 * <p><b>Onde o dado mora de verdade.</b> A origem guarda a regra em três tabelas:
 * {@code tribut_grupo_tributario} → {@code tribut_configura_of_gt} (por operação fiscal) →
 * {@code tribut_icms_uf}, e é esta última que tem {@code ALIQUOTA}, {@code CSOSN_B},
 * {@code CST_B} e {@code CFOP}, por UF de destino. Medido:
 *
 * <pre>
 *   grupo 1 "ICMS - 23%"   → MA 22,50 · PI 12,00 · CSOSN 102 / CST 00   (7.836 produtos)
 *   grupo 2 "ICMS - 12%"   → MA 12,00 · PI 12,00 · CSOSN 102 / CST 00   (  895 produtos)
 *   grupo 3 "ICMS - 25%"   → MA 27,00            · CSOSN 102 / CST 00   (   14 produtos)
 *   grupo 4 "ICMS - 30%"   → MA 33,00            · CSOSN 102 / CST 00   (    5 produtos)
 *   grupo 5 "SUBST. TRIB." → 0,00                · CSOSN 500 / CST 60   (1.839 produtos)
 *   grupo 6 "ISENTO"       → 0,00                · CSOSN 300 / CST 40   (    0 produtos)
 *   grupo 7 "NÃO TRIBUT."  → 0,00                · CSOSN 400 / CST 41   (   39 produtos)
 * </pre>
 *
 * Repare que a DESCRIÇÃO mente: o grupo "ICMS - 23%" cobra 22,50 e o "ICMS - 25%" cobra 27,00.
 * Quem vale é a coluna {@code ALIQUOTA}, não o rótulo — e é por isso que lemos a tabela em vez
 * de confiar no nome.
 *
 * <p><b>Regime.</b> A origem já traz as duas colunas: {@code CSOSN_B} para o Simples e
 * {@code CST_B} para o Normal. O regime vem do portal, como manda o padrão do projeto — nunca
 * por heurística.
 *
 * <p><b>Qual linha vence</b>, já que há uma por UF e por operação fiscal:
 * <ol>
 *   <li>entre as linhas do grupo, ficam as de {@code ALIQUOTA > 0} (as de cupom fiscal vêm
 *       zeradas em TODOS os grupos e roubariam a alíquota do produto);</li>
 *   <li>se alguma delas for da UF do cliente (a do portal), só elas seguem;</li>
 *   <li>vence a de maior alíquota — operação interna nunca é menor que interestadual.</li>
 * </ol>
 * Quando o grupo não tem nenhuma linha tributada (ST, isento, não tributado), o passo 1 não
 * filtra nada e todas concordam no CSOSN/CST, que é o que importa ali.
 */
public final class TclTributacao {

    private static final Logger LOG = Logger.getLogger(TclTributacao.class.getName());

    /** CFOP do LC para saída com ICMS já retido por substituição tributária. */
    public static final int CFOP_ST = 355;
    /** CFOP do LC para a saída normal. */
    public static final int CFOP_NORMAL = 289;

    /** Uma linha de {@code tribut_icms_uf}, já resolvida. */
    public static final class Regra {
        public final String uf;
        public final String csosn;
        public final String cst;
        public final double aliquota;
        public Regra(String uf, String csosn, String cst, double aliquota) {
            this.uf = uf == null ? "" : uf.trim().toUpperCase();
            this.csosn = normalizar(csosn);
            this.cst = normalizar(cst);
            this.aliquota = aliquota;
        }
    }

    /** O que o produto leva para o LC. */
    public static final class Resultado {
        public final Integer idCst;
        public final int idCfop;
        public final double aliquotaIcms;
        public Resultado(Integer idCst, int idCfop, double aliquotaIcms) {
            this.idCst = idCst; this.idCfop = idCfop; this.aliquotaIcms = aliquotaIcms;
        }
    }

    private final Map<Integer, Regra> porGrupo;
    private final boolean simples;
    private final Map<String, Integer> cstDoLc;

    private TclTributacao(Map<Integer, Regra> porGrupo, boolean simples, Map<String, Integer> cstDoLc) {
        this.porGrupo = porGrupo; this.simples = simples; this.cstDoLc = cstDoLc;
    }

    /** Fábrica usada pelos testes — sem banco. */
    public static TclTributacao paraTeste(Map<Integer, Regra> porGrupo, boolean simples,
                                          Map<String, Integer> cstDoLc) {
        return new TclTributacao(porGrupo, simples, cstDoLc);
    }

    public static TclTributacao carregar(Connection origem, Connection my, MigracaoContext ctx) {
        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        String uf = ctx.getConfig().getClienteUf();
        uf = uf == null ? "" : uf.trim().toUpperCase();

        Map<Integer, List<Regra>> brutas = lerRegras(origem);
        Map<Integer, Regra> escolhidas = new HashMap<Integer, Regra>();
        for (Map.Entry<Integer, List<Regra>> e : brutas.entrySet()) {
            Regra r = escolher(e.getValue(), uf);
            if (r != null) escolhidas.put(e.getKey(), r);
        }

        Map<String, Integer> cst = lerCstDoLc(my);
        TclTributacao t = new TclTributacao(escolhidas, simples, cst);

        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Integer, Regra> e : escolhidas.entrySet()) {
            Regra r = e.getValue();
            sb.append(" g").append(e.getKey()).append("=")
              .append(simples ? r.csosn : r.cst).append("/").append(r.aliquota).append("%");
        }
        LOG.info("[TclTributacao] regime=" + (simples ? "SIMPLES" : "NORMAL") + " · UF=" + uf
            + " · grupos=" + escolhidas.size() + " ·" + sb);
        return t;
    }

    /**
     * Resolve o que o produto leva. Grupo desconhecido (ou origem sem a regra) cai no padrão
     * do regime — nunca devolve CST nulo, porque produto sem situação tributária colapsa o
     * {@code GrupoTributacaoStep} num grupo só.
     */
    public Resultado resolver(Integer idGrupo) {
        Regra r = idGrupo == null ? null : porGrupo.get(idGrupo);
        if (r == null) return montar(simples ? "102" : "00", 0.0);
        return montar(simples ? r.csosn : r.cst, r.aliquota);
    }

    private Resultado montar(String codigo, double aliquota) {
        String tabela = simples ? "B" : "A";
        Integer id = cstDoLc.get(tabela + "|" + codigo);
        if (id == null) id = cstDoLc.get(tabela + "|" + (simples ? "102" : "00"));
        boolean st = "500".equals(codigo) || "60".equals(codigo);
        return new Resultado(id, st ? CFOP_ST : CFOP_NORMAL, aliquota);
    }

    /**
     * Qual linha do grupo vale. Ver o javadoc da classe — o filtro de alíquota vem ANTES do
     * filtro de UF de propósito: a linha de cupom fiscal existe para toda UF e vem zerada,
     * então filtrar por UF primeiro deixaria o produto com 0% na UF do próprio cliente.
     */
    static Regra escolher(List<Regra> candidatas, String uf) {
        if (candidatas == null || candidatas.isEmpty()) return null;

        List<Regra> pool = new ArrayList<Regra>();
        for (Regra r : candidatas) if (r.aliquota > 0) pool.add(r);
        if (pool.isEmpty()) pool = candidatas;

        if (uf != null && !uf.isEmpty()) {
            List<Regra> daUf = new ArrayList<Regra>();
            for (Regra r : pool) if (uf.equals(r.uf)) daUf.add(r);
            if (!daUf.isEmpty()) pool = daUf;
        }

        Regra melhor = pool.get(0);
        for (Regra r : pool) if (r.aliquota > melhor.aliquota) melhor = r;
        return melhor;
    }

    /** O número perde o zero à esquerda: o CST 00 chega como 0, e 0 não casa com nada. */
    static String normalizar(String v) {
        if (v == null) return "";
        String s = v.trim();
        if (s.isEmpty()) return "";
        if (s.length() == 1) return "0" + s;
        return s;
    }

    private static Map<Integer, List<Regra>> lerRegras(Connection origem) {
        Map<Integer, List<Regra>> mapa = new HashMap<Integer, List<Regra>>();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT c.ID_TRIBUT_GRUPO_TRIBUTARIO AS grupo, u.UF_DESTINO AS uf, " +
                "       u.CSOSN_B AS csosn, u.CST_B AS cst, u.ALIQUOTA AS aliquota " +
                "FROM tclerp.tribut_configura_of_gt c " +
                "INNER JOIN tclerp.tribut_icms_uf u ON u.ID_TRIBUT_CONFIGURA_OF_GT = c.ID");
            while (rs.next()) {
                int grupo = rs.getInt("grupo");
                Regra r = new Regra(rs.getString("uf"), rs.getString("csosn"),
                                    rs.getString("cst"), rs.getDouble("aliquota"));
                List<Regra> l = mapa.get(grupo);
                if (l == null) { l = new ArrayList<Regra>(); mapa.put(grupo, l); }
                l.add(r);
            }
        } catch (SQLException e) {
            LOG.warning("[TclTributacao] não li tribut_icms_uf (" + e.getMessage()
                + ") — o produto cai no padrão do regime.");
        } finally { fechar(rs); fechar(st); }
        return mapa;
    }

    /** {@code "A|00" → id}, para não chumbar id de seed que pode mudar de schema. */
    private static Map<String, Integer> lerCstDoLc(Connection my) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = rs.getString(2), tab = rs.getString(3);
                if (cod == null || tab == null) continue;
                mapa.put(tab.trim() + "|" + cod.trim(), rs.getInt(1));
            }
        } catch (SQLException e) {
            LOG.warning("[TclTributacao] não li lc_sistemas.cst: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }
        return mapa;
    }

    private static void fechar(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignored) { /* fim */ }
    }
}

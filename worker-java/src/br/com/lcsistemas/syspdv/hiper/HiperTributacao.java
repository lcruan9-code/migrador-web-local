package br.com.lcsistemas.syspdv.hiper;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.hiper.step.HiperReceberStep;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * A tributação de ICMS do HIPER: CST/CSOSN, CFOP e alíquota, por produto e por regime.
 *
 * <p><b>Por que existe.</b> Até 17/11/2026 o {@code HiperProdutoStep} não migrava tributação
 * nenhuma — o INSERT não tinha {@code id_cst}, {@code id_cfop} nem {@code trib_icmsaliqsaida}.
 * O produto chegava ao LC sem situação tributária, e o {@code GrupoTributacaoStep}, que monta os
 * grupos a partir desses campos, colapsava a loja inteira num grupo só. O script do setor
 * ("10 - SCRIPT ATUALIZADO") calcula o de-para, mas <b>não o insere no destino</b>: ele grava
 * {@code id_cst}/{@code id_cfop} na tabela de staging e o INSERT final não os leva.
 *
 * <p><b>Onde o dado mora.</b> Medido na base do COMERCIAL DIAS em 17/11/2026 (1.150 produtos):
 * <ul>
 *   <li>{@code regra_tributacao_icms_personalizada} — 1.059 linhas, <b>uma por produto</b>.
 *       Traz {@code id_situacao_tributaria_icms} (CST), {@code id_situacao_tributaria_simples_nacional}
 *       (CSOSN) e {@code aliquota_icms}. Distribuição: CST 60 + 0% + CSOSN 500 em 593 ·
 *       CST 0 + 19% + CSOSN 102 em 458 · CST 40 + 0% + CSOSN 102 em 8.</li>
 *   <li>{@code regra_tributacao_icms_padrao} — 756 linhas por par de UF, com CST 0 em todas e a
 *       alíquota variando por destino (12% em 576, 7% em 126, 18% em 20…). É a regra que o
 *       próprio Hiper usa quando o produto não tem regra personalizada, e é dela que saem os
 *       <b>91 produtos</b> (1.150 − 1.059) que não aparecem na personalizada.</li>
 * </ul>
 *
 * <p><b>O id É o código.</b> Conferido nas tabelas de domínio da origem:
 * {@code situacao_tributaria_icms} tem id 0 para o código '00', e depois 10, 20, 30, 40, 41, 50,
 * 51, 60, 61, 70, 90 — o id e o código são o mesmo número. Idem
 * {@code situacao_tributaria_simples_nacional} (101…900). Por isso o valor lido vira código
 * direto, sem join — só precisa do zero à esquerda que o número perde ({@code 0} → {@code '00'}).
 *
 * <p><b>O regime manda, não a origem.</b> Regra permanente do projeto: com SIMPLES vale o CSOSN
 * (tabela B da {@code lc_sistemas.cst}); com NORMAL vale o CST (tabela A). O de-para de cada
 * lado é o do script do setor, e serve para base que guarda o código do outro regime na coluna
 * errada — não acontece nesta base, mas é o que protege a próxima.
 */
public final class HiperTributacao {

    private static final Logger LOG = Logger.getLogger(HiperTributacao.class.getName());

    /** CFOP de saída com substituição tributária (ICMS já retido). */
    public static final int CFOP_ST = 355;
    /** CFOP de saída normal. */
    public static final int CFOP_NORMAL = 289;

    /** O que a origem diz sobre um produto. */
    static final class Regra {
        final String cst;       // id_situacao_tributaria_icms, já com zero à esquerda
        final String csosn;     // id_situacao_tributaria_simples_nacional
        final double aliquota;
        Regra(String cst, String csosn, double aliquota) {
            this.cst = cst; this.csosn = csosn; this.aliquota = aliquota;
        }
    }

    /** O resultado para o INSERT do produto. */
    public static final class Resultado {
        public final Integer idCst;
        public final int idCfop;
        public final double aliquotaIcms;
        Resultado(Integer idCst, int idCfop, double aliquotaIcms) {
            this.idCst = idCst; this.idCfop = idCfop; this.aliquotaIcms = aliquotaIcms;
        }
    }

    private final Map<String, Regra> porProduto;
    private final Regra padrao;
    private final boolean simples;
    /** "A|00" → id em lc_sistemas.cst. */
    private final Map<String, Integer> cstDoLc;

    private HiperTributacao(Map<String, Regra> porProduto, Regra padrao, boolean simples,
                            Map<String, Integer> cstDoLc) {
        this.porProduto = porProduto; this.padrao = padrao;
        this.simples = simples; this.cstDoLc = cstDoLc;
    }

    /**
     * Monta uma instância sem banco, para o teste alcançar a regra sem subir SQL Server.
     *
     * <p>O que importa aqui é o de-para e a escolha do CFOP; ler as tabelas é trabalho de
     * consulta, não de regra. Os ids de {@code lc_sistemas.cst} que o teste passa são os reais
     * do {@code banco_novo.sql}.
     */
    static HiperTributacao paraTeste(Map<String, Regra> porProduto, Regra padrao, boolean simples,
                                     Map<String, Integer> cstDoLc) {
        return new HiperTributacao(porProduto, padrao, simples, cstDoLc);
    }

    /** Quantos produtos têm regra própria (o resto cai na padrão da UF). */
    public int comRegraPropria() { return porProduto.size(); }

    /** Existe regra padrão para a UF do cliente? */
    public boolean temPadrao() { return padrao != null; }

    public static HiperTributacao carregar(Connection ms, Connection my, MigracaoContext ctx) {
        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        String uf = ctx.getConfig().getClienteUf();
        Map<String, Regra> porProduto = carregarPersonalizada(ms);
        Regra padrao = carregarPadrao(ms, uf);
        Map<String, Integer> cstDoLc = carregarCstDoLc(my);
        LOG.info("[HiperTributacao] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " · regras por produto=" + porProduto.size()
            + " · regra padrão da UF " + uf + "=" + (padrao == null ? "nenhuma"
                : ("CST " + padrao.cst + " / " + padrao.aliquota + "%")));
        return new HiperTributacao(porProduto, padrao, simples, cstDoLc);
    }

    /** A tributação de um produto da origem, pronta para o INSERT. */
    public Resultado resolver(String idProduto) {
        Regra r = porProduto.get(idProduto);
        if (r == null) r = padrao;
        if (r == null) {
            // Nem regra própria nem padrão: cai no default do regime, que é o mesmo que o
            // script usa quando o código não existe na tabela do LC.
            return montar(simples ? "102" : "00", 0.0);
        }
        String codigo = simples ? deParaSimples(r.csosn, r.cst) : deParaNormal(r.cst);
        return montar(codigo, r.aliquota);
    }

    private Resultado montar(String codigo, double aliquota) {
        String tabela = simples ? "B" : "A";
        Integer id = cstDoLc.get(tabela + "|" + codigo);
        if (id == null) {
            // Último degrau: o default do regime SEMPRE existe no banco_novo.
            id = cstDoLc.get(tabela + "|" + (simples ? "102" : "00"));
        }
        // ST = o imposto já foi retido antes. CONTRATO §5: CFOP 355 aqui, 289 no resto.
        boolean st = "500".equals(codigo) || "60".equals(codigo);
        return new Resultado(id, st ? CFOP_ST : CFOP_NORMAL, aliquota);
    }

    /* ── de-para do script do setor ───────────────────────────────────────── */

    /**
     * NORMAL: vale o CST (tabela A).
     *
     * <p>O {@code 400→41}, {@code 500→60} e {@code 102→00} existem para a base que guardou um
     * código de Simples Nacional na coluna do CST. Nesta base não acontece (os valores são 0,
     * 40 e 60), mas é a regra do script e é o que salva a próxima.
     */
    static String deParaNormal(String cst) {
        String c = normalizar(cst);
        if ("400".equals(c)) return "41";
        if ("500".equals(c)) return "60";
        if ("102".equals(c)) return "00";
        return c.isEmpty() ? "00" : c;
    }

    /**
     * SIMPLES: vale o CSOSN (tabela B).
     *
     * <p>Quando a origem não tem CSOSN para o produto, o CST entra no lugar e cai no mesmo
     * de-para — é o que faz o {@code 00} de um produto sem regra virar {@code 102}, o default
     * do Simples.
     */
    static String deParaSimples(String csosn, String cstFallback) {
        String c = normalizar(csosn);
        if (c.isEmpty()) c = normalizar(cstFallback);
        if ("0".equals(c) || "00".equals(c) || "10".equals(c) || "20".equals(c)) return "102";
        if ("40".equals(c) || "50".equals(c) || "51".equals(c)) return "300";
        if ("60".equals(c)) return "500";
        if ("90".equals(c)) return "900";
        return c.isEmpty() ? "102" : c;
    }

    /**
     * O código como a tabela do LC o escreve.
     *
     * <p>A origem guarda número, então o CST 00 chega como {@code 0} e o 01 como {@code 1} — e
     * {@code codigotributario} em {@code lc_sistemas.cst} é texto com dois dígitos. Sem o zero à
     * esquerda o join não casa e TODO produto tributado integralmente cairia no default.
     */
    static String normalizar(String v) {
        String c = v == null ? "" : v.trim();
        if (c.isEmpty()) return "";
        if (c.length() == 1 && Character.isDigit(c.charAt(0))) return "0" + c;
        return c;
    }

    /* ── leitura da origem e do destino ───────────────────────────────────── */

    private static Map<String, Regra> carregarPersonalizada(Connection ms) {
        Map<String, Regra> m = new HashMap<String, Regra>();
        if (!HiperReceberStep.existeColuna(ms, "regra_tributacao_icms_personalizada", "id_produto")) {
            LOG.warning("[HiperTributacao] sem regra_tributacao_icms_personalizada — todo produto "
                + "vai cair na regra padrão da UF (ou no default do regime).");
            return m;
        }
        // Operação interna primeiro: é a venda no balcão, que é o que a loja faz. Quando há mais
        // de uma linha por produto (outras UFs), a interna ganha; empate mantém a primeira.
        String sql = "SELECT CAST(id_produto AS VARCHAR(30)) AS idp, "
            + "CAST(id_situacao_tributaria_icms AS VARCHAR(10)) AS cst, "
            + "CAST(id_situacao_tributaria_simples_nacional AS VARCHAR(10)) AS csosn, "
            + "aliquota_icms, uf_origem, uf_destino "
            + "FROM dbo.regra_tributacao_icms_personalizada"
            + filtroNaoExcluido(ms, "regra_tributacao_icms_personalizada")
            + " ORDER BY CASE WHEN uf_origem = uf_destino THEN 0 ELSE 1 END";
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(sql);
            while (rs.next()) {
                String idp = s(rs.getString("idp"));
                if (idp.isEmpty() || m.containsKey(idp)) continue;
                m.put(idp, new Regra(s(rs.getString("cst")), s(rs.getString("csosn")),
                                     rs.getDouble("aliquota_icms")));
            }
        } catch (SQLException e) {
            LOG.warning("[HiperTributacao] regra_tributacao_icms_personalizada: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }
        return m;
    }

    /**
     * A regra que o próprio Hiper aplica quando o produto não tem regra própria.
     *
     * <p>Procura a operação INTERNA da UF do cliente ({@code uf_origem = uf_destino = UF}). Sem
     * UF ou sem linha, devolve null e o produto cai no default do regime — melhor do que pegar
     * a alíquota de um estado qualquer.
     */
    private static Regra carregarPadrao(Connection ms, String uf) {
        String u = uf == null ? "" : uf.trim().toUpperCase();
        if (u.isEmpty()) return null;
        if (!HiperReceberStep.existeColuna(ms, "regra_tributacao_icms_padrao", "uf_origem")) return null;
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            String naoExcluido = HiperReceberStep.existeColuna(ms, "regra_tributacao_icms_padrao", "excluido")
                ? " AND excluido = 0" : "";
            rs = st.executeQuery(
                "SELECT TOP 1 CAST(id_situacao_tributaria_icms AS VARCHAR(10)) AS cst, aliquota_icms "
                + "FROM dbo.regra_tributacao_icms_padrao "
                + "WHERE UPPER(LTRIM(RTRIM(uf_origem))) = '" + u + "' "
                + "AND UPPER(LTRIM(RTRIM(uf_destino))) = '" + u + "'" + naoExcluido);
            if (rs.next()) return new Regra(s(rs.getString("cst")), "", rs.getDouble("aliquota_icms"));
        } catch (SQLException e) {
            LOG.warning("[HiperTributacao] regra_tributacao_icms_padrao: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }
        return null;
    }

    /** " WHERE excluido = 0" quando a coluna existe nesta geração do Hiper; "" quando não. */
    private static String filtroNaoExcluido(Connection ms, String tabela) {
        return HiperReceberStep.existeColuna(ms, tabela, "excluido") ? " WHERE excluido = 0" : "";
    }

    /** (tabela|codigotributario) → id, lido do destino em vez de chumbado no código. */
    private static Map<String, Integer> carregarCstDoLc(Connection my) {
        Map<String, Integer> m = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = s(rs.getString(2)), tab = s(rs.getString(3));
                if (!cod.isEmpty() && !tab.isEmpty()) {
                    m.put(tab.toUpperCase() + "|" + cod, Integer.valueOf(rs.getInt(1)));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[HiperTributacao] lc_sistemas.cst: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }
        return m;
    }

    private static String s(String v) { return v == null ? "" : v.trim(); }

    private static void fechar(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignore) { /* segue */ }
    }
}

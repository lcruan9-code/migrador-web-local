package br.com.lcsistemas.syspdv.farmax.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/**
 * FARMAX ({@code PRODUTOS} + {@code PRINCIPIO_ATIVO} + {@code LISTA_MARCACAO}) →
 * {@code lc_sistemas.produto}.
 *
 * <p>SCRIPT (bloco PRODUTO): {@code insert into lc_sistemas.produto(codigo, nome, descricao,
 * codigo_barras, referencia, estoque, estoque_minimo, estoque_max, qtd_embalagem, preco_custo,
 * custo_medio, preco_promocao, preco_venda, comissao, datahora_cadastro, preco_venda2,
 * preco_venda3, preco_venda4, rms_med, trib_genero, ativo, origem_produto, id_*, id_empresa)
 * ... where length(trim(descricao))>=1}, com {@code auto_increment = 100000}.
 *
 * <p><b>PMC (2026-09-23).</b> O preço que o script mandava para {@code preco_venda4} agora vai
 * para a coluna própria {@code preco_pmc} — o destino ganhou lugar para ele. O preço de
 * promoção fica como está: {@code preco_promocao} recebe {@code PRECO_PROMOCAO} e
 * {@code preco_venda} recebe {@code PRECO_VENDA} (a troca "promoção vira preço de venda" que
 * aparece como comentário no script NÃO é aplicada).
 *
 * <p><b>Uma ressalva medida nesta base:</b> {@code PRECO_VENDA_3} é o preço da FILIAL 3 —
 * tem exatamente os mesmos valores de {@code PRECO_VENDA_2} (filial 2) e é MENOR que o preço
 * de venda em 6.648 dos 12.559 produtos, o que não é comportamento de preço máximo ao
 * consumidor. O PMC de verdade mora em {@code ABCFARMA_NOVO} (colunas {@code PMC_<alíquota>}),
 * que nesta base está VAZIA. Mantido o que foi pedido; se o cliente quiser o PMC da ABCFarma,
 * é trocar a origem deste campo.
 *
 * <p><b>Código de barras.</b> {@code CODIGO_BARRAS_1} é a barra; {@code CODIGO_BARRAS_2} vira
 * {@code referencia} só quando é diferente da primeira. Depois, a CORREÇÃO do script: se a
 * barra (sem zeros à esquerda) for igual ao próprio código do produto, ela não é barra — some.
 *
 * <p><b>Tributação por regime.</b> O script só escreveu o ramo SIMPLES (tabela 'B' de
 * {@code lc_sistemas.cst}, a partir de {@code SITUACAOTRIBUTARIA}); o ramo NORMAL (tabela 'A')
 * usa a mesma coluna, que no regime normal já É o CST. CFOP de ST para {@code '60'}/{@code '500'}.
 *
 * <p><b>Estoque.</b> A origem guarda estoque e preço por filial ({@code ESTOQUE_0..30}); o
 * script usa a filial 0, e é o que fazemos.
 */
public class FarmaxProdutoStep extends StepBase {

    /** SCRIPT: {@code alter table lc_sistemas.produto auto_increment = 100000}. */
    private static final int AUTO_INCREMENT_INICIAL = 100000;

    /** ids de {@code lc_sistemas.cfop}: substituição tributária e operação comum. */
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;

    /** SCRIPT: {@code if(qt_embalagem=0, 1.0, qt_embalagem)}. */
    private static final double EMBALAGEM_PADRAO = 1.0;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        boolean somenteAtivos = ctx.getConfig().isSomenteAtivos();
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer>  mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer>  mapaCest = ctx.getMapaCest();
        Map<Integer, Integer> mapaFab  = mapaInt(ctx, FarmaxFabricanteStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaCat  = mapaInt(ctx, FarmaxCategoriaStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaSub  = mapaInt(ctx, FarmaxSubcategoriaStep.CHAVE_MAPA);
        Map<Integer, String>  principios = carregarTexto(fb, "SELECT CD_PRINCIPIO, DESCRICAO FROM PRINCIPIO_ATIVO");
        Map<Integer, String>  listas     = carregarTexto(fb, "SELECT CD_LISTA, DESCRICAO FROM LISTA_MARCACAO");

        LOG.info("[FarmaxProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | somenteAtivos=" + somenteAtivos
            + " | principios=" + principios.size() + " | listas=" + listas.size());

        int ins = 0, ign = 0, err = 0, inativos = 0, barrasIguaisAoCodigo = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CD_PRODUTO, DESCRICAO, CODIGO_BARRAS_1, CODIGO_BARRAS_2, ESTOQUE_0, "
                + "ESTOQUE_MINIMO_0, ESTOQUE_MAXIMO_0, QT_EMBALAGEM, CUSTO_UNITARIO, CUSTO_MEDIO, "
                + "PRECO_PROMOCAO, PRECO_VENDA, COMISSAO, DT_CADASTRO, PRECO_VENDA_1, "
                + "PRECO_VENDA_2, PRECO_VENDA_3, REGISTROMS, NCM, CEST, STATUS, ORIGEM, "
                + "CD_LABORATORIO, CD_CLASSE, CD_GRUPO, CD_PRINCIPIO, CD_LISTA, SITUACAOTRIBUTARIA "
                + "FROM PRODUTOS");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, nome, descricao, codigo_barras, "
                + "referencia, estoque, estoque_minimo, estoque_max, qtd_embalagem, preco_custo, "
                + "custo_medio, preco_promocao, preco_venda, comissao, datahora_cadastro, "
                + "preco_venda2, preco_venda3, preco_pmc, rms_med, trib_genero, ativo, "
                + "origem_produto, id_fabricante, id_categoria, id_subcategoria, tipo_med, "
                + "id_cst, id_cfop, id_ncm, id_cest, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, "
                + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = FarmaxUtil.txt(rs.getString("DESCRICAO"));
                if (nome.isEmpty()) { ign++; continue; }   // SCRIPT: length(trim(descricao))>=1

                boolean inativo = "I".equalsIgnoreCase(FarmaxUtil.txt(rs.getString("STATUS")));
                if (inativo) inativos++;
                if (inativo && somenteAtivos) { ign++; continue; }

                String codigo  = FarmaxUtil.txt(rs.getString("CD_PRODUTO"));
                String barras1 = FarmaxUtil.txt(rs.getString("CODIGO_BARRAS_1"));
                String barras2 = FarmaxUtil.txt(rs.getString("CODIGO_BARRAS_2"));

                // SCRIPT: referencia = if(codigo_barras_2 = codigo_barras_1, '', codigo_barras_2)
                String referencia = barras2.equals(barras1) ? "" : barras2;

                // SCRIPT (CORREÇÃO): barra que é o próprio código interno não é barra.
                if (!barras1.isEmpty()
                    && FarmaxUtil.semZerosAEsquerda(barras1).equals(FarmaxUtil.semZerosAEsquerda(codigo))) {
                    barras1 = "";
                    barrasIguaisAoCodigo++;
                }

                String ncm = FarmaxNcmStep.norm(rs.getString("NCM"));
                String genero = ncm.length() >= 2 ? ncm.substring(0, 2) : "";
                String cest = FarmaxCestStep.norm(rs.getString("CEST"));

                Integer idNcm  = ncm.isEmpty()  ? null : mapaNcm.get(ncm);
                Integer idCest = cest.isEmpty() ? null : mapaCest.get(cest);
                Integer idFab  = chave(mapaFab, rs.getString("CD_LABORATORIO"));
                Integer idCat  = chave(mapaCat, rs.getString("CD_CLASSE"));
                Integer idSub  = chave(mapaSub, rs.getString("CD_GRUPO"));

                Integer cdPrincipio = FarmaxUtil.codigoInt(rs.getString("CD_PRINCIPIO"));
                String descricao = cdPrincipio == null ? "" : FarmaxUtil.txt(principios.get(cdPrincipio));

                Integer cdLista = FarmaxUtil.codigoInt(rs.getString("CD_LISTA"));
                String tipoMed = tipoMed(cdLista == null ? null : listas.get(cdLista));

                double embalagem = numBR(rs, "QT_EMBALAGEM");
                if (embalagem == 0) embalagem = EMBALAGEM_PADRAO;

                int[] cstCfop = simples
                    ? resolverSimples(rs.getString("SITUACAOTRIBUTARIA"), mapaCst)
                    : resolverNormal(rs.getString("SITUACAOTRIBUTARIA"), mapaCst);

                try {
                    pst.setString(1,  fit(codigo, 50));
                    pst.setString(2,  fit(nome, 250));
                    pst.setString(3,  fit(descricao, 250));
                    pst.setString(4,  fit(barras1, 15));
                    pst.setString(5,  fit(referencia, 50));
                    pst.setDouble(6,  numBR(rs, "ESTOQUE_0"));
                    pst.setDouble(7,  numBR(rs, "ESTOQUE_MINIMO_0"));
                    pst.setDouble(8,  numBR(rs, "ESTOQUE_MAXIMO_0"));
                    pst.setDouble(9,  embalagem);
                    pst.setDouble(10, numBR(rs, "CUSTO_UNITARIO"));
                    pst.setDouble(11, numBR(rs, "CUSTO_MEDIO"));
                    pst.setDouble(12, numBR(rs, "PRECO_PROMOCAO"));
                    pst.setDouble(13, numBR(rs, "PRECO_VENDA"));
                    pst.setDouble(14, numBR(rs, "COMISSAO"));
                    pst.setString(15, FarmaxUtil.dataHora(rs, "DT_CADASTRO"));
                    pst.setDouble(16, numBR(rs, "PRECO_VENDA_1"));
                    pst.setDouble(17, numBR(rs, "PRECO_VENDA_2"));
                    pst.setDouble(18, numBR(rs, "PRECO_VENDA_3"));   // PMC (era preco_venda4)
                    pst.setString(19, fit(FarmaxUtil.txt(rs.getString("REGISTROMS")), 20));
                    pst.setString(20, fit(genero, 3));
                    pst.setString(21, inativo ? "0" : "1");
                    pst.setString(22, fit(FarmaxUtil.txt(rs.getString("ORIGEM")), 1));
                    setIntOrNull(pst, 23, idFab);
                    setIntOrNull(pst, 24, idCat);
                    setIntOrNull(pst, 25, idSub);
                    pst.setString(26, tipoMed);
                    setIntOrNull(pst, 27, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(28, cstCfop[1]);
                    setIntOrNull(pst, 29, idNcm);
                    setIntOrNull(pst, 30, idCest);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[FarmaxProdutoStep] CD_PRODUTO=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto cd=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[FarmaxProdutoStep] inativos na origem: " + inativos
            + (somenteAtivos ? " (nenhum migrado — filtro 'só ativos')" : " (migrados como inativos)")
            + " | barras iguais ao código interno (descartadas): " + barrasIguaisAoCodigo);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    // ── lookups ──────────────────────────────────────────────────────────────

    /** SCRIPT: LISTA POSITIVA→POSITIVA, LISTA NEGATIVA→NEGATIVA, LISTA NEUTRO→NEUTRA, resto nulo. */
    static String tipoMed(String descricaoLista) {
        String d = FarmaxUtil.txt(descricaoLista).toUpperCase();
        if (d.contains("POSITIVA")) return "POSITIVA";
        if (d.contains("NEGATIVA")) return "NEGATIVA";
        if (d.contains("NEUTR"))    return "NEUTRA";
        return "";
    }

    private Map<Integer, String> carregarTexto(Connection fb, String sql) {
        Map<Integer, String> mapa = new HashMap<Integer, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(sql);
            while (rs.next()) {
                Integer k = toIntOrNull(rs.getString(1));
                if (k != null) mapa.put(k, FarmaxUtil.txt(rs.getString(2)));
            }
        } catch (SQLException e) {
            LOG.warning("[FarmaxProdutoStep] " + sql + " -> " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    // ── CST / CFOP ───────────────────────────────────────────────────────────

    /** {@code codigotributario → id} da tabela pedida ('A' = CST normal, 'B' = CSOSN simples). */
    private Map<String, Integer> carregarCst(Connection my, String tabela) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = rs.getString(2);
                if (cod == null || !tabela.equals(rs.getString(3))) continue;
                mapa.put(cod.trim(), Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        LOG.info("[FarmaxProdutoStep] CST tabela '" + tabela + "': " + mapa.size() + " codigo(s)");
        return mapa;
    }

    /**
     * SIMPLES (tabela 'B') — tradução da cascata do SCRIPT sobre {@code SITUACAOTRIBUTARIA}:
     * 0/10/20 → 102; 40 → 300; 41 → 400; 50 → 300; 51 → 300; 60 → 500; 70 → 102; 90 → 900.
     */
    static int[] resolverSimples(String raw, Map<String, Integer> mapaCstB) {
        String v = normalizar(raw);
        String alvo;
        if (v.isEmpty() || eq(v, 0) || eq(v, 10) || eq(v, 20)) alvo = "102";
        else if (eq(v, 40) || eq(v, 50) || eq(v, 51))          alvo = "300";
        else if (eq(v, 41))                                    alvo = "400";
        else if (eq(v, 60))                                    alvo = "500";
        else if (eq(v, 70))                                    alvo = "102";
        else if (eq(v, 90))                                    alvo = "900";
        else                                                   alvo = v;
        if (!mapaCstB.containsKey(alvo)) alvo = "102";
        Integer id = mapaCstB.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, "500".equals(alvo) ? CFOP_ST : CFOP_PADRAO };
    }

    /**
     * NORMAL (tabela 'A') — no regime normal a própria {@code SITUACAOTRIBUTARIA} já é o CST
     * (00, 10, 20, 40, 41, 50, 51, 60, 70, 90); o que não existir na tabela cai em '00'.
     */
    static int[] resolverNormal(String raw, Map<String, Integer> mapaCstA) {
        String v = normalizar(raw);
        String alvo = v.isEmpty() ? "00" : v;
        if (!mapaCstA.containsKey(alvo)) alvo = "00";
        Integer id = mapaCstA.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, "60".equals(alvo) ? CFOP_ST : CFOP_PADRAO };
    }

    /** Só dígitos, sem parte decimal e sem zeros à esquerda; código de 1 dígito vira 2. */
    static String normalizar(String raw) {
        if (raw == null) return "";
        String v = raw.trim();
        int decimal = v.length();
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c == '.' || c == ',') { decimal = i; break; }
        }
        v = v.substring(0, decimal).replaceAll("[^0-9]", "");
        if (v.isEmpty()) return "";
        int i = 0;
        while (i < v.length() - 1 && v.charAt(i) == '0') i++;
        v = v.substring(i);
        if ("0".equals(v)) return "00";
        return v.length() == 1 ? "0" + v : v;
    }

    private static boolean eq(String v, int n) {
        return v.equals(String.valueOf(n)) || v.equals(n < 10 ? "0" + n : String.valueOf(n));
    }

    // ── auxiliares ───────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> mapaInt(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<Integer, Integer>) o : new HashMap<Integer, Integer>();
    }

    private static Integer chave(Map<Integer, Integer> mapa, String valor) {
        Integer k = toIntOrNull(valor);
        return k == null ? null : mapa.get(k);
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v.intValue()); else pst.setNull(idx, Types.INTEGER);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}

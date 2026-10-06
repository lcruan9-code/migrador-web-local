package br.com.lcsistemas.syspdv.ecocentauro.step;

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
 * ECO CENTAURO ({@code TESTPRODUTOGERAL} ⋈ {@code TESTPRODUTO}) → {@code lc_sistemas.produto}.
 *
 * <p>SCRIPT: o cadastro do produto está em {@code TESTPRODUTOGERAL} e o que é <b>por empresa</b>
 * (preço, custo, estoque, grupo/subgrupo, ativo) em {@code TESTPRODUTO}, com
 * {@code WHERE pr.empresa = 1}. {@code auto_increment = 100000}.
 *
 * <p>Depois do insert o script liga {@code pode_desconto}, {@code pode_fracionado} e
 * {@code pode_balanca} para todo mundo — é o padrão desse cliente.
 *
 * <p><b>Estoque.</b> O que vai para o LC é o estoque <b>físico</b> — disponível mais
 * reservado. Ver {@link #estoqueFisico(double, double)}.
 *
 * <p><b>Tributação.</b> O CST sai do {@code TESTGRUPOICMS.CSF} pela cascata do script
 * (000→102, 010→202, 020→101, 030→300, 040/050→400, 060→500, 070→202, 090→900) e depois passa
 * pela escada normal do Simples. No regime NORMAL o próprio CSF já é o CST. CFOP de ST para
 * 60/500.
 */
public class EcoProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;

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
        Map<String, String>  csfPorGrupo = carregarCsf(fb);

        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaUnid = ctx.getMapaUnidade();
        Map<String, Integer> mapaFab  = mapaTexto(ctx, EcoFabricanteStep.CHAVE_MAPA);
        Map<String, Integer> mapaCat  = mapaTexto(ctx, EcoCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaSub  = mapaTexto(ctx, EcoSubcategoriaStep.CHAVE_MAPA);

        LOG.info("[EcoProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | somenteAtivos=" + somenteAtivos + " | grupos de ICMS=" + csfPorGrupo.size());

        int ins = 0, ign = 0, err = 0, inativos = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT p.CODIGO, p.DESCRICAO, p.DESCRICAOREDUZIDA, p.CODIGOBARRA, p.REFERENCIA, "
                + "p.PESOBRUTO, p.PESOLIQUIDO, p.DATACADASTRO, p.CLASSIFICACAOFISCAL, "
                + "p.CODIGOSITPIS, p.ALIQPIS, p.CODIGOSITCOFINS, p.ALIQCOFINS, p.EMBALAGEM, "
                + "p.FABRICANTE, p.GRUPOICMS, "
                + "pr.CUSTOFABRICA, pr.CUSTOMEDIO, pr.ESTOQUEMINIMO, pr.ESTOQUEMAXIMO, pr.ATIVO, "
                + "pr.PRPRATICADO, pr.ESTDISPONIVEL, pr.ESTRESERVADO, pr.PRATACADO, "
                + "pr.GRUPO, pr.SUBGRUPO "
                + "FROM TESTPRODUTOGERAL p "
                + "LEFT JOIN TESTPRODUTO pr ON p.CODIGO = pr.PRODUTO "
                + "WHERE pr.EMPRESA = " + EcoUtil.EMPRESA_ORIGEM);

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, nome, descricao, codigo_barras, "
                + "referencia, peso_bruto, peso_liquido, datahora_cadastro, trib_genero, "
                + "trib_pissaida, trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, "
                + "preco_custo, custo_medio, estoque_minimo, estoque_max, ativo, preco_venda, "
                + "estoque, preco_venda2, pode_desconto, pode_fracionado, pode_balanca, "
                + "id_fabricante, id_ncm, id_cst, id_cfop, id_unidade, id_categoria, "
                + "id_subcategoria, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?, 'S','S','S', "
                + "?,?,?,?,?, ?,?, " + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = EcoUtil.txt(rs.getString("DESCRICAO"));
                if (nome.isEmpty()) { ign++; continue; }

                boolean inativo = !"S".equalsIgnoreCase(EcoUtil.txt(rs.getString("ATIVO")));
                if (inativo) inativos++;
                if (inativo && somenteAtivos) { ign++; continue; }

                String ncm = EcoNcmStep.norm(rs.getString("CLASSIFICACAOFISCAL"));
                String genero = ncm.length() >= 2 ? ncm.substring(0, 2) : "";

                Integer idNcm  = ncm.isEmpty() ? null : mapaNcm.get(ncm);
                Integer idUnid = mapaUnid.get(EcoUnidadeStep.norm(rs.getString("EMBALAGEM")));
                Integer idFab  = mapaFab.get(EcoUtil.txt(rs.getString("FABRICANTE")));
                Integer idCat  = mapaCat.get(EcoUtil.txt(rs.getString("GRUPO")));
                Integer idSub  = mapaSub.get(EcoUtil.txt(rs.getString("GRUPO")));

                String csf = EcoUtil.txt(csfPorGrupo.get(EcoUtil.txt(rs.getString("GRUPOICMS"))));
                int[] cstCfop = simples ? resolverSimples(csf, mapaCst) : resolverNormal(csf, mapaCst);

                try {
                    pst.setString(1,  fit(EcoUtil.txt(rs.getString("CODIGO")), 50));
                    pst.setString(2,  fit(nome, 250));
                    pst.setString(3,  fit(EcoUtil.txt(rs.getString("DESCRICAOREDUZIDA")), 250));
                    pst.setString(4,  fit(EcoUtil.txt(rs.getString("CODIGOBARRA")), 15));
                    pst.setString(5,  fit(EcoUtil.txt(rs.getString("REFERENCIA")), 50));
                    pst.setDouble(6,  numBR(rs, "PESOBRUTO"));
                    pst.setDouble(7,  numBR(rs, "PESOLIQUIDO"));
                    pst.setString(8,  EcoUtil.dataHora(rs, "DATACADASTRO"));
                    pst.setString(9,  fit(genero, 3));
                    pst.setString(10, fit(EcoUtil.txt(rs.getString("CODIGOSITPIS")), 2));
                    pst.setDouble(11, numBR(rs, "ALIQPIS"));
                    pst.setString(12, fit(EcoUtil.txt(rs.getString("CODIGOSITCOFINS")), 2));
                    pst.setDouble(13, numBR(rs, "ALIQCOFINS"));
                    pst.setDouble(14, numBR(rs, "CUSTOFABRICA"));
                    pst.setDouble(15, numBR(rs, "CUSTOMEDIO"));
                    pst.setDouble(16, numBR(rs, "ESTOQUEMINIMO"));
                    pst.setDouble(17, numBR(rs, "ESTOQUEMAXIMO"));
                    pst.setString(18, inativo ? "0" : "1");
                    pst.setDouble(19, numBR(rs, "PRPRATICADO"));
                    pst.setDouble(20, estoqueFisico(numBR(rs, "ESTDISPONIVEL"),
                                                    numBR(rs, "ESTRESERVADO")));
                    pst.setDouble(21, numBR(rs, "PRATACADO"));
                    setIntOrNull(pst, 22, idFab);
                    setIntOrNull(pst, 23, idNcm);
                    setIntOrNull(pst, 24, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(25, cstCfop[1]);
                    setIntOrNull(pst, 26, idUnid);
                    setIntOrNull(pst, 27, idCat);
                    setIntOrNull(pst, 28, idSub);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[EcoProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TESTPRODUTOGERAL: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[EcoProdutoStep] inativos na origem: " + inativos
            + (somenteAtivos ? " (nenhum migrado — filtro 'só ativos')" : " (migrados como inativos)"));
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    // ── tributação ───────────────────────────────────────────────────────────

    /** {@code TESTGRUPOICMS.CODIGOID → CSF}. */
    private Map<String, String> carregarCsf(Connection fb) {
        Map<String, String> mapa = new HashMap<String, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODIGOID, CSF FROM TESTGRUPOICMS");
            while (rs.next()) mapa.put(EcoUtil.txt(rs.getString(1)), EcoUtil.txt(rs.getString(2)));
        } catch (SQLException e) {
            LOG.warning("[EcoProdutoStep] TESTGRUPOICMS: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /**
     * O estoque que vai para o LC: o que está <b>fisicamente na loja</b>.
     *
     * <p>O ECO reparte a mesma mercadoria em colunas por situação. {@code ESTDISPONIVEL} é só o
     * que está livre para vender; o que já foi separado para um pedido sai dali e vai para o
     * {@code ESTRESERVADO}, <b>sem sair do depósito</b> — o extrato
     * ({@code TESTEXTRATOESTOQUE}) mostra o par: cancelar o pedido devolve a quantidade ao
     * disponível e o total não se mexe; só quando o pedido é faturado o total cai. É por isso
     * que a tela do ECO mostra a soma, e foi daí que saiu a diferença que o cliente viu
     * (13 na tela, 11 no LC).
     *
     * <p>Somar é obrigatório porque <b>pedido não migra</b>: não há no LC nada que devolva essas
     * unidades ao disponível depois, então elas simplesmente não entrariam. No banco de
     * referência eram 31 produtos de 4.625 e 60 unidades — dois deles chegariam zerados ao LC
     * existindo na loja.
     *
     * <p>{@code ESTPEDIDO} fica de fora de propósito: aquilo é pedido de compra ao fornecedor,
     * mercadoria que ainda não chegou.
     */
    static double estoqueFisico(double disponivel, double reservado) {
        return disponivel + reservado;
    }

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
        return mapa;
    }

    /** SCRIPT: CSF → CSOSN (000→102, 010→202, 020→101, 030→300, 040/050→400, 060→500, 070→202, 090→900). */
    static String csosnDoCsf(String csf) {
        String v = normalizar(csf);
        if (v.isEmpty()) return "102";
        if (v.equals("0"))  return "102";
        if (v.equals("10")) return "202";
        if (v.equals("20")) return "101";
        if (v.equals("30")) return "300";
        if (v.equals("40") || v.equals("50")) return "400";
        if (v.equals("60")) return "500";
        if (v.equals("70")) return "202";
        if (v.equals("90")) return "900";
        return v;
    }

    /** SIMPLES (tabela 'B'): o CSOSN do CSF; o que não existir na tabela cai em 102. */
    static int[] resolverSimples(String csf, Map<String, Integer> mapaCstB) {
        String alvo = csosnDoCsf(csf);
        if (!mapaCstB.containsKey(alvo)) alvo = "102";
        Integer id = mapaCstB.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, "500".equals(alvo) ? CFOP_ST : CFOP_PADRAO };
    }

    /** NORMAL (tabela 'A'): o próprio CSF já é o CST (000, 010, 020…); fora da tabela cai em 00. */
    static int[] resolverNormal(String csf, Map<String, Integer> mapaCstA) {
        String v = normalizar(csf);
        String alvo = v.isEmpty() ? "00" : (v.length() == 1 ? "0" + v : v);
        if (!mapaCstA.containsKey(alvo)) alvo = "00";
        Integer id = mapaCstA.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, "60".equals(alvo) ? CFOP_ST : CFOP_PADRAO };
    }

    /** Só dígitos, sem zeros à esquerda ('060' → '60', '000' → ''). */
    static String normalizar(String raw) {
        if (raw == null) return "";
        String v = raw.trim().replaceAll("[^0-9]", "");
        int i = 0;
        while (i < v.length() && v.charAt(i) == '0') i++;
        return v.substring(i);
    }

    // ── auxiliares ───────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaTexto(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v.intValue()); else pst.setNull(idx, Types.INTEGER);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}

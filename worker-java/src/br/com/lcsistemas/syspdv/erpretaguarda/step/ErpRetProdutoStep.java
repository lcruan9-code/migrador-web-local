package br.com.lcsistemas.syspdv.erpretaguarda.step;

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
 * ERP RETAGUARDA ({@code PRODUTO}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p><b>Tributação pelo regime da tela, e a origem tem os dois campos.</b> O script do setor só
 * resolvia o SIMPLES ({@code where c.tabela = 'B'}); a origem guarda {@code CSOSN} <i>e</i>
 * {@code CSTICMS} em colunas separadas, então cada regime lê a sua: SIMPLES &rarr; {@code CSOSN}
 * na tabela 'B', NORMAL &rarr; {@code CSTICMS} na tabela 'A'. Medido em 24/11/2026 na base de
 * referência: {@code CSOSN} é '102' nos 2.475 produtos e {@code CSTICMS} é '00' nos 2.475 — os
 * dois com um valor só, então a escolha entre as colunas <b>não foi exercitada por variedade de
 * dado</b>, só pelo padrão. A cascata de CSOSN é a do script (0,10,20 &rarr; 102; 40,50,51 &rarr;
 * 300; 60 &rarr; 500; 90 &rarr; 900) e o CFOP acompanha: 355 na substituição tributária, 289 no
 * resto.
 *
 * <p><b>O código de barras vai como está, sem tirar letra.</b> 53 dos 2.475 têm letra ou símbolo
 * ({@code 9033474LP03346}, {@code 000350937#0000}, {@code 03-3588}). Tirar as letras de
 * "9033474LP03346" produziria "903347403346" — <b>12 dígitos que podem passar por um GTIN-12 que
 * ninguém cadastrou</b>. Quem julga é o corretor de GTIN do {@code AjusteGeralStep}, que move o
 * valor não-escaneável para outro campo em vez de inventar número. O maior código da base tem 14
 * caracteres, então nada é truncado pelos 15 do destino.
 *
 * <p><b>Fornecedor: por código primeiro, nome só como reserva.</b> O script casava
 * {@code ult_fornecedor_descricao = fornecedor.razao_social} — por nome. A origem também tem
 * {@code ULTFORN}, que é o código, e código não erra por grafia. Nesta base nenhum dos dois está
 * preenchido ({@code ULTFORN} = 0 e {@code ULT_FORNECEDOR_DESCRICAO} vazio nos 2.475), porque não
 * há fornecedor cadastrado — ver {@link ErpRetFornecedorStep}.
 *
 * <p><b>Estoque:</b> {@code QTD_ATUAL} soma 2.125,000 com <b>312 produtos negativos</b> somando
 * −459,000; quem zera os negativos é o {@code AjusteGeralStep}, no fim, para todos os sistemas.
 * O {@code update ... where qtd_atual > 100000} que o script deixava comentado não dispara aqui
 * (nenhum produto passa de 100.000).
 */
public class ErpRetProdutoStep extends StepBase {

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
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaCest = ctx.getMapaCest();
        Map<String, Integer> mapaUni  = mapaTexto(ctx, ErpRetUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaCat  = mapaTexto(ctx, ErpRetUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaFab  = mapaTexto(ctx, ErpRetFabricanteStep.CHAVE_MAPA);
        Map<String, Integer> mapaForn = mapaTexto(ctx, ErpRetUtil.MAPA_FORNECEDOR);
        Map<String, Integer> fornPorNome = indicePorRazao(my);

        LOG.info("[ErpRetProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | tabela CST '" + (simples ? "B" : "A") + "' com " + mapaCst.size() + " codigo(s)"
            + " | unidades=" + mapaUni.size() + " categorias=" + mapaCat.size()
            + " marcas=" + mapaFab.size() + " fornecedores=" + mapaForn.size()
            + " (por nome: " + fornPorNome.size() + ")");

        int ins = 0, ign = 0, err = 0, fornPorCodigo = 0, fornPorRazao = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, CODBARRA, DESCRICAO, PREFIXO_BALANCA, GRUPO, FK_MARCA, UNIDADE, "
                + "NCM, CEST, CSOSN, CSTICMS, ORIGEM, PR_CUSTO, PR_VENDA, PRECO_ATACADO, "
                + "QTD_ATUAL, ATIVO, ULTFORN, ULT_FORNECEDOR_DESCRICAO FROM PRODUTO");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, nome, descricao, "
                + "referencia, preco_compra, preco_custo, custo_medio, preco_venda, "
                + "preco_venda2, estoque, pode_balanca, pode_fracionado, origem_produto, "
                + "tipo_produto, trib_genero, datahora_cadastro, ativo, id_unidade, "
                + "id_categoria, id_fabricante, id_fornecedor, id_ncm, id_cest, id_cst, "
                + "id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,'PRODUTO', ?, NOW(), ?, "
                + "?,?,?,?, ?,?, ?,?, " + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = ErpRetUtil.txt(rs, "DESCRICAO");
                if (nome.isEmpty()) { ign++; continue; }   // SCRIPT: length(descricao) >= 1

                String codigo = ErpRetUtil.txt(rs, "CODIGO");
                String barra = ErpRetUtil.txt(rs, "CODBARRA");
                String prefixo = ErpRetUtil.txt(rs, "PREFIXO_BALANCA");
                boolean balanca = prefixo.length() > 1;   // SCRIPT: length(prefixo_balanca) > 1

                String ncm = ErpRetNcmStep.norm(ErpRetUtil.txt(rs, "NCM"));
                String cest = ErpRetCestStep.norm(ErpRetUtil.txt(rs, "CEST"));

                Integer idUni = mapaUni.get(ErpRetUtil.unidade(ErpRetUtil.txt(rs, "UNIDADE")));
                Integer idCat = mapaCat.get(ErpRetUtil.txt(rs, "GRUPO"));
                Integer idFab = mapaFab.get(ErpRetUtil.txt(rs, "FK_MARCA"));
                Integer idNcm = ncm.isEmpty() ? null : mapaNcm.get(ncm);
                Integer idCest = cest.isEmpty() ? null : mapaCest.get(cest);

                Integer idForn = null;
                int codForn = ErpRetUtil.inteiro(rs, "ULTFORN");
                if (codForn > 0) idForn = mapaForn.get(String.valueOf(codForn));
                if (idForn != null) {
                    fornPorCodigo++;
                } else {
                    String razao = ErpRetUtil.txt(rs, "ULT_FORNECEDOR_DESCRICAO").toUpperCase();
                    if (!razao.isEmpty()) idForn = fornPorNome.get(razao);
                    if (idForn != null) fornPorRazao++;
                }

                int[] cstCfop = resolver(
                    ErpRetUtil.txt(rs, simples ? "CSOSN" : "CSTICMS"), mapaCst, simples);
                double custo = ErpRetUtil.clamp(rs.getDouble("PR_CUSTO"));

                try {
                    pst.setString(1,  fit(codigo, 50));
                    pst.setString(2,  fit(barra, 15));
                    pst.setString(3,  fit(nome, 250));
                    pst.setString(4,  fit(nome, 250));
                    pst.setString(5,  fit(prefixo, 50));
                    pst.setDouble(6,  custo);                                   // preco_compra
                    pst.setDouble(7,  custo);                                   // preco_custo
                    pst.setDouble(8,  custo);                                   // custo_medio
                    pst.setDouble(9,  ErpRetUtil.clamp(rs.getDouble("PR_VENDA")));
                    pst.setDouble(10, ErpRetUtil.clamp(rs.getDouble("PRECO_ATACADO")));
                    pst.setDouble(11, ErpRetUtil.clamp(rs.getDouble("QTD_ATUAL")));
                    pst.setString(12, balanca ? "S" : "N");
                    pst.setString(13, balanca ? "S" : "N");
                    pst.setString(14, origem(ErpRetUtil.txt(rs, "ORIGEM")));
                    pst.setString(15, ncm.isEmpty() ? "" : ncm.substring(0, 2)); // trib_genero
                    pst.setString(16, "S".equalsIgnoreCase(ErpRetUtil.txt(rs, "ATIVO")) ? "1" : "0");
                    setIntOrNull(pst, 17, idUni);
                    setIntOrNull(pst, 18, idCat);
                    setIntOrNull(pst, 19, idFab);
                    setIntOrNull(pst, 20, idForn);
                    setIntOrNull(pst, 21, idNcm);
                    setIntOrNull(pst, 22, idCest);
                    setIntOrNull(pst, 23, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(24, cstCfop[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ErpRetProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTO: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[ErpRetProdutoStep] " + ins + " produto(s); fornecedor achado por codigo em "
            + fornPorCodigo + " e por nome em " + fornPorRazao + ".");

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A origem do produto (0 = nacional); vazio vira 0. */
    static String origem(String raw) {
        String so = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        return so.isEmpty() ? "0" : so.substring(0, 1);
    }

    /**
     * A cascata de CSOSN do SCRIPT: fora da tabela &rarr; 102; 0, 10 e 20 &rarr; 102;
     * 40, 50 e 51 &rarr; 300; 60 &rarr; 500; 90 &rarr; 900; senão ele mesmo.
     */
    static String csosnDoCodigo(String bruto) {
        String so = bruto == null ? "" : bruto.replaceAll("[^0-9]", "");
        if (so.isEmpty()) return "102";
        int n;
        try { n = Integer.parseInt(so); } catch (NumberFormatException e) { return "102"; }
        if (n == 0 || n == 10 || n == 20) return "102";
        if (n == 40 || n == 50 || n == 51) return "300";
        if (n == 60) return "500";
        if (n == 90) return "900";
        return String.valueOf(n);
    }

    /**
     * O par {id_cst, id_cfop} para o regime escolhido na tela.
     *
     * <p>SIMPLES: o {@code CSOSN} passa pela cascata e procura na tabela 'B'. NORMAL: o
     * {@code CSTICMS} vai direto para a tabela 'A', com dois dígitos; o que não existir lá cai
     * em 00 — nunca em {@code id_cst} nulo, que faria o {@code GrupoTributacaoStep} (INNER JOIN
     * em cst) não gerar grupo nenhum.
     */
    static int[] resolver(String bruto, Map<String, Integer> mapaCst, boolean simples) {
        String alvo;
        if (simples) {
            alvo = csosnDoCodigo(bruto);
        } else {
            String so = bruto == null ? "" : bruto.replaceAll("[^0-9]", "");
            if (so.isEmpty()) so = "0";
            if (so.length() > 2) so = so.substring(so.length() - 2);
            alvo = so.length() == 1 ? "0" + so : so;
        }
        if (!mapaCst.containsKey(alvo)) alvo = simples ? "102" : "00";
        Integer id = mapaCst.get(alvo);
        boolean st = "500".equals(alvo) || "201".equals(alvo) || "60".equals(alvo)
                  || "10".equals(alvo) || "70".equals(alvo);
        return new int[]{ id != null ? id.intValue() : -1, st ? CFOP_ST : CFOP_PADRAO };
    }

    /** {@code fornecedor.razao_social} em maiúsculas &rarr; id, a reserva do casamento por nome. */
    private Map<String, Integer> indicePorRazao(Connection my) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, UPPER(razao_social) FROM lc_sistemas.fornecedor");
            while (rs.next()) {
                String r = rs.getString(2) == null ? "" : rs.getString(2).trim();
                if (!r.isEmpty() && !mapa.containsKey(r)) mapa.put(r, Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[ErpRetProdutoStep] indice de fornecedor por razao: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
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

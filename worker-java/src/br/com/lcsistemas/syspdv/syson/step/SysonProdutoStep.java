package br.com.lcsistemas.syspdv.syson.step;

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
 * SYSON ({@code cadproduto}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>SCRIPT: {@code auto_increment = 100000}, {@code where length(descricao)>=1}.
 *
 * <p><b>O código do produto é o código de barras.</b> A chave {@code cadproduto.id} é um
 * {@code decimal(15,0)} que guarda o EAN lido na balança/leitora: 4.742 dos 4.973 produtos da
 * base de referência têm 13 dígitos. Vai para {@code codigo_barras} (como no script) e também
 * para {@code codigo}, que é por onde o operador procura o produto no LC — o script deixava o
 * código interno vazio.
 *
 * <p><b>Tributação pelo regime, nunca por heurística.</b> A origem tem a coluna {@code CTS},
 * mas ela vem {@code '0'} nos 4.973 produtos: não há CST gravado. Então o CST sai do regime
 * escolhido no portal — SIMPLES usa a tabela 'B' (CSOSN 102), NORMAL usa a 'A' (CST 00) — e o
 * CFOP acompanha (355 quando for substituição tributária, senão 289). Se algum cliente vier com
 * {@code CTS} preenchido, o valor é respeitado dentro do regime.
 *
 * <p><b>Atacado.</b> {@code preco_atacado} + {@code Qtde_Atacado} viram o segundo preço; a
 * unidade do atacado só é preenchida quando existe quantidade mínima, como no script.
 */
public class SysonProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    private static final int CFOP_ST     = 355;
    private static final int CFOP_PADRAO = 289;

    /** Acima disso é erro de digitação no estoque, não saldo: o script zera. */
    private static final double ESTOQUE_ABSURDO = 1000000.0;

    /** Tamanho da coluna {@code codigo_barras} do LC. */
    private static final int MAX_BARRAS = 15;
    /** Menos que isso não é código de barras — é o código sequencial do cadastro. */
    private static final int MIN_BARRAS = 8;

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaUnid = mapaTexto(ctx, SysonUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mapaCat  = mapaTexto(ctx, SysonCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaSub  = mapaTexto(ctx, SysonSubcategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaFab  = mapaTexto(ctx, SysonFabricanteStep.CHAVE_MAPA);
        Map<String, Integer> mapaForn = mapaTexto(ctx, SysonFornecedorStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaCatId  = mapaInteiro(ctx, SysonCategoriaStep.CHAVE_MAPA_ID);
        Map<Integer, Integer> mapaFornId = mapaInteiro(ctx, SysonFornecedorStep.CHAVE_MAPA_ID);

        LOG.info("[SysonProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL"));

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT id, descricao, unidade, preco, preco_venda, preco_atacado, Qtde_Atacado, "
                + "preco_promocao, ICMS, NCM, CTS, estoque, estoqueminimo, UsarBalanca, grupo, "
                + "Subgrupo, marca, idcategoria, fornecedor, idFornecedor, ForaDeUso, comissao, "
                + "obs FROM cadproduto WHERE CHAR_LENGTH(TRIM(descricao)) >= 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, nome, preco_custo, "
                + "preco_venda, preco_venda2, qtd_minimapv2, id_unidadeatacado2, preco_promocao, "
                + "trib_icmsaliqsaida, estoque, estoque_minimo, pode_balanca, ativo, comissao, "
                + "observacoes, id_unidade, id_ncm, id_categoria, id_subcategoria, id_fabricante, "
                + "id_fornecedor, id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, " + ID_EMPRESA + ")");

            while (rs.next()) {
                String nome = SysonUtil.txt(rs.getString("descricao"));
                if (nome.isEmpty()) { ign++; continue; }

                String codigo = SysonUtil.txt(rs.getString("id"));
                int ponto = codigo.indexOf('.');
                if (ponto >= 0) codigo = codigo.substring(0, ponto);   // decimal(15,0) chega "123.0"
                String barras = codigoDeBarras(codigo);

                String ncm = SysonNcmStep.norm(rs.getString("NCM"));
                Integer idNcm  = ncm.isEmpty() ? null : mapaNcm.get(ncm);
                Integer idUnid = mapaUnid.get(SysonUtil.unidade(rs.getString("unidade")));
                Integer idSub  = mapaSub.get(SysonUtil.upper(rs.getString("Subgrupo")));
                Integer idFab  = mapaFab.get(SysonUtil.upper(rs.getString("marca")));

                // a categoria por id é a ligação certa; o grupo digitado é o plano B
                Integer idCat = mapaCatId.get(toIntOrNull(SysonUtil.txt(rs.getString("idcategoria"))));
                if (idCat == null) idCat = mapaCat.get(SysonUtil.upper(rs.getString("grupo")));

                Integer idForn = mapaFornId.get(toIntOrNull(SysonUtil.txt(rs.getString("idFornecedor"))));
                if (idForn == null) idForn = mapaForn.get(SysonUtil.upper(rs.getString("fornecedor")));

                int[] cstCfop = simples ? resolverSimples(rs.getString("CTS"), mapaCst)
                                        : resolverNormal(rs.getString("CTS"), mapaCst);

                double qtdAtacado = numBR(rs, "Qtde_Atacado");
                double estoque = numBR(rs, "estoque");
                if (estoque > ESTOQUE_ABSURDO) estoque = 0.0;

                try {
                    pst.setString(1,  fit(codigo, 50));
                    pst.setString(2,  fit(barras, MAX_BARRAS));
                    pst.setString(3,  fit(nome, 250));
                    pst.setDouble(4,  numBR(rs, "preco"));
                    pst.setDouble(5,  numBR(rs, "preco_venda"));
                    pst.setDouble(6,  numBR(rs, "preco_atacado"));
                    pst.setDouble(7,  qtdAtacado);
                    if (qtdAtacado > 0 && idUnid != null) pst.setInt(8, idUnid.intValue());
                    else pst.setNull(8, Types.INTEGER);
                    pst.setDouble(9,  numBR(rs, "preco_promocao"));
                    pst.setDouble(10, numBR(rs, "ICMS"));
                    pst.setDouble(11, estoque);
                    pst.setDouble(12, numBR(rs, "estoqueminimo"));
                    pst.setString(13, balanca(rs.getString("UsarBalanca")));
                    pst.setString(14, SysonUtil.ativo(rs.getString("ForaDeUso")) ? "1" : "0");
                    pst.setDouble(15, numBR(rs, "comissao"));
                    pst.setString(16, SysonUtil.txt(rs.getString("obs")));
                    setIntOrNull(pst, 17, idUnid);
                    setIntOrNull(pst, 18, idNcm);
                    setIntOrNull(pst, 19, idCat);
                    setIntOrNull(pst, 20, idSub);
                    setIntOrNull(pst, 21, idFab);
                    setIntOrNull(pst, 22, idForn);
                    setIntOrNull(pst, 23, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(24, cstCfop[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SysonProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cadproduto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * O código só vira código de barras quando tem cara de um.
     *
     * <p>A chave do produto é o EAN na maioria dos casos (4.742 dos 4.973 com 13 dígitos), mas
     * não em todos: a base tem 44 produtos com código de 2 dígitos, que é numeração interna.
     * Gravar isso em {@code codigo_barras} faria o PDV bipar o produto errado, então o código
     * curto fica só no {@code codigo}.
     */
    static String codigoDeBarras(String codigo) {
        String so = codigo == null ? "" : codigo.replaceAll("[^0-9]", "");
        if (so.length() < MIN_BARRAS || so.length() > MAX_BARRAS) return "";
        return so.replaceAll("0+", "").isEmpty() ? "" : so;   // "00000000" não é código
    }

    /** SCRIPT: {@code if(usarbalanca='0','N','S')} — o campo é um int na origem. */
    static String balanca(String raw) {
        String v = SysonUtil.txt(raw);
        int ponto = v.indexOf('.');
        if (ponto >= 0) v = v.substring(0, ponto);
        return (v.isEmpty() || "0".equals(v)) ? "N" : "S";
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

    /** SIMPLES (tabela 'B'): sem CST na origem vale 102; 60 e 500 são ST. */
    static int[] resolverSimples(String cts, Map<String, Integer> mapaCstB) {
        String v = normalizar(cts);
        String alvo;
        if (v.isEmpty() || v.equals("10") || v.equals("20"))         alvo = "102";
        else if (v.equals("40") || v.equals("50") || v.equals("51")) alvo = "300";
        else if (v.equals("60"))                                     alvo = "500";
        else if (v.equals("90"))                                     alvo = "900";
        else                                                         alvo = v;
        if (!mapaCstB.containsKey(alvo)) alvo = "102";
        Integer id = mapaCstB.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, cfop(alvo) };
    }

    /** NORMAL (tabela 'A'): sem CST na origem vale 00; 102 volta a 00 e 500 vira 60. */
    static int[] resolverNormal(String cts, Map<String, Integer> mapaCstA) {
        String v = normalizar(cts);
        String alvo;
        if (v.isEmpty() || v.equals("102")) alvo = "00";
        else if (v.equals("400"))           alvo = "41";
        else if (v.equals("500"))           alvo = "60";
        else                                alvo = v.length() == 1 ? "0" + v : v;
        if (!mapaCstA.containsKey(alvo)) alvo = "00";
        Integer id = mapaCstA.get(alvo);
        return new int[]{ id != null ? id.intValue() : -1, cfop(alvo) };
    }

    private static int cfop(String alvo) {
        return ("500".equals(alvo) || "60".equals(alvo)) ? CFOP_ST : CFOP_PADRAO;
    }

    /** Só dígitos, sem zeros à esquerda ("0" → "", "060" → "60"). */
    static String normalizar(String raw) {
        if (raw == null) return "";
        String v = raw.trim().replaceAll("[^0-9]", "");
        int i = 0;
        while (i < v.length() && v.charAt(i) == '0') i++;
        return v.substring(i);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaTexto(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> mapaInteiro(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<Integer, Integer>) o : new HashMap<Integer, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v.intValue()); else pst.setNull(idx, Types.INTEGER);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}

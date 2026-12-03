package br.com.lcsistemas.syspdv.atxxpert.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * ATX XPERT (SQL Server dbo.PRODUTOS) → lc_sistemas.produto
 *
 * <p>Base de referência: CONVENIENCIA POSTO SANTA CECILIA, 534 produtos, MEDIDO em 03/12/2026.
 *
 * <p><b>O preço de venda não está no cadastro do produto.</b> Ele mora em
 * {@code PRODUTOSPORLOCALVENDA.VALOR1}, uma linha por (produto, local). São dois locais —
 * 1 ESTOQUE e 2 LOJA CONVENIENCIA — e só o segundo tem preço: VALOR1 &gt; 0 em <b>532</b> dos 534
 * no local 2 contra <b>8</b> no local 1. Confirmado por fora: dos 372 produtos que já venderam,
 * o preço do último item vendido bate com esse VALOR1 em <b>369</b> (os 3 restantes vendem
 * abaixo do cadastro desde 2024 — o cadastro é o preço vigente).
 *
 * <p>O script do setor fixa {@code id_localvendas = 2 AND id_filial = 15470}. Os dois são id do
 * cliente dentro do script, e o segundo está <b>errado</b>: a filial desta base é 17878, então
 * aquele filtro devolve preço NULL em 100% dos produtos. Aqui o local sai do próprio produto
 * ({@code PRODUTOS.ID_LOCALVENDAS}) e a filial não entra no filtro; se o local do produto não
 * tiver preço, vale o maior VALOR1 entre os locais daquele produto.
 *
 * <p><b>CST/CFOP pelo regime</b> (CONTRATO §5) — ver {@link #resolverCstCfop}.
 *
 * <p>Outras armadilhas medidas nesta origem:
 * <ul>
 *   <li>{@code CODIGOBARRAPRODUTO} do produto é <b>NULL nos 534</b>; o código de barras vem todo
 *       da tabela {@code PRODUTOSCODBAR} (377 códigos, no máximo 1 por produto — o LEFT JOIN do
 *       script não duplica nesta base). 157 produtos ficam sem código.</li>
 *   <li>{@code CODIGOPRODUTO} <b>não é referência</b>: vazio em 533 e o único preenchido é um
 *       EAN-13. Mesma pegadinha do ECF FS.</li>
 *   <li>{@code VALOR1} é {@code real} (float) e traz artefato de arredondamento — 49,900002 ·
 *       39,900002 · 0,30000001. Daí o arredondamento para 3 casas.</li>
 *   <li>{@code CST_PIS}/{@code CST_COFINS} são {@code tinyint} 99 em 532 e 0 em 2. CST de PIS
 *       "00" não existe na tabela da NFC-e: o zero vira 99 (outras operações), que é o que o
 *       próprio script do setor faz no bloco de grupo de tributação.</li>
 *   <li>{@code QTDETOTAL} confere com a soma de {@code ESTOQUE.QTDEATUAL} em <b>534 de 534</b>,
 *       então o estoque sai do cadastro sem precisar somar o movimento.</li>
 * </ul>
 */
@SuppressWarnings("unchecked")
public class AtxXpertProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    static final int CFOP_VENDA = 289;
    static final int CFOP_ST    = 355;

    /** Par CST/CSOSN + CFOP resolvido para o regime do cliente. */
    static final class CstCfop {
        final String codigo; final int cfop;
        CstCfop(String codigo, int cfop) { this.codigo = codigo; this.cfop = cfop; }
    }

    /**
     * Traduz a tributação da origem para o CST do <b>regime escolhido no portal</b>.
     *
     * <p>A origem só tem CSOSN — não há coluna de CST de ICMS em {@code PRODUTOS} nem em
     * {@code GRUPOFISCAL}. Copiar o CSOSN direto acerta no SIMPLES e <b>erra calado no
     * NORMAL</b>: '102' e '500' não existem na tabela 'A' do LC, e o produto sai sem CST — o PDV
     * do cliente não emite.
     *
     * <p>MEDIDO (534 produtos, nenhum nulo): 378 em TIPOTRIBUTACAO 90/CSOSN 102, 154 em 60/500,
     * 1 em 0/101 e 1 em 0/500. O {@code TIPOTRIBUTACAO = 60} entra como reforço da ST porque é
     * exatamente o conjunto do CSOSN 500 — menos o que vem com tipo 0, que sem o reforço também
     * é pego pelo CSOSN. Perder a ST aqui faz o PDV cobrar ICMS já retido.
     */
    static CstCfop resolverCstCfop(int csosn, int tipoTributacao, boolean simples) {
        if (csosn == 500 || csosn == 60 || tipoTributacao == 60)
            return new CstCfop(simples ? "500" : "60", CFOP_ST);
        switch (csosn) {
            case 101: return new CstCfop(simples ? "101" : "00", CFOP_VENDA);
            case 103: return new CstCfop(simples ? "103" : "40", CFOP_VENDA);
            case 300: return new CstCfop(simples ? "300" : "41", CFOP_VENDA);
            case 400: return new CstCfop(simples ? "400" : "40", CFOP_VENDA);
            case 900: return new CstCfop(simples ? "900" : "90", CFOP_VENDA);
            default:  return new CstCfop(simples ? "102" : "00", CFOP_VENDA);
        }
    }

    /**
     * CST de PIS/COFINS no formato de 2 dígitos do destino. A origem grava {@code tinyint}, então
     * 99 chega como "99" e 0 como "0". Zero e nulo viram <b>99</b> (outras operações): "00" não é
     * CST de PIS válido e derrubaria a NFC-e.
     */
    static String cstPisCofins(Integer bruto) {
        if (bruto == null || bruto <= 0) return "99";
        String v = String.valueOf(bruto);
        if (v.length() == 1) v = "0" + v;
        return v.length() > 2 ? v.substring(v.length() - 2) : v;
    }

    /**
     * {@code CODIGOPRODUTO} só vira referência quando é mesmo um código do cliente. Um valor de
     * 12 a 14 dígitos é código de barras digitado no campo errado (o único preenchido nesta base
     * é um EAN-13) e não vai para a referência.
     */
    static String referenciaDe(String codigoProduto) {
        String c = codigoProduto == null ? "" : codigoProduto.trim();
        if (c.isEmpty()) return "";
        if (c.length() >= 12 && c.matches("[0-9]+")) return "";
        return c;
    }

    /** Arredonda para as 3 casas do destino, matando o artefato de float da origem. */
    static double tresCasas(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        return Math.round(v * 1000.0) / 1000.0;
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer> mapaUni  = mapa(ctx, "mapaUnidadeAtxXpert");
        Map<String, Integer> mapaCat  = mapa(ctx, "mapaCategoriaAtxXpert");
        Map<String, Integer> mapaFab  = mapa(ctx, "mapaFabricanteAtxXpert");
        Map<String, Integer> mapaNcm  = mapa(ctx, "mapaNcmAtxXpert");
        Map<String, Integer> mapaCstA = mapa(ctx, "mapaCstA");
        Map<String, Integer> mapaCstB = mapa(ctx, "mapaCstB");

        Map<String, String>  mapaBarras   = carregarBarras(ms);
        Map<String, double[]> precoPorLocal = carregarPrecoPorLocal(ms);  // "prod|local" → [v1, v2]
        Map<String, double[]> precoMaximo   = carregarPrecoMaximo(ms);    // "prod"       → [v1, v2]
        Map<String, String>  mapaLocal     = carregarLocais(ms);

        int ins = 0, err = 0, semPreco = 0, semBarras = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(ID_PRODUTOS AS VARCHAR(30)) AS idprod, NOMEPRODUTO, CODIGOPRODUTO, " +
                "UNIDADE, CAST(NCM AS VARCHAR(30)) AS ncm, " +
                "CAST(ID_GRUPOPRODUTOS AS VARCHAR(30)) AS idgrupo, " +
                "CAST(ID_MARCAS AS VARCHAR(30)) AS idmarca, " +
                "CAST(ID_LOCALVENDAS AS VARCHAR(30)) AS idlocal, " +
                "CSOSN, TIPOTRIBUTACAO, ORIGEMPRODUTO, CUSTOMEDIO, QTDETOTAL, DATACADASTRO, " +
                "DESCONTOMAXIMO, ATIVO, FRACIONAVEL, BALANCA, CODIGOANP, " +
                "CST_PIS, CST_COFINS, PERCSTPISCOFINS, ALIQUOTAICMS, CODIGOBARRAPRODUTO " +
                "FROM dbo.PRODUTOS WHERE LEN(LTRIM(RTRIM(ISNULL(NOMEPRODUTO,'')))) >= 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, codigo_barras, nome, referencia, ativo, origem_produto, " +
                "pode_balanca, pode_fracionado, preco_custo, custo_medio, " +
                "preco_venda, preco_venda2, estoque, desconto_max, datahora_cadastro, " +
                "comb_cprodanp, local, trib_icmsaliqsaida, trib_pissaida, trib_pisaliqsaida, " +
                "trib_cofinssaida, trib_cofinsaliqsaida, trib_genero, " +
                "id_categoria, id_unidade, id_fabricante, id_ncm, id_cst, id_cfop, id_empresa) " +
                "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,?,?, ?,?,?,?,?, ?,?,?, ?,?,?,?,?,?,1)");

            while (rs.next()) {
                String idprod = s(rs.getString("idprod"));
                String nome   = s(rs.getString("NOMEPRODUTO"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                String referencia = referenciaDe(rs.getString("CODIGOPRODUTO"));
                String sigla      = AtxXpertUnidadeStep.saneia(rs.getString("UNIDADE"));
                String ncm        = AtxXpertNcmStep.limpar(rs.getString("ncm"));
                String idgrupo    = s(rs.getString("idgrupo"));
                String idmarca    = s(rs.getString("idmarca"));
                String idlocal    = s(rs.getString("idlocal"));

                int csosn  = rs.getInt("CSOSN");
                int tipoTr = rs.getInt("TIPOTRIBUTACAO");
                int origem = rs.getInt("ORIGEMPRODUTO");
                double custo    = clamp(rs.getDouble("CUSTOMEDIO"));
                double estoque  = clamp(rs.getDouble("QTDETOTAL"));
                Timestamp cad   = safeGetTimestamp(rs, "DATACADASTRO");
                double descMax  = clamp(rs.getDouble("DESCONTOMAXIMO"));
                boolean ativo   = rs.getBoolean("ATIVO");
                boolean fracion = rs.getBoolean("FRACIONAVEL");
                boolean balanca = rs.getBoolean("BALANCA");
                String  anp     = s(rs.getString("CODIGOANP"));
                Integer cstPis  = getIntObj(rs, "CST_PIS");
                Integer cstCof  = getIntObj(rs, "CST_COFINS");
                double aliqPc   = clamp(rs.getDouble("PERCSTPISCOFINS"));
                double aliqIcms = clamp(rs.getDouble("ALIQUOTAICMS"));
                String barraCad = s(rs.getString("CODIGOBARRAPRODUTO"));

                // preço: o local do próprio produto; sem preço lá, o maior entre os locais dele
                double[] p = precoPorLocal.get(idprod + "|" + idlocal);
                if (p == null || p[0] <= 0) p = precoMaximo.get(idprod);
                double precoVenda  = p != null ? tresCasas(clamp(p[0])) : 0.0;
                double precoVenda2 = p != null ? tresCasas(clamp(p[1])) : 0.0;
                if (precoVenda <= 0) semPreco++;

                // código de barras: a tabela é a fonte; a coluna do cadastro é reserva
                String barra = mapaBarras.get(idprod);
                if (barra == null || barra.isEmpty()) barra = barraCad;
                barra = barra == null ? "" : barra.trim().replace("-", "");
                if (barra.length() > 15) barra = "";
                if (barra.isEmpty()) semBarras++;

                CstCfop fiscal = resolverCstCfop(csosn, tipoTr, simples);
                Integer idCst  = (simples ? mapaCstB : mapaCstA).get(fiscal.codigo);

                String genero = ncm.length() >= 2 ? ncm.substring(0, 2) : "";

                try {
                    pst.setString(1, fit(idprod, 50));
                    pst.setString(2, fit(barra, 15));
                    pst.setString(3, fit(nome, 250));
                    pst.setString(4, fit(referencia, 50));
                    pst.setString(5, ativo ? "1" : "0");
                    pst.setString(6, String.valueOf(origem));
                    pst.setString(7, balanca ? "S" : "N");
                    pst.setString(8, fracion ? "S" : "N");
                    pst.setDouble(9, custo);
                    pst.setDouble(10, custo);          // custo_medio: a origem só tem CUSTOMEDIO
                    pst.setDouble(11, precoVenda);
                    pst.setDouble(12, precoVenda2);
                    pst.setDouble(13, estoque);
                    pst.setDouble(14, descMax);
                    if (cad != null) pst.setTimestamp(15, cad); else pst.setNull(15, Types.TIMESTAMP);
                    pst.setString(16, fit(anp, 10));
                    pst.setString(17, fit(mapaLocal.getOrDefault(idlocal, ""), 80));
                    pst.setDouble(18, aliqIcms);
                    pst.setString(19, cstPisCofins(cstPis));
                    pst.setDouble(20, aliqPc);
                    pst.setString(21, cstPisCofins(cstCof));
                    pst.setDouble(22, aliqPc);
                    pst.setString(23, fit(genero, 3));
                    setIntOrNull(pst, 24, mapaCat.get(idgrupo));
                    setIntOrNull(pst, 25, mapaUni.get(sigla));
                    setIntOrNull(pst, 26, mapaFab.get(idmarca));
                    setIntOrNull(pst, 27, ncm.length() == 8 ? mapaNcm.get(ncm) : null);
                    setIntOrNull(pst, 28, idCst);
                    pst.setInt(29, fiscal.cfop);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[AtxXpertProdutoStep] ID_PRODUTOS=" + idprod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto ID_PRODUTOS=" + idprod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { /* segue */ } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.PRODUTOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[AtxXpertProdutoStep] regime=" + (simples ? "SIMPLES (tabela B)" : "NORMAL (tabela A)")
            + " inseridos=" + ins + " semPreco=" + semPreco + " semCodigoBarras=" + semBarras);

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** dbo.PRODUTOSCODBAR: ID_PRODUTOS → primeiro código de barras (máx. 1 por produto nesta base). */
    private Map<String, String> carregarBarras(Connection ms) {
        Map<String, String> m = new HashMap<>();
        java.util.Set<String> cols = probeColumns(ms, "dbo.PRODUTOSCODBAR");
        String colCod = pick(cols, "codigobarraproduto", "codigobarra", "codigobarras", "codbarra");
        if (colCod == null) {
            LOG.warning("[AtxXpertProdutoStep] dbo.PRODUTOSCODBAR sem coluna de código reconhecida: " + cols);
            return m;
        }
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT CAST(ID_PRODUTOS AS VARCHAR(30)) idp, "
                + "CAST(" + colCod + " AS VARCHAR(45)) b FROM dbo.PRODUTOSCODBAR "
                + "WHERE " + colCod + " IS NOT NULL");
            while (rs.next()) {
                String b = rs.getString("b");
                if (b == null) continue;
                b = b.trim();
                if (!b.isEmpty()) m.putIfAbsent(s(rs.getString("idp")), b);
            }
        } catch (SQLException e) { LOG.warning("[AtxXpertProdutoStep] carregarBarras: " + e.getMessage()); }
        finally { close(rs); close(st); }
        LOG.info("[AtxXpertProdutoStep] codigos de barras: " + m.size());
        return m;
    }

    /** dbo.PRODUTOSPORLOCALVENDA: "produto|local" → [VALOR1, VALOR2]. */
    private Map<String, double[]> carregarPrecoPorLocal(Connection ms) {
        Map<String, double[]> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(ID_PRODUTOS AS VARCHAR(30)) idp, CAST(ID_LOCALVENDAS AS VARCHAR(30)) idl, "
                + "MAX(VALOR1) v1, MAX(VALOR2) v2 FROM dbo.PRODUTOSPORLOCALVENDA "
                + "GROUP BY ID_PRODUTOS, ID_LOCALVENDAS");
            while (rs.next())
                m.put(s(rs.getString("idp")) + "|" + s(rs.getString("idl")),
                      new double[]{ rs.getDouble("v1"), rs.getDouble("v2") });
        } catch (SQLException e) { LOG.warning("[AtxXpertProdutoStep] carregarPrecoPorLocal: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return m;
    }

    /** dbo.PRODUTOSPORLOCALVENDA: "produto" → maior [VALOR1, VALOR2] entre os locais (reserva). */
    private Map<String, double[]> carregarPrecoMaximo(Connection ms) {
        Map<String, double[]> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(ID_PRODUTOS AS VARCHAR(30)) idp, MAX(VALOR1) v1, MAX(VALOR2) v2 "
                + "FROM dbo.PRODUTOSPORLOCALVENDA GROUP BY ID_PRODUTOS");
            while (rs.next())
                m.put(s(rs.getString("idp")), new double[]{ rs.getDouble("v1"), rs.getDouble("v2") });
        } catch (SQLException e) { LOG.warning("[AtxXpertProdutoStep] carregarPrecoMaximo: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return m;
    }

    /** dbo.LOCALVENDAS: ID_LOCALVENDAS → nome (vai para produto.local). */
    private Map<String, String> carregarLocais(Connection ms) {
        Map<String, String> m = new HashMap<>();
        java.util.Set<String> cols = probeColumns(ms, "dbo.LOCALVENDAS");
        String colNome = pick(cols, "nomelocalvendas", "descricao", "nome");
        if (colNome == null) return m;
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT CAST(ID_LOCALVENDAS AS VARCHAR(30)) idl, "
                + colNome + " AS n FROM dbo.LOCALVENDAS");
            while (rs.next()) m.put(s(rs.getString("idl")), s(rs.getString("n")));
        } catch (SQLException e) { LOG.warning("[AtxXpertProdutoStep] carregarLocais: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return m;
    }

    private static Map<String, Integer> mapa(MigracaoContext ctx, String chave) {
        Map<String, Integer> m = (Map<String, Integer>) ctx.get(chave);
        return m != null ? m : new HashMap<String, Integer>();
    }
    private static Integer getIntObj(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? null : v; } catch (SQLException e) { return null; }
    }
    private static Timestamp safeGetTimestamp(ResultSet rs, String col) {
        try { return rs.getTimestamp(col); } catch (SQLException e) { return null; }
    }
    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback AtxXpertProdutoStep");
    }
}

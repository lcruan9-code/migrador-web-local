package br.com.lcsistemas.syspdv.nortesys.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * NORTESYS (SQL Server {@code dbo.produtos} + {@code dbo.prodlojas}) → {@code lc_sistemas.produto}
 *
 * <p>SCRIPT (blocos ESTOQUE E PREÇOS, CST/CFOP e PRODUTO):
 * <pre>
 *   insert into lc_sistemas.produto(trib_genero, datahora_cadastro, datahora_alteracao,
 *        observacoes, id, nome, descricao, codigo_barras, codigo, referencia, pode_balanca,
 *        trib_cofinssaida, trib_pissaida, id_fabricante, id_categoria, id_subcategoria,
 *        id_unidade, id_ncm, id_cest, preco_custo, preco_venda, estoque, estoque_minimo,
 *        preco_compra, id_fornecedor, id_cst, id_cfop, id_empresa, ativo)
 *   select if(length(codigo_ncm)&gt;=6, substr(codigo_ncm,1,2), ''), now(), now(),
 *        concat("Migração NORTESYS: ", now()), codigo, upper(nome), f_apresentacao,
 *        cbarra, cbarra2, if(cbarra3 = cbarra2 or cbarra3 = cbarra, '', cbarra3), balanca,
 *        cod_cstcofins, cod_cstpis, ... , 1, 1 from nortesys.produtos;
 * </pre>
 *
 * <p><b>Mapeamento dos três códigos de barras (conferir).</b> Contando coluna×valor do INSERT
 * acima, o script grava {@code codigo_barras ← cbarra}, {@code codigo ← cbarra2} e
 * {@code referencia ← cbarra3} (este último zerado quando repete cbarra ou cbarra2), e o
 * {@code id} do produto recebe o {@code produtos.codigo} da origem. É o que está implementado
 * aqui, posição por posição.
 *
 * <p><b>PIS/COFINS.</b> O INSERT leva {@code trib_cofinssaida ← cod_cstcofins} e
 * {@code trib_pissaida ← cod_cstpis}, mas logo em seguida o script faz
 * {@code trib_pissaida = lpad('0')} e {@code trib_cofinssaida = trib_pissaida} — ou seja, o
 * valor final das DUAS colunas é o {@code cod_cstpis} completado à esquerda. Gravamos direto
 * o resultado final; {@code cod_cstcofins} é lido mas descartado pelo próprio script.
 *
 * <p><b>preco_custo = preco_venda − 30%.</b> Vem do script
 * ({@code update produtos set preco_custo = (preco_venda - preco_venda*(30/100))}, com o
 * comentário "DIMINUIR 30% DO VALOR DE VENDA"), aplicado DEPOIS de copiar
 * {@code pco_liq} para preco_custo. É decisão do cliente, não cálculo do worker: o custo real
 * da origem ({@code prodlojas.pco_liq}) é sobrescrito de propósito.
 *
 * <p><b>prodlojas.</b> O script faz {@code update ... inner join prodlojas l on l.codigo =
 * p.codigo} sem agregação — com mais de uma loja por produto o resultado dependeria da ordem
 * de varredura. Aqui: {@code estoque} é a SOMA de {@code est_atual}, {@code estoque_minimo} é o
 * MAIOR {@code est_minim}, e preços/fornecedor vêm da PRIMEIRA linha lida (determinístico e
 * igual ao script quando há uma loja só, que é o caso normal). O total de produtos não muda:
 * o INSERT lê {@code produtos}, não {@code prodlojas}.
 *
 * <p><b>CST/CFOP por REGIME</b> ({@code ctx.getConfig().getRegimeTributario()}). O script só
 * escreveu o ramo SIMPLES ({@code where c.tabela = 'B'}), com a tradução:
 * fora da tabela→'102'; 0,10→'102'; 20→'102'; 40,50,51→'300'; 60→'500'; 90→'900'; senão o
 * próprio valor. {@code id_cfop} = 355 quando o valor de origem é 60 ou 500, senão 289. Para
 * REGIME NORMAL usamos a tabela 'A' com a tradução padrão do worker (fora da tabela→'00',
 * 400→'41', 500→'60', 102→'00'), porque gravar CSOSN em empresa de regime normal é erro
 * fiscal — é a regra da casa para todo sistema cuja origem tem CST.
 */
public class NortesysProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    /**
     * AUTO_INCREMENT alto de propósito: o script grava {@code produto.id = produtos.codigo}
     * (id explícito). Um produto cujo código não seja numérico entra com id automático, e
     * começar o contador acima de qualquer código plausível da origem evita que esse id
     * automático colida com um id explícito de uma linha posterior.
     */
    private static final int AUTO_INCREMENT_INICIAL = 1000000;

    /** SCRIPT: "DIMINUIR 30% DO VALOR DE VENDA" — custo = venda − 30% da venda. */
    private static final double DESCONTO_CUSTO = 0.30;

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer> mapaFabricante   = mapaInt(ctx, "mapaFabricanteNortesys");
        Map<String, Integer> mapaCategoria    = mapaInt(ctx, "mapaCategoriaNortesys");
        Map<String, Integer> mapaSubcategoria = mapaInt(ctx, "mapaSubcategoriaNortesys");
        Map<String, Integer> mapaUnidade      = mapaInt(ctx, "mapaUnidadeNortesys");
        Map<String, Integer> mapaNcm          = mapaInt(ctx, "mapaNcmNortesys");
        Map<String, Integer> mapaCest         = mapaInt(ctx, "mapaCestNortesys");
        Map<String, Integer> mapaFornecedor   = mapaInt(ctx, "mapaFornecedorNortesys");

        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");
        Map<String, Loja> lojas = carregarProdlojas(ms);

        SimpleDateFormat tsFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String agora = tsFmt.format(new java.util.Date());
        String observacoes = "Migracao NORTESYS: " + agora;

        Set<String> cols = probeColumns(ms, "dbo.produtos");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT " + NortesysCol.txt(cols, "p", "codigo", 50)
                + ", "    + NortesysCol.txt(cols, "p", "nome", 250)
                + ", "    + NortesysCol.txt(cols, "p", "f_apresentacao", 250)
                + ", "    + NortesysCol.txt(cols, "p", "cbarra", 50)
                + ", "    + NortesysCol.txt(cols, "p", "cbarra2", 50)
                + ", "    + NortesysCol.txt(cols, "p", "cbarra3", 50)
                + ", "    + NortesysCol.txt(cols, "p", "balanca", 10)
                + ", "    + NortesysCol.txt(cols, "p", "unidade", 30)
                + ", "    + NortesysCol.txt(cols, "p", "codigo_ncm", 30)
                + ", "    + NortesysCol.txt(cols, "p", "cod_cest", 30)
                + ", "    + NortesysCol.txt(cols, "p", "marca", 50)
                + ", "    + NortesysCol.txt(cols, "p", "grupo", 50)
                + ", "    + NortesysCol.txt(cols, "p", "subg", 50)
                + ", "    + NortesysCol.txt(cols, "p", "cod_csttribicms", 20)
                + ", "    + NortesysCol.txt(cols, "p", "cod_cstpis", 20)
                + ", "    + NortesysCol.txt(cols, "p", "cod_cstcofins", 20)
                + " FROM dbo.produtos p");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto("
                + "trib_genero, datahora_cadastro, datahora_alteracao, observacoes, id, nome, "
                + "descricao, codigo_barras, codigo, referencia, pode_balanca, trib_cofinssaida, "
                + "trib_pissaida, id_fabricante, id_categoria, id_subcategoria, id_unidade, "
                + "id_ncm, id_cest, preco_custo, preco_venda, estoque, estoque_minimo, "
                + "preco_compra, id_fornecedor, id_cst, id_cfop, id_empresa, ativo) "
                + "VALUES (?,?,?,?,?,?, ?,?,?,?,?,?, ?,?,?,?,?, ?,?,?,?,?,?, ?,?,?,?, 1, '1')");

            while (rs.next()) {
                String codigo = NortesysCol.chave(rs.getString("codigo"));
                String nome   = NortesysCol.s(rs.getString("nome"));
                String aprese = NortesysCol.s(rs.getString("f_apresentacao"));
                String cbarra  = NortesysCol.s(rs.getString("cbarra"));
                String cbarra2 = NortesysCol.s(rs.getString("cbarra2"));
                String cbarra3 = NortesysCol.s(rs.getString("cbarra3"));
                String balanca = NortesysCol.s(rs.getString("balanca"));
                String unidade = NortesysCol.s(rs.getString("unidade")).toUpperCase();
                String ncm     = NortesysNcmStep.norm(rs.getString("codigo_ncm"));
                String cest    = NortesysCestStep.norm(rs.getString("cod_cest"));
                String marca   = NortesysCol.chave(rs.getString("marca"));
                String grupo   = NortesysCol.chave(rs.getString("grupo"));
                String subg    = NortesysCol.chave(rs.getString("subg"));
                String cstIcms = NortesysCol.s(rs.getString("cod_csttribicms"));
                String cstPis  = NortesysCol.s(rs.getString("cod_cstpis"));

                // SCRIPT: if(length(codigo_ncm) >= 6, substr(codigo_ncm,1,2), '')
                String genero = ncm.length() >= 6 ? ncm.substring(0, 2) : "";

                // SCRIPT: referencia = if(cbarra3 = cbarra2 or cbarra3 = cbarra, '', cbarra3)
                String referencia = (cbarra3.equals(cbarra2) || cbarra3.equals(cbarra)) ? "" : cbarra3;

                // SCRIPT: trib_pissaida com '0' à esquerda quando tem 1 dígito;
                //         trib_cofinssaida = trib_pissaida (UPDATE seguinte).
                String pis = NortesysCol.pad2(cstPis);

                Loja loja = lojas.get(codigo);
                double precoCompra = loja != null ? loja.precoCompra : 0.0;
                double precoVenda  = loja != null ? loja.precoVenda  : 0.0;
                double estoque     = loja != null ? loja.estoque     : 0.0;
                double estoqueMin  = loja != null ? loja.estoqueMin  : 0.0;
                // SCRIPT (decisão do cliente): custo = venda − 30% da venda. Sobrescreve o
                // pco_liq que o próprio script tinha copiado antes.
                double precoCusto  = NortesysCol.clamp(precoVenda - precoVenda * DESCONTO_CUSTO);

                Integer idFabricante   = mapaFabricante.get(marca);
                Integer idCategoria    = mapaCategoria.get(grupo);
                Integer idSubcategoria = mapaSubcategoria.get(subg);
                Integer idUnidade      = unidade.isEmpty() ? null : mapaUnidade.get(unidade);
                Integer idNcm          = ncm.isEmpty() ? null : mapaNcm.get(ncm);
                Integer idCest         = cest.isEmpty() ? null : mapaCest.get(cest);
                Integer idFornecedor   = (loja != null && !loja.fornecedor.isEmpty())
                                         ? mapaFornecedor.get(loja.fornecedor) : null;

                int[] cstCfop = simples ? resolverSimples(cstIcms, mapaCst)
                                        : resolverNormal(cstIcms, mapaCst);

                // SCRIPT: produto.id = produtos.codigo (id explícito). Código não numérico
                // (ou zero) entra com id automático — ver AUTO_INCREMENT_INICIAL.
                Integer idProduto = codigo.isEmpty() ? null : toIntOrNull(codigo);
                if (idProduto != null && idProduto.intValue() <= 0) idProduto = null;

                try {
                    pst.setString(1,  fit(genero, 3));
                    pst.setString(2,  agora);
                    pst.setString(3,  agora);
                    pst.setString(4,  observacoes);
                    setIntOrNull(pst, 5, idProduto);
                    pst.setString(6,  fit(nome.toUpperCase(), 250));
                    pst.setString(7,  fit(aprese, 250));
                    pst.setString(8,  fit(cbarra, 15));
                    pst.setString(9,  fit(cbarra2, 50));
                    pst.setString(10, fit(referencia, 50));
                    pst.setString(11, balanca(balanca));
                    pst.setString(12, fit(pis, 2));          // trib_cofinssaida = trib_pissaida
                    pst.setString(13, fit(pis, 2));          // trib_pissaida
                    setIntOrNull(pst, 14, idFabricante);
                    setIntOrNull(pst, 15, idCategoria);
                    setIntOrNull(pst, 16, idSubcategoria);
                    setIntOrNull(pst, 17, idUnidade);
                    setIntOrNull(pst, 18, idNcm);
                    setIntOrNull(pst, 19, idCest);
                    pst.setDouble(20, precoCusto);
                    pst.setDouble(21, NortesysCol.clamp(precoVenda));
                    pst.setDouble(22, NortesysCol.clamp(estoque));
                    pst.setDouble(23, NortesysCol.clamp(estoqueMin));
                    pst.setDouble(24, NortesysCol.clamp(precoCompra));
                    setIntOrNull(pst, 25, idFornecedor);
                    setIntOrNull(pst, 26, cstCfop[0] > 0 ? Integer.valueOf(cstCfop[0]) : null);
                    pst.setInt(27, cstCfop[1]);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NortesysProdutoStep] produto codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codigo=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.produtos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    // ── prodlojas (preços / estoque / fornecedor) ────────────────────────────

    /** Linha agregada de {@code prodlojas} por código de produto. */
    private static final class Loja {
        double precoCompra, precoVenda, estoque, estoqueMin;
        String fornecedor = "";
        boolean precosDefinidos;
    }

    /**
     * {@code produtos.codigo → Loja}. estoque SOMADO, estoque mínimo MAIOR, preços/fornecedor
     * da primeira linha (ver javadoc da classe).
     */
    private Map<String, Loja> carregarProdlojas(Connection ms) {
        Map<String, Loja> mapa = new HashMap<>();
        Set<String> cols = probeColumns(ms, "dbo.prodlojas");
        Statement st = null; ResultSet rs = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT " + NortesysCol.txt(cols, "l", "codigo", 50)
                + ", "    + NortesysCol.txt(cols, "l", "pco_compra", 40)
                + ", "    + NortesysCol.txt(cols, "l", "pco_liq", 40)
                + ", "    + NortesysCol.txt(cols, "l", "pco_remar", 40)
                + ", "    + NortesysCol.txt(cols, "l", "est_atual", 40)
                + ", "    + NortesysCol.txt(cols, "l", "est_minim", 40)
                + ", "    + NortesysCol.txt(cols, "l", "fornecedor", 50)
                + " FROM dbo.prodlojas l");
            while (rs.next()) {
                String codigo = NortesysCol.chave(rs.getString("codigo"));
                if (codigo.isEmpty()) continue;
                Loja l = mapa.get(codigo);
                if (l == null) { l = new Loja(); mapa.put(codigo, l); }

                l.estoque    += numBR(rs, "est_atual");
                double min    = numBR(rs, "est_minim");
                if (min > l.estoqueMin) l.estoqueMin = min;

                if (!l.precosDefinidos) {
                    l.precosDefinidos = true;
                    l.precoCompra = numBR(rs, "pco_compra");
                    // SCRIPT: preco_venda = pco_remar ("VERIFICAR NO SELECT QUAL TEM O PREÇO
                    // DE VENDA CORRETO" — o script escolheu pco_remar, não pco_venda).
                    l.precoVenda  = numBR(rs, "pco_remar");
                    l.fornecedor  = NortesysCol.chave(rs.getString("fornecedor"));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[NortesysProdutoStep] dbo.prodlojas: " + e.getMessage());
        } finally { close(rs); close(st); }
        LOG.info("[NortesysProdutoStep] prodlojas: " + mapa.size() + " codigo(s)");
        return mapa;
    }

    // ── CST / CFOP ───────────────────────────────────────────────────────────

    /** codigotributario → id, da tabela pedida ('A' = CST normal, 'B' = CSOSN simples). */
    private Map<String, Integer> carregarCst(Connection my, String tabela) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst");
            while (rs.next()) {
                String cod = rs.getString(2);
                String tab = rs.getString(3);
                if (cod == null || !tabela.equals(tab)) continue;
                mapa.put(cod.trim(), rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo lc_sistemas.cst: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        LOG.info("[NortesysProdutoStep] CST tabela '" + tabela + "': " + mapa.size() + " codigo(s)");
        return mapa;
    }

    /** SIMPLES (tabela 'B') — tradução literal do SCRIPT NORTESYS. Retorna {idCst(ou -1), idCfop}. */
    static int[] resolverSimples(String raw, Map<String, Integer> mapaCstB) {
        String v = normalizarNum(raw);
        String alvo;
        if (!mapaCstB.containsKey(v))                 alvo = "102";
        else if (eq(v, 0) || eq(v, 10))               alvo = "102";
        else if (eq(v, 20))                           alvo = "102";
        else if (eq(v, 40) || eq(v, 50) || eq(v, 51)) alvo = "300";
        else if (eq(v, 60))                           alvo = "500";
        else if (eq(v, 90))                           alvo = "900";
        else                                          alvo = v;
        Integer id = mapaCstB.get(alvo);
        int cfop = (eq(v, 60) || eq(v, 500)) ? 355 : 289;   // SCRIPT: CASE cod_csttribicms
        return new int[]{ id != null ? id.intValue() : -1, cfop };
    }

    /** NORMAL (tabela 'A') — regra padrão do worker; o script só cobriu o SIMPLES. */
    static int[] resolverNormal(String raw, Map<String, Integer> mapaCstA) {
        String v = normalizarNum(raw);
        String alvo;
        if (!mapaCstA.containsKey(v)) alvo = "00";
        else if (eq(v, 400))          alvo = "41";
        else if (eq(v, 500))          alvo = "60";
        else if (eq(v, 102))          alvo = "00";
        else                          alvo = v;
        Integer id = mapaCstA.get(alvo);
        int cfop = (eq(v, 60) || eq(v, 500)) ? 355 : 289;
        return new int[]{ id != null ? id.intValue() : -1, cfop };
    }

    /** Remove parte decimal e não-dígitos ('0.000' → '0'); '0' vira '00' (código da tabela). */
    private static String normalizarNum(String raw) {
        if (raw == null) return "";
        String v = raw.trim();
        if (v.isEmpty()) return "";
        int ponto = v.indexOf('.');
        if (ponto >= 0) v = v.substring(0, ponto);
        v = v.replaceAll("[^0-9]", "");
        return "0".equals(v) ? "00" : v;
    }

    private static boolean eq(String v, int n) {
        if (v == null || v.isEmpty()) return false;
        try { return Integer.parseInt(v) == n; } catch (NumberFormatException e) { return false; }
    }

    // ── Utilitários ──────────────────────────────────────────────────────────

    /**
     * {@code pode_balanca} do LC é 'S'/'N'. A origem grava a flag em {@code produtos.balanca}
     * com formato desconhecido entre versões (S/N, 1/0, T/F); normalizamos em vez de copiar
     * cru — gravar '1' nessa coluna faria o PDV tratar o produto como não-pesável.
     */
    private static String balanca(String v) {
        String t = NortesysCol.s(v).toUpperCase();
        if (t.isEmpty()) return "N";
        char c = t.charAt(0);
        return (c == 'S' || c == '1' || c == 'T' || c == 'Y') ? "S" : "N";
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaInt(MigracaoContext ctx, String chave) {
        Map<String, Integer> m = (Map<String, Integer>) ctx.get(chave);
        return m != null ? m : new HashMap<String, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v.intValue()); else pst.setNull(idx, Types.INTEGER);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback NortesysProdutoStep");
    }
}

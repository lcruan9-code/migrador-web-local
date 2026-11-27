package br.com.lcsistemas.syspdv.acmil.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * ACMIL (Firebird TB_PRODUTO) → lc_sistemas.produto — step central.
 *
 * <p>ORIGEM: {@code TB_PRODUTO(COD, PRODUTO, DESCRICAORESUMIDA, PRECO, CODUNID, CODSUB, NBM,
 * CEST, QTESTOQUE, CUSTOMEDIO, ULTIMOCUSTO, CUSTOFOR, CODFAB, CODORIGEM, EXCLUIDO)}. Filtro
 * {@code COALESCE(EXCLUIDO,'') <> '*'}.
 * <ul>
 *   <li>NBM char(12) = NCM com pontos → só dígitos; 8 díg. → resolve id_ncm, senão sem NCM.</li>
 *   <li>CEST varchar(7) = CEST direto → só dígitos; 7 díg. → resolve id_cest, senão sem CEST.</li>
 *   <li>QTESTOQUE numeric = estoque real (pode ser NEGATIVO — migra o valor real).</li>
 *   <li>Custos: preco_custo←ULTIMOCUSTO, custo_medio←CUSTOMEDIO, preco_compra←CUSTOFOR.</li>
 *   <li>origem_produto←CODORIGEM (char 0..8).</li>
 *   <li>EAN via TB_PRODUTOEAN (CODPROD→CODEAN bigint, ignora junk &lt; 8 díg.).</li>
 *   <li>Fornecedor via TB_PRODUTO_FORNECEDOR (CODPROD→CODFOR, 1 principal).</li>
 *   <li><b>Balança: só PESOVARIAVEL_SIAC = 'S'</b> — a flag "PESO VARIÁVEL" da tela do ACMIL.
 *       Nem PLU, nem unidade em quilograma marcam (ver {@link #ehBalanca}).</li>
 * </ul>
 * FKs (categoria/unidade/fabricante/ncm/cest/fornecedor) via mapas dos steps anteriores.
 *
 * <p>DESTINO: colunas conferidas em banco_novo.sql — {@code produto(codigo, codigo_barras,
 * nome, descricao, ativo, origem_produto, pode_balanca, pode_fracionado, preco_custo,
 * custo_medio, preco_compra, preco_venda, estoque, id_categoria, id_subcategoria, id_ncm,
 * id_cest, id_unidade, id_fabricante, id_fornecedor, id_empresa)}. {@code codigo} recebe
 * {@code CODPLU} quando &gt; 0, senão o {@code COD} interno. {@code id_categoria} vem do grupo
 * pai do subgrupo (mapaSubToCatAcmil) e {@code id_subcategoria} do próprio subgrupo
 * (mapaSubcatAcmil), ambos resolvidos por {@code TB_PRODUTO.CODSUB}. Tributação (id_cst/id_cfop) fica a cargo do
 * GrupoTributacaoStep/AjusteGeralStep (regime do portal) — o produto NÃO grava CST.
 */
public class AcmilProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer> mapaSubToCat = mapaStr(ctx, "mapaSubToCatAcmil"); // CODSUB → categoria.id (grupo pai)
        Map<String, Integer> mapaSubcat   = mapaStr(ctx, "mapaSubcatAcmil");   // CODSUB → subcategoria.id
        Map<String, Integer> mapaUni  = mapaStr(ctx, "mapaUnidadeAcmil");
        Map<String, Integer> mapaFab  = mapaStr(ctx, "mapaFabricanteAcmil");
        Map<String, Integer> mapaNcm  = mapaStr(ctx, "mapaNcmAcmil");
        Map<String, Integer> mapaCest = mapaStr(ctx, "mapaCestAcmil");
        Map<Integer, Integer> mapaForn = mapaInt(ctx, "mapaFornecedorAcmil");

        Map<Integer, String>  ean       = carregarEan(fb);
        Map<Integer, Integer> prodForn  = carregarProdFornecedor(fb);

        int ins = 0, err = 0, balancas = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            // Texto castado p/ OCTETS (ver StepBase.octets): nome/descrição de produtos legados
            // do ACMIL têm bytes fora do WIN-1252 → transliteração no fetch estourava (ISC 335544565).
            rs = st.executeQuery(
                "SELECT COD, CODPLU, PRECO, CODUNID, CODSUB, QTESTOQUE, CUSTOMEDIO, ULTIMOCUSTO, " +
                "CUSTOFOR, CODFAB, " +
                "CAST(PRODUTO AS VARCHAR(120) CHARACTER SET OCTETS) AS PRODUTO, " +
                "CAST(DESCRICAORESUMIDA AS VARCHAR(120) CHARACTER SET OCTETS) AS DESCRICAORESUMIDA, " +
                "CAST(NBM AS VARCHAR(20) CHARACTER SET OCTETS) AS NBM, " +
                "CAST(CEST AS VARCHAR(20) CHARACTER SET OCTETS) AS CEST, " +
                "CAST(CODORIGEM AS VARCHAR(10) CHARACTER SET OCTETS) AS CODORIGEM, " +
                "CAST(PESOVARIAVEL_SIAC AS VARCHAR(4) CHARACTER SET OCTETS) AS PESOVARIAVEL_SIAC " +
                "FROM TB_PRODUTO WHERE COALESCE(EXCLUIDO,'') <> '*'");
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, codigo_barras, nome, descricao, ativo, origem_produto, pode_balanca, pode_fracionado, " +
                "preco_custo, custo_medio, preco_compra, preco_venda, estoque, " +
                "id_categoria, id_subcategoria, id_ncm, id_cest, id_unidade, id_fabricante, id_fornecedor, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                int cod = rs.getInt("COD"); // código interno: chave de lookup de EAN/fornecedor (NÃO muda)
                String nome = octets(rs, "PRODUTO");
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                // codigo gravado no destino = CODPLU quando existir (>0), senão o COD interno.
                // O PLU é o número que o operador digita na balança, e é por isso que ele tem
                // que chegar ao LC no campo "codigo" — sem zeros à esquerda, que é como a
                // balança espera. O CODPLU da origem é inteiro, então o valor já sai limpo.
                Integer pluObj = getIntObj(rs, "CODPLU");
                int plu = pluObj == null ? 0 : pluObj.intValue();
                String codigo = (plu > 0) ? String.valueOf(plu) : String.valueOf(cod);

                String descricao = octets(rs, "DESCRICAORESUMIDA");
                double precoVenda = clamp(rs.getDouble("PRECO"));
                double custoMedio = clamp(rs.getDouble("CUSTOMEDIO"));
                double ultimoCusto = clamp(rs.getDouble("ULTIMOCUSTO"));
                double custoForn = clamp(rs.getDouble("CUSTOFOR"));
                double estoque = clampEstoque(rs.getDouble("QTESTOQUE")); // pode ser negativo
                String origem = fit(octets(rs, "CODORIGEM"), 1);

                Integer codUnid = getIntObj(rs, "CODUNID");
                Integer codSub  = getIntObj(rs, "CODSUB");
                Integer codFab  = getIntObj(rs, "CODFAB");

                String ncm = AcmilNcmStep.limpar(octets(rs, "NBM"));
                String cest = octets(rs, "CEST").replaceAll("[^0-9]", "");

                String barras = ean.get(cod);
                if (barras == null || barras.length() > 15) barras = "";

                // Produto de balança: quem vai pesado no PDV entra no LC já marcado como
                // pesável e fracionado. Quem decide é UM campo só, o PESOVARIAVEL_SIAC —
                // a flag "PESO VARIÁVEL" que o operador marca na tela do ACMIL.
                boolean balanca = ehBalanca(octets(rs, "PESOVARIAVEL_SIAC"));
                if (balanca) balancas++;
                // Fracionado: quem é pesado sempre; os demais, quando o saldo tem casa decimal.
                boolean fracionado = balanca || Math.abs(estoque - Math.rint(estoque)) > 1e-9;

                // No produto de balança o código interno não serve de código de barras: ele é
                // remontado a cada pesagem com o peso no meio, e o que está no cadastro é a
                // versão zerada. É o "vem com vários 000000 na frente" que o cliente apontou.
                if (balanca && ehEanDeBalanca(barras, cod)) barras = "";

                Integer idCat    = codSub != null ? mapaSubToCat.get(String.valueOf(codSub)) : null;
                Integer idSubcat = codSub != null ? mapaSubcat.get(String.valueOf(codSub))   : null;
                Integer idUni  = codUnid != null ? mapaUni.get(String.valueOf(codUnid)) : null;
                Integer idFab  = codFab  != null ? mapaFab.get(String.valueOf(codFab)) : null;
                Integer idNcm  = ncm.length() == 8 ? mapaNcm.get(ncm) : null;
                Integer idCest = cest.length() == 7 ? mapaCest.get(cest) : null;
                Integer codForn = prodForn.get(cod);
                Integer idForn  = codForn != null ? mapaForn.get(codForn) : null;

                try {
                    pst.setString(1, fit(codigo, 50));                // codigo (CODPLU se houver, senão COD)
                    pst.setString(2, fit(barras, 15));                // codigo_barras
                    pst.setString(3, fit(nome, 250));                 // nome
                    pst.setString(4, fit(descricao, 250));            // descricao
                    pst.setInt(5, 1);                                 // ativo (filtro já removeu excluídos)
                    pst.setString(6, origem);                         // origem_produto
                    pst.setString(7, balanca ? "S" : "N");            // pode_balanca
                    pst.setString(8, fracionado ? "S" : "N");         // pode_fracionado
                    pst.setDouble(9, ultimoCusto);                    // preco_custo
                    pst.setDouble(10, custoMedio);                    // custo_medio
                    pst.setDouble(11, custoForn);                     // preco_compra
                    pst.setDouble(12, precoVenda);                    // preco_venda
                    pst.setDouble(13, estoque);                       // estoque
                    setIntOrNull(pst, 14, idCat);      // id_categoria
                    setIntOrNull(pst, 15, idSubcat);   // id_subcategoria
                    setIntOrNull(pst, 16, idNcm);      // id_ncm
                    setIntOrNull(pst, 17, idCest);     // id_cest
                    setIntOrNull(pst, 18, idUni);      // id_unidade
                    setIntOrNull(pst, 19, idFab);      // id_fabricante
                    setIntOrNull(pst, 20, idForn);     // id_fornecedor
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[AcmilProdutoStep] COD=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto COD=" + cod + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TB_PRODUTO: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[AcmilProdutoStep] " + balancas + " de " + ins + " produto(s) marcados como"
            + " balanca (PESOVARIAVEL_SIAC = 'S').");
        if (ins > 0 && balancas == 0) {
            // Nao e' erro: e' a base nao usar a flag. Mas o operador precisa descobrir aqui, e
            // nao no PDV do cliente. No BKPACMIL medido em 05/10/2026 a coluna veio 'N' nos
            // 1.440 produtos, e e' por isso que este aviso existe.
            LOG.warning("[AcmilProdutoStep] ATENCAO: nenhum produto de balanca. No ACMIL quem"
                + " marca e' a flag PESO VARIAVEL (TB_PRODUTO.PESOVARIAVEL_SIAC), e nesta base"
                + " ela esta' 'N'/vazia em todos os " + ins + " produtos. Se a loja pesa"
                + " mercadoria, o cadastro da origem e' que nao foi marcado — confira na tela"
                + " do ACMIL antes de entregar.");
            guardarAmostraErro(ctx, "nenhum produto com pode_balanca: PESOVARIAVEL_SIAC nao esta'"
                + " marcada em nenhum dos " + ins + " produtos da origem");
        }
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /**
     * TB_PRODUTOEAN: {@code CODPROD → primeiro EAN de verdade} (&gt;= 8 dígitos).
     *
     * <p>O ACMIL gera um código interno ({@code prefixo + 0 + código + zeros}) para todo produto
     * que não tem EAN de fábrica — no banco do cliente são 1.054 dos 1.404. Ele é mantido aqui:
     * a loja imprime etiqueta com esse número. Quem o descarta é o produto de balança, no
     * laço principal, porque lá o número muda a cada pesagem.
     */
    private Map<Integer, String> carregarEan(Connection fb) {
        Map<Integer, String> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODPROD, CODEAN FROM TB_PRODUTOEAN WHERE CODEAN IS NOT NULL");
            while (rs.next()) {
                int codProd = rs.getInt("CODPROD");
                long ean = rs.getLong("CODEAN");
                if (rs.wasNull() || ean <= 0) continue;
                String s = String.valueOf(ean);
                if (s.length() < 8) continue;        // ignora junk (ex.: "2")
                m.putIfAbsent(codProd, s);
            }
        } catch (SQLException e) { LOG.warning("[AcmilProdutoStep] carregarEan: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return m;
    }

    /**
     * EAN interno de balança: {@code prefixo + 0 + código interno (4) + peso (6) + dígito}.
     *
     * <p>É o número que a balança monta na etiqueta: o peso só entra na hora da venda, então no
     * cadastro ele aparece zerado. No banco do cliente aparecem os dois prefixos de uso interno
     * — {@code 1012280000005} e {@code 2012280000005} para o produto 1228 —, e é esse "cheio de
     * zeros no meio" que o cliente apontou como código poluído.
     *
     * <p>A conferência é feita <b>contra o próprio código do produto</b>, não por "começa com 1
     * ou 2": EAN de verdade também pode começar assim, e descartá-lo perderia um código bom.
     */
    static boolean ehEanDeBalanca(String ean, int cod) {
        if (ean == null || ean.length() != 13 || cod <= 0 || cod > 9999) return false;
        char prefixo = ean.charAt(0);
        if (prefixo != '1' && prefixo != '2') return false;        // faixas de uso interno
        if (ean.charAt(1) != '0') return false;
        return ean.substring(2, 6).equals(String.format("%04d", Integer.valueOf(cod)));
    }

    /**
     * Produto de balança no ACMIL: {@code TB_PRODUTO.PESOVARIAVEL_SIAC = 'S'}, e só isso.
     *
     * <p>É a flag <b>"PESO VARIÁVEL"</b> da tela do ACMIL — o campo que o operador marca para
     * dizer que a mercadoria é pesada. <b>Nenhum outro sinal marca balança</b>, e isso é
     * deliberado: até 27/11/2026 o step também marcava quem tivesse {@code CODPLU > 0} ou
     * unidade em quilograma, o que no BKPACMIL de 1.440 produtos levava 124 itens a
     * {@code pode_balanca}/{@code pode_fracionado} sem que o cadastro do cliente pedisse isso.
     * Vender por quilo não quer dizer ir à balança (arroz de 5 kg é embalado), e o PLU é só o
     * número que o operador digita. Quem define é a flag, por decisão do operador em
     * 27/11/2026.
     *
     * <p>Atenção ao efeito colateral: um produto que não é de balança <b>mantém</b> o código
     * interno como código de barras (ver {@link #ehEanDeBalanca}), porque é a etiqueta que a
     * loja imprime.
     *
     * <p>No BKPACMIL medido em 05/10/2026 a coluna veio {@code 'N'} nos 1.440 produtos — numa
     * base assim ninguém sai de balança, e o step avisa no log em vez de inventar o critério.
     */
    static boolean ehBalanca(String pesoVariavelSiac) {
        return pesoVariavelSiac != null && "S".equalsIgnoreCase(pesoVariavelSiac.trim());
    }

    /** TB_PRODUTO_FORNECEDOR: CODPROD → primeiro CODFOR (fornecedor principal). */
    private Map<Integer, Integer> carregarProdFornecedor(Connection fb) {
        Map<Integer, Integer> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODPROD, CODFOR FROM TB_PRODUTO_FORNECEDOR WHERE CODFOR IS NOT NULL");
            while (rs.next()) {
                int codProd = rs.getInt("CODPROD");
                int codFor = rs.getInt("CODFOR");
                if (rs.wasNull() || codFor <= 0) continue;
                m.putIfAbsent(codProd, codFor);
            }
        } catch (SQLException e) { LOG.warning("[AcmilProdutoStep] carregarProdFornecedor: " + e.getMessage()); }
        finally { close(rs); close(st); }
        return m;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaStr(MigracaoContext ctx, String chave) {
        Map<String, Integer> m = (Map<String, Integer>) ctx.get(chave);
        return m != null ? m : new HashMap<>();
    }
    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> mapaInt(MigracaoContext ctx, String chave) {
        Map<Integer, Integer> m = (Map<Integer, Integer>) ctx.get(chave);
        return m != null ? m : new HashMap<>();
    }
    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }
    private static Integer getIntObj(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? null : v; } catch (SQLException e) { return null; }
    }
    /** Guarda NaN/Inf e limites da coluna double(12,4); zera negativo (custo/preço não-negativo). */
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v < 0 ? 0 : v;
    }
    /** Estoque: preserva sinal (pode ser negativo — regra do mapeamento); só guarda NaN/Inf/limites. */
    private static double clampEstoque(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999) return 99999999.9999;
        if (v < -99999999.9999) return -99999999.9999;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback AcmilProdutoStep");
    }
}

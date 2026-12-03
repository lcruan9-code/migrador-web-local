package br.com.lcsistemas.syspdv.ecffs.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * ECF FS (MySQL {@code produto}) → {@code lc_sistemas.produto}
 *
 * <p>É o único step de cadastro do sistema: o ECF FS é frente de caixa, não retaguarda —
 * não tem cliente, fornecedor, estoque nem financeiro (varredura das 640 colunas das 37
 * tabelas em 03/12/2026).
 *
 * <p><b>O que a origem chama de uma coisa e é outra</b> (tudo medido na base do cliente em
 * 03/12/2026, 26.805 produtos fora a sentinela):
 * <ul>
 *   <li><b>{@code codigo_balanca} não é PLU de balança.</b> É cópia do
 *       {@code codigo_interno}: 18.068 iguais, 8.737 em zero e <b>0 diferentes</b>. A loja é
 *       boutique infantil e não pesa mercadoria, então {@code pode_balanca} vai {@code 'N'}
 *       em todos. Marcar pelo "&gt; 0" poria 18.068 produtos como pesáveis no PDV.</li>
 *   <li><b>{@code gtin} quase nunca é GTIN.</b> 26.464 são um EAN-13 gerado pelo próprio ECF
 *       ({@code 1000000} + {@code codigo_interno} + DV) e só <b>226</b> têm EAN-13 de outro
 *       prefixo. Migra assim mesmo: é o número que está na etiqueta da loja, e é por ele que
 *       o caixa acha o produto. Os 115 restantes têm 4/5/7 caracteres e são <i>cópia literal
 *       do {@code codigo_interno}</i> — esses vão com código de barras vazio, porque o
 *       {@code codigo} já os carrega.</li>
 *   <li><b>{@code codigo_fabricante} não é código de fabricante.</b> É cópia do
 *       {@code codigo_interno} em 19.953 linhas; nas outras 6.852 é referência de fábrica de
 *       verdade, e só essas viram {@code referencia}.</li>
 * </ul>
 *
 * <p><b>Tributação pelo REGIME do portal</b> (CONTRATO §5), nunca por heurística. A origem
 * traz CSOSN em {@code situacao_tributaria_icms} porque a loja é SIMPLES; quem decide é
 * {@code tipo_tributacao}, que não depende de regime e bate 1:1 com o CSOSN e com o CFOP da
 * origem (26.617 NORMAL/102/5102 · 185 ST/500/5405 · 3 NORMAL/102/5101). Ver
 * {@link #resolverCstCfop}.
 */
@SuppressWarnings("unchecked")
public class EcfFsProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    static final int CFOP_VENDA = 289;
    static final int CFOP_ST    = 355;

    /** Categoria fixa do LC: a origem não tem grupo de produto (tabela {@code grupo} vazia). */
    private static final int ID_CATEGORIA_PADRAO = 1;

    /** Resultado de {@link #resolverCstCfop}: o código do CST/CSOSN e o CFOP que o acompanha. */
    static final class CstCfop {
        final String codigo; final int cfop;
        CstCfop(String codigo, int cfop) { this.codigo = codigo; this.cfop = cfop; }
    }

    /**
     * {@code tipo_tributacao} da origem + regime do portal → código de CST/CSOSN e CFOP.
     *
     * <p>Pura de propósito: é a regra fiscal do sistema e tem teste próprio.
     *
     * @param tipoTributacao {@code NORMAL}, {@code ST} ou {@code ISENCAO} (origem)
     * @param simples        true quando o portal mandou {@code SIMPLES}
     */
    static CstCfop resolverCstCfop(String tipoTributacao, boolean simples) {
        String t = tipoTributacao == null ? "" : tipoTributacao.trim().toUpperCase();
        if ("ST".equals(t))      return new CstCfop(simples ? "500" : "60", CFOP_ST);
        if ("ISENCAO".equals(t)) return new CstCfop(simples ? "400" : "40", CFOP_VENDA);
        return new CstCfop(simples ? "102" : "00", CFOP_VENDA);
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer> mapaNcm  = ctx.getMapaNcm();
        Map<String, Integer> mapaCest = ctx.getMapaCest();
        Map<String, Integer> mapaUnid = ctx.getMapaUnidade();
        Map<String, Integer> mapaFab  = (Map<String, Integer>) ctx.get("mapaFabricanteEcfFs");
        Map<String, Integer> mapaCstA = (Map<String, Integer>) ctx.get("mapaCstA");
        Map<String, Integer> mapaCstB = (Map<String, Integer>) ctx.get("mapaCstB");

        if (mapaNcm  == null) mapaNcm  = new HashMap<>();
        if (mapaCest == null) mapaCest = new HashMap<>();
        if (mapaUnid == null) mapaUnid = new HashMap<>();
        if (mapaFab  == null) mapaFab  = new HashMap<>();
        if (mapaCstA == null) mapaCstA = new HashMap<>();
        if (mapaCstB == null) mapaCstB = new HashMap<>();
        Map<String, Integer> mapaCst = simples ? mapaCstB : mapaCstA;

        int ins = 0, err = 0, semCst = 0, comReferencia = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            // Sem qualificar a tabela: o schema da origem é "ecf-local" (com hífen) e vem do
            // database default da conexão — qualificar daria erro de sintaxe no MySQL.
            // id > 0 derruba a sentinela -999999 ("RECEBIMENTO PEDIDO"), que não é produto.
            rs = st.executeQuery(
                "SELECT codigo_interno, gtin, descricao, descricao_pdv, codigo_fabricante, " +
                "nome_fabricante, unidade, ncm, cest, situacao_tributaria_icms, tipo_tributacao, " +
                "aliquota_icms, cst_pis, aliquota_pis, cst_cofins, aliquota_cofins, " +
                "origem_tributaria, preco_custo, preco_venda, preco_promocional, STATUS " +
                "FROM produto WHERE id > 0");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, codigo_barras, nome, descricao, referencia, ativo, origem_produto, " +
                "pode_balanca, pode_fracionado, preco_custo, custo_medio, preco_venda, " +
                "preco_promocao, estoque, id_categoria, id_unidade, id_fabricante, id_ncm, " +
                "id_cest, id_cst, id_cfop, trib_icmsaliqsaida, trib_pissaida, trib_pisaliqsaida, " +
                "trib_cofinssaida, trib_cofinsaliqsaida, trib_genero, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,0,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String codigo = s(rs.getString("codigo_interno"));
                String nome   = s(rs.getString("descricao"));
                if (nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                String descricao = s(rs.getString("descricao_pdv"));
                String gtin      = s(rs.getString("gtin"));
                // Só o EAN-13 vira código de barras. Os curtos são cópia do código interno
                // (ver javadoc) e entram vazios para não duplicar a busca do PDV.
                String codigoBarras = gtin.length() == 13 ? gtin : "";

                String codFab = s(rs.getString("codigo_fabricante"));
                // Referência só quando é referência: na maioria o campo repete o código.
                String referencia = codFab.equals(codigo) ? "" : codFab;
                if (!referencia.isEmpty()) comReferencia++;

                String unidade = s(rs.getString("unidade")).toUpperCase();
                String fabric  = s(rs.getString("nome_fabricante")).toUpperCase();
                String ncm     = EcfFsNcmStep.limpar(rs.getString("ncm"));
                String cest    = EcfFsNcmStep.limpar(rs.getString("cest"));
                String genero  = ncm.length() >= 2 ? ncm.substring(0, 2) : "";

                CstCfop cc = resolverCstCfop(rs.getString("tipo_tributacao"), simples);
                Integer idCst = mapaCst.get(cc.codigo);
                if (idCst == null) semCst++;

                double aliqIcms   = clamp(numBR(rs.getString("aliquota_icms")));
                double aliqPis    = clamp(rs.getDouble("aliquota_pis"));
                double aliqCofins = clamp(rs.getDouble("aliquota_cofins"));
                String cstPis     = sufixoTributo(rs.getString("cst_pis"));
                String cstCofins  = sufixoTributo(rs.getString("cst_cofins"));

                String origemTrib = s(rs.getString("origem_tributaria"));
                double precoCusto = clamp(rs.getDouble("preco_custo"));
                double precoVenda = clamp(rs.getDouble("preco_venda"));
                double precoPromo = clamp(rs.getDouble("preco_promocional"));
                boolean ativo = !"INATIVO".equalsIgnoreCase(s(rs.getString("STATUS")));

                Integer idUnid = EcfFsUnidadeStep.ehSigla(unidade) ? mapaUnid.get(unidade) : null;
                Integer idFab  = fabric.isEmpty() ? null : mapaFab.get(fit(fabric, 150));
                Integer idNcm  = ncm.length()  == 8 ? mapaNcm.get(ncm)   : null;
                Integer idCest = cest.length() == 7 ? mapaCest.get(cest) : null;

                try {
                    pst.setString(1, fit(codigo, 50));
                    pst.setString(2, fit(codigoBarras, 15));
                    pst.setString(3, fit(nome, 250));
                    pst.setString(4, fit(descricao, 250));
                    pst.setString(5, fit(referencia, 50));
                    pst.setString(6, ativo ? "1" : "0");
                    pst.setString(7, fit(origemTrib, 1));
                    pst.setString(8, "N");                 // pode_balanca — ver javadoc
                    pst.setString(9, "N");                 // pode_fracionado (loja de peça)
                    pst.setDouble(10, precoCusto);
                    pst.setDouble(11, precoCusto);         // custo_medio: a origem só tem um custo
                    pst.setDouble(12, precoVenda);
                    pst.setDouble(13, precoPromo);
                    pst.setInt(14, ID_CATEGORIA_PADRAO);
                    setIntOrNull(pst, 15, idUnid);
                    setIntOrNull(pst, 16, idFab);
                    setIntOrNull(pst, 17, idNcm);
                    setIntOrNull(pst, 18, idCest);
                    setIntOrNull(pst, 19, idCst);
                    pst.setInt(20, cc.cfop);
                    pst.setDouble(21, aliqIcms);
                    pst.setString(22, fit(cstPis, 2));
                    pst.setDouble(23, aliqPis);
                    pst.setString(24, fit(cstCofins, 2));
                    pst.setDouble(25, aliqCofins);
                    pst.setString(26, fit(genero, 3));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[EcfFsProdutoStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codigo=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { /* segue */ } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[EcfFsProdutoStep] " + ins + " produto(s), regime "
            + (simples ? "SIMPLES (CST tabela B)" : "NORMAL (CST tabela A)")
            + "; " + comReferencia + " com referencia de fabrica. Referência da base do"
            + " cliente em 03/12/2026: 26.796 produtos, 6.852 com referencia.");
        if (semCst > 0) {
            // Nao e' erro de linha: e' o de-para do regime nao achar o codigo na tabela cst
            // do destino. O produto entra sem CST e o PDV reclama na primeira venda.
            LOG.warning("[EcfFsProdutoStep] ATENCAO: " + semCst + " produto(s) ficaram SEM id_cst"
                + " — o codigo resolvido pelo regime nao existe em lc_sistemas.cst (tabela "
                + (simples ? "B" : "A") + ").");
            guardarAmostraErro(ctx, semCst + " produto(s) sem id_cst (tabela "
                + (simples ? "B" : "A") + " do destino nao tem o codigo do regime)");
        }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    /** {@code PIS_06} / {@code COFINS_49} → {@code 06} / {@code 49}. Só o sufixo cabe no destino. */
    static String sufixoTributo(String raw) {
        if (raw == null) return "";
        String v = raw.trim();
        int us = v.lastIndexOf('_');
        if (us >= 0) v = v.substring(us + 1);
        v = v.replaceAll("[^0-9]", "");
        return v.length() > 2 ? v.substring(v.length() - 2) : v;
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback EcfFsProdutoStep");
    }
}

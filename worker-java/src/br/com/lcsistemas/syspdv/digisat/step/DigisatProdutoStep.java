package br.com.lcsistemas.syspdv.digisat.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * DIGISAT (MySQL produtos_servicos + _empresa + precos + estoques + tributos)
 * → lc_sistemas.produto.
 *
 * <p>SELECT-fonte espelha a seção [3] de {@code testes_origem_digisat.sql} (já validada
 * contra a origem), acrescido do IPI e do fornecedor por
 * {@code relacoes_produto_fornecedor}.
 *
 * <p>FKs resolvidas via mapas montados pelos steps anteriores:
 * {@code mapaNcmDigisat, mapaCestDigisat, mapaUnidadeDigisat, mapaCstB (CSOSN),
 * mapaCfopDigisat, mapaFornecedorDigisat}.
 *
 * <p>Decisões aprovadas (UF=PA / Simples Nacional):
 * <ul>
 *   <li>CST = CSOSN do perfil {@code contribuinte_simples_nacional_*} → tabela B.</li>
 *   <li>CEST ausente no destino ⇒ id_cest = NULL (não falha).</li>
 *   <li>origem mercadoria observada = '0' (nacional).</li>
 * </ul>
 *
 * <p>Os campos de tributo aqui preenchidos alimentam o {@code GrupoTributacaoStep}
 * automático (id_ncm, id_cst, id_cfop, id_cest, origem_produto, trib_genero,
 * trib_pissaida, trib_cofinssaida, trib_ipisaida).
 */
@SuppressWarnings("unchecked")
public class DigisatProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection src = ctx.getOrigemConn();
        Connection my  = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        Map<String, Integer> mNcm  = mapa(ctx, "mapaNcmDigisat");
        Map<String, Integer> mCest = mapa(ctx, "mapaCestDigisat");
        Map<String, Integer> mUnid = mapa(ctx, "mapaUnidadeDigisat");
        Map<String, Integer> mCstB = mapa(ctx, "mapaCstB");
        Map<String, Integer> mCfop = mapa(ctx, "mapaCfopDigisat");
        Map<String, Integer> mForn = mapa(ctx, "mapaFornecedorDigisat");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            // Schema de tributação varia por versão do DIGISAT (reforma IBS/CBS): campos e
            // tabelas podem faltar. SELECT/JOIN adaptativos — ausente vira NULL, não quebra.
            java.util.Set<String> Cuft  = probeColumns(src, "tributacoes_estadual_ufs_tributacao");
            java.util.Set<String> Copf  = probeColumns(src, "operacoes_fiscais");
            java.util.Set<String> Cpcof = probeColumns(src, "tributacoes_piscofins");
            java.util.Set<String> Cipi  = probeColumns(src, "tributacoes_ipi");
            java.util.Set<String> Crpf  = probeColumns(src, "relacoes_produto_fornecedor");
            // relacoes_produto_fornecedor com 0 docs vira tabela só com 'id' — join/coluna quebram.
            boolean temRpf = Crpf.contains("PRODUTO_SERVICO_EMPRESA_REFERENCIA")
                          && Crpf.contains("FORNECEDOR_REFERENCIA");
            String rpfJoin = temRpf
                ? "LEFT JOIN relacoes_produto_fornecedor rpf ON rpf.produto_servico_empresa_referencia = pse.id "
                : "";
            String fornRefSel = temRpf ? "rpf.fornecedor_referencia" : "NULL";

            // Codigo de barras: o CodigoBarras (topo) e quase sempre vazio nesta versao; os EANs reais
            // estao no array CodigosBarrasAlternativos -> tabela-filha. codigo_barras = 1o item (menor
            // idx) com fator=1; observacoes (longtext) recebe TODOS os codigos, um por linha, p/
            // identificacao posterior (a produto do LC so tem 1 campo de codigo de barras).
            Map<String, String> mapaBarras = new HashMap<>();          // parent_id -> codigo_barras principal
            Map<String, StringBuilder> mapaObs = new HashMap<>();      // parent_id -> todos os codigos (obs)
            java.util.Set<String> Cbar = probeColumns(src, "produtos_servicos_codigos_barras_alternativos");
            if (Cbar.contains("CODIGO_BARRAS") && Cbar.contains("PARENT_ID")) {
                String fatorExpr = Cbar.contains("FATOR_CONVERSAO_VENDA") ? "fator_conversao_venda" : "1";
                Statement stB = null; ResultSet rsB = null;
                try {
                    stB = src.createStatement();
                    rsB = stB.executeQuery(
                        "SELECT parent_id, codigo_barras, " + fatorExpr + " AS fator " +
                        "FROM produtos_servicos_codigos_barras_alternativos " +
                        "WHERE codigo_barras IS NOT NULL AND codigo_barras <> '' " +
                        "ORDER BY parent_id, idx");
                    while (rsB.next()) {
                        String pid = rsB.getString(1);
                        String cb  = rsB.getString(2);
                        if (pid == null || cb == null || cb.trim().isEmpty()) continue;
                        cb = cb.trim();
                        double fator = rsB.getDouble(3);
                        if (fator == 1.0 && !mapaBarras.containsKey(pid)) mapaBarras.put(pid, cb); // principal: 1o fator=1
                        StringBuilder sb = mapaObs.get(pid);           // obs: TODOS os codigos, 1 por linha
                        if (sb == null) { sb = new StringBuilder(); mapaObs.put(pid, sb); }
                        if (sb.length() > 0) sb.append("\n");
                        sb.append(cb);
                        if (fator > 0 && fator != 1.0) sb.append(" (x").append((long) fator).append(")"); // embalagem
                    }
                } catch (SQLException e) {
                    LOG.warning("[DigisatProdutoStep] codigos_barras_alternativos: " + e.getMessage());
                } finally { close(rsB); close(stB); }
            }
            LOG.info("[DigisatProdutoStep] codigos de barras: principal=" + mapaBarras.size() + " | listas p/ obs=" + mapaObs.size());

            st = src.createStatement();
            rs = st.executeQuery(
                "SELECT ps.id, ps.codigo_interno, ps.descricao, ps.codigo_barras, " +
                "ps.unidade_medida_sigla, ps.sub_grupo_referencia, " +
                "ps.pesavel, ps.indicador_producao_propria_terceiro_tipo, " +
                "pr.venda_valor, pr.custo_valor, es.preco_ultima_compra, " +
                "es.permite_venda_fracionada, ps.peso_bruto, ps.peso_liquido, " +
                "pse.margem_lucro_aplicada, " +
                // tributos (adaptativo por versão)
                "pse.ncm_nbs_codigo, pse.codigo_especificador_substituicao_tributaria, " +
                colExpr(Cuft,"uft","contribuinte_simples_nacional_situacao_tributaria_codigo") + " AS csosn, " +
                colExpr(Cuft,"uft","contribuinte_simples_nacional_origem_mercadoria_codigo") + " AS origem, " +
                colExpr(Copf,"opf","cfop_codigo") + " AS cfop_codigo, " +
                colExpr(Cpcof,"pcof","pis_saida_cst_piscofins_codigo") + " AS pis_cst, " +
                colExpr(Cpcof,"pcof","cofins_saida_cst_piscofins_codigo") + " AS cofins_cst, " +
                colExpr(Cpcof,"pcof","pis_saida_percentual") + " AS pis_aliq, " +
                colExpr(Cipi,"ipi","ipi_saida_cst_ipi_codigo") + " AS ipi_cst, " +
                fornRefSel + " AS forn_ref " +
                "FROM produtos_servicos ps " +
                "JOIN produtos_servicos_empresa pse ON pse.produto_servico_referencia = ps.id " +
                "LEFT JOIN precos   pr ON pr.id = pse.preco_referencia " +
                "LEFT JOIN estoques es ON es.id = pse.estoque_referencia " +
                // ICMS estadual (PA) — perfil Simples Nacional
                "LEFT JOIN tributacoes_estadual te ON te.id = pse.tributacao_estadual_referencia " +
                "LEFT JOIN tributacoes_estadual_ufs_tributacao uft ON uft.parent_id = te.id " +
                "LEFT JOIN operacoes_fiscais opf " +
                "       ON opf.id = uft.contribuinte_simples_nacional_operacao_fiscal_referencia " +
                // PIS/COFINS + IPI
                "LEFT JOIN tributacoes_federal tf ON tf.id = pse.tributacao_federal_referencia " +
                "LEFT JOIN tributacoes_piscofins pcof ON pcof.id = tf.tributacao_pis_cofins_referencia " +
                "LEFT JOIN tributacoes_ipi ipi ON ipi.id = tf.tributacao_ipi_referencia " +
                // fornecedor (relação produto×fornecedor) — só se a tabela tiver dados/colunas
                rpfJoin +
                "WHERE ps.ativo = 1 AND CHAR_LENGTH(TRIM(ps.descricao)) >= 1 " +
                "GROUP BY ps.id");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.produto(" +
                "codigo, referencia, nome, descricao, codigo_barras, " +
                "preco_venda, preco_custo, preco_compra, " +
                "peso_bruto, peso_liquido, margem_lucro, " +
                "pode_balanca, pode_fracionado, pode_producao_propria, " +
                "id_ncm, id_cest, id_cst, id_cfop, id_unidade, id_fornecedor, " +
                "origem_produto, trib_genero, trib_pissaida, trib_cofinssaida, " +
                "trib_pisaliqsaida, trib_ipisaida, observacoes, id_empresa) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)");

            while (rs.next()) {
                String idOrigem = rs.getString(1);
                String codigo   = s(rs.getString(2));
                String descricao = rs.getString(3);
                if (descricao == null || descricao.trim().isEmpty()) { contarIgnorados(ctx, 1); continue; }
                String codbarra = mapaBarras.get(idOrigem);              // 1o EAN alternativo (fator=1)
                if (codbarra == null || codbarra.trim().isEmpty())
                    codbarra = rs.getString(4);                          // fallback: CodigoBarras (topo)
                String unidade  = s(rs.getString(5)).toUpperCase();
                // sub_grupo_referencia é um ObjectId (vem "000...0" quando vazio) — não é
                // uma referência de produto utilizável; normaliza p/ null.
                String referencia = s(rs.getString(6));
                if (referencia.isEmpty() || referencia.matches("0{24}")) referencia = null;
                boolean pesavel = rs.getBoolean(7);
                String prodPropriaTipo = s(rs.getString(8));
                double prcVda   = clamp(rs.getDouble(9));
                double prcCst   = clamp(rs.getDouble(10));
                double prcCompra = clamp(rs.getDouble(11));
                boolean frac    = rs.getBoolean(12);
                double pesoB    = clamp(rs.getDouble(13));
                double pesoL    = clamp(rs.getDouble(14));
                double margem   = clamp(rs.getDouble(15));
                String ncm      = s(rs.getString(16)).replaceAll("[^0-9]", "");
                String cest     = s(rs.getString(17)).replaceAll("[^0-9]", "");
                String csosn    = s(rs.getString(18));
                String origemRaw = s(rs.getString(19));
                String cfop     = s(rs.getString(20)).replaceAll("[^0-9]", "");
                String pisCst   = s(rs.getString(21));
                String cofinsCst = s(rs.getString(22));
                double pisAliq  = clamp(rs.getDouble(23));
                String ipiCst   = s(rs.getString(24));
                String fornRef  = rs.getString(25);

                String balanca = pesavel ? "S" : "N";
                String fracS   = frac ? "S" : "N";
                String prodPropria = (prodPropriaTipo != null
                    && prodPropriaTipo.toLowerCase().contains("propria")) ? "S" : "N";

                // origem mercadoria: '0' (nacional) quando ausente
                String origem = origemRaw.isEmpty() ? "0" : origemRaw.replaceAll("[^0-9]", "");
                if (origem.isEmpty()) origem = "0";

                // trib_genero = 2 primeiros dígitos do NCM (GrupoTributacaoStep também preenche)
                String tribGenero = ncm.length() >= 2 ? ncm.substring(0, 2) : "";

                // FKs
                Integer idNcm  = mNcm.get(ncm);
                Integer idCest = cest.isEmpty() ? null : mCest.get(cest);  // CEST ausente ⇒ NULL
                Integer idUnid = mUnid.get(unidade);
                Integer idCst  = csosn.isEmpty() ? null : mCstB.get(csosn);   // Simples Nacional → tabela B
                Integer idCfop = cfop.isEmpty() ? null : mCfop.get(cfop);
                Integer idForn = (fornRef != null) ? mForn.get(fornRef) : null;

                try {
                    pst.setString(1,  fit(codigo, 50));
                    if (referencia == null) pst.setNull(2, Types.VARCHAR);
                    else                    pst.setString(2, fit(referencia, 50));
                    pst.setString(3,  fit(descricao, 250).toUpperCase());
                    pst.setString(4,  fit(descricao, 250).toUpperCase());
                    pst.setString(5,  fit(codbarra, 15));
                    pst.setDouble(6,  prcVda);
                    pst.setDouble(7,  prcCst);
                    pst.setDouble(8,  prcCompra);
                    pst.setDouble(9,  pesoB);
                    pst.setDouble(10, pesoL);
                    pst.setDouble(11, margem);
                    pst.setString(12, balanca);
                    pst.setString(13, fracS);
                    pst.setString(14, prodPropria);
                    setIntOrNull(pst, 15, idNcm);
                    setIntOrNull(pst, 16, idCest);
                    setIntOrNull(pst, 17, idCst);
                    setIntOrNull(pst, 18, idCfop);
                    setIntOrNull(pst, 19, idUnid);
                    setIntOrNull(pst, 20, idForn);
                    pst.setString(21, fit(origem, 1));
                    pst.setString(22, fit(tribGenero, 3));
                    pst.setString(23, fit(pisCst, 2));
                    pst.setString(24, fit(cofinsCst, 2));
                    pst.setDouble(25, pisAliq);
                    pst.setString(26, fit(ipiCst, 2));
                    StringBuilder obsSb = mapaObs.get(idOrigem);      // observacoes = todos os codigos (1 por linha)
                    if (obsSb != null && obsSb.length() > 0) pst.setString(27, obsSb.toString());
                    else pst.setNull(27, Types.VARCHAR);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[DigisatProdutoStep] id=" + idOrigem + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto id=" + idOrigem + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produtos_servicos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // BALANÇA: padrão 4 dígitos (lpad)
        execIgnore(my,
            "UPDATE lc_sistemas.produto SET codigo = LPAD(codigo,4,'0') " +
            "WHERE pode_balanca='S' AND LENGTH(codigo) < 4", "lpad balança");
        try { my.commit(); } catch (SQLException e) { /* ignora */ }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static Map<String, Integer> mapa(MigracaoContext ctx, String chave) {
        Map<String, Integer> m = ctx.get(chave);
        return m != null ? m : new HashMap<String, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int idx, Integer v) throws SQLException {
        if (v != null) pst.setInt(idx, v); else pst.setNull(idx, Types.INTEGER);
    }

    /** Limita valores absurdos que estouram double(12,4) do destino. */
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback DigisatProdutoStep");
    }
}

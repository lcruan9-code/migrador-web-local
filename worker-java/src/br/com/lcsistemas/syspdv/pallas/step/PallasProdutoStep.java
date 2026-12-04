package br.com.lcsistemas.syspdv.pallas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/**
 * PALLAS ({@code produto} ⋈ {@code estoque}) → {@code lc_sistemas.produto}
 *
 * <p>Base de referência: KEROBIS DOCES E CIA, 9.257 produtos, MEDIDO em 03/12/2026.
 *
 * <h3>Os dois códigos</h3>
 * {@code cod_prod} é a chave e o <b>código interno</b>; {@code cod_aux} é o <b>código de
 * barras</b>. Em 5.148 dos 9.257 os dois são iguais, porque o operador cadastra o produto
 * pelo próprio EAN — daí a confusão fácil de fazer. Distribuição do {@code cod_prod}: 5.043
 * com 13 dígitos e 3.846 com menos de 8. Do {@code cod_aux}: preenchido em 8.664, numérico
 * em 8.656, <b>sem um único duplicado</b>, e 341 com menos de 8 dígitos (código interno
 * digitado no campo do EAN, que por isso não vira código de barras).
 *
 * <p>Oito {@code cod_aux} têm lixo colado no fim do EAN ({@code 7896968301340UN19601}); o
 * {@link PallasUtil#prefixoNumerico} recupera o EAN em vez de descartar o código.
 *
 * <h3>Tributação — a origem só tem CSOSN</h3>
 * MEDIDO: {@code icms_cst} é <b>102 em 8.229 e 500 em 1.028</b>, e nada mais. São códigos da
 * tabela 'B' (Simples); o {@code cfop_estadual} confirma, 5102 nos primeiros e 5405 nos
 * segundos, e a própria loja se declara no Simples ({@code regime_tributario_cli = 1}).
 * Copiar o CSOSN direto acertaria no SIMPLES e <b>erraria calado no NORMAL</b>: '102' e '500'
 * não existem na tabela 'A' e o produto sairia sem CST, com o PDV do cliente sem emitir.
 * Quem manda é o regime escolhido no portal (CONTRATO §5) — ver {@link #resolverCstCfop}.
 *
 * <h3>Outras medições que explicam o código</h3>
 * <ul>
 *   <li>{@code icms_alq} é <b>0 nos 9.257</b>: a alíquota não está no cadastro. Vai 0 mesmo —
 *       no Simples quem recolhe é o DAS e o PDV não destaca ICMS.</li>
 *   <li>{@code dsct_max_prod} é <b>100,00 em 9.256</b> e 5,00 em um. No PALLAS 100 significa
 *       "sem limite"; migra como está, porque mudar para 0 proibiria desconto que a loja dá
 *       hoje.</li>
 *   <li>{@code estoque_prod} vem <b>negativo em 3.850</b> (41%). Não se zera aqui: quem zera
 *       negativo é o {@code AjusteGeralStep}, no fim, para todos os sistemas (CONTRATO §5).</li>
 *   <li>{@code balanca_prod} marca só <b>2</b> produtos.</li>
 *   <li>{@code comissao_prod}, {@code materia_prima_prod}, {@code adicional}, {@code combo},
 *       {@code grade_filho_prod} e {@code ingredientes_prod}: <b>zero</b> em toda a base.
 *       Nada de grade nem de cardápio aqui, apesar de o PALLAS suportar.</li>
 *   <li>{@code desc_final_prod} é o nome que o PDV mostra ("TWIX CHOCOLATE 40 g") e
 *       {@code desc_prod} é o nome curto ("TWIX CHOCOLATE"); os dois coincidem em 7.318.
 *       O longo vira {@code nome} e o curto {@code descricao}. Nenhum passa de 250.</li>
 * </ul>
 */
public class PallasProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    static final int CFOP_VENDA = 289;
    static final int CFOP_ST    = 355;

    /** Menos que isso não é código de barras, é código interno no campo errado. */
    private static final int MIN_BARRAS = 8;
    /** Tamanho da coluna {@code codigo_barras} do LC. */
    private static final int MAX_BARRAS = 15;

    @Override public String getNome() { return "ProdutoStep"; }

    /** Par CST/CSOSN + CFOP já resolvido para o regime do cliente. */
    static final class CstCfop {
        final String codigo; final int cfop;
        CstCfop(String codigo, int cfop) { this.codigo = codigo; this.cfop = cfop; }
    }

    /**
     * Traduz o CSOSN da origem para o código do <b>regime escolhido no portal</b>.
     *
     * <p>No SIMPLES o valor da origem vale como está (tabela 'B'); no NORMAL ele vira o CST
     * equivalente da tabela 'A'. O CFOP acompanha: 355 quando há substituição tributária,
     * 289 no resto (CONTRATO §5).
     *
     * <p>Perder a ST aqui faz o PDV cobrar ICMS que já foi retido — por isso o 500/60 é
     * testado antes do switch, e não como mais um caso dele.
     */
    static CstCfop resolverCstCfop(String csosnBruto, boolean simples) {
        String c = PallasUtil.s(csosnBruto).replaceAll("[^0-9]", "");
        if ("500".equals(c) || "60".equals(c)) return new CstCfop(simples ? "500" : "60", CFOP_ST);
        if ("101".equals(c)) return new CstCfop(simples ? "101" : "00", CFOP_VENDA);
        if ("103".equals(c)) return new CstCfop(simples ? "103" : "40", CFOP_VENDA);
        if ("300".equals(c)) return new CstCfop(simples ? "300" : "41", CFOP_VENDA);
        if ("400".equals(c)) return new CstCfop(simples ? "400" : "40", CFOP_VENDA);
        if ("900".equals(c)) return new CstCfop(simples ? "900" : "90", CFOP_VENDA);
        return new CstCfop(simples ? "102" : "00", CFOP_VENDA);
    }

    /**
     * CST de PIS/COFINS em dois dígitos. A origem grava "49" nos 9.256 e "07" num.
     * Vazio vira <b>99</b> (outras operações): "00" não é CST de PIS válido e derruba a NFC-e.
     */
    static String cstPisCofins(String bruto) {
        String v = PallasUtil.s(bruto).replaceAll("[^0-9]", "");
        if (v.isEmpty() || "0".equals(v) || "00".equals(v)) return "99";
        if (v.length() == 1) v = "0" + v;
        return v.length() > 2 ? v.substring(v.length() - 2) : v;
    }

    /**
     * Código de barras a partir do {@code cod_aux}. Devolve "" quando o que está lá é código
     * interno (menos de 8 dígitos) ou não tem prefixo numérico aproveitável.
     */
    static String barrasDe(String codAux) {
        String n = PallasUtil.prefixoNumerico(codAux);
        if (n.length() < MIN_BARRAS || n.length() > MAX_BARRAS) return "";
        return n;
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        boolean simples = !"NORMAL".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer> mapaUni  = PallasUtil.mapa(ctx, PallasUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mapaCat  = PallasUtil.mapa(ctx, PallasCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaNcm  = PallasUtil.mapa(ctx, PallasNcmStep.CHAVE_MAPA);
        Map<String, Integer> mapaCest = PallasUtil.mapa(ctx, PallasCestStep.CHAVE_MAPA);
        Map<String, Integer> mapaForn = PallasUtil.mapa(ctx, PallasFornecedorStep.CHAVE_MAPA);
        Map<String, Integer> mapaCst  = PallasUtil.mapa(ctx,
            simples ? PallasCstCfopStep.CHAVE_CST_B : PallasCstCfopStep.CHAVE_CST_A);

        String regimeOrigem = PallasEntidade.regimeDeclarado(origem);
        LOG.info("[PallasProdutoStep] regime do portal=" + (simples ? "SIMPLES (tabela B)" : "NORMAL (tabela A)")
            + " | regime_tributario_cli da origem=" + (regimeOrigem.isEmpty() ? "(não declarado)" : regimeOrigem));

        int ins = 0, ign = 0, err = 0, semBarras = 0, semPreco = 0, semFornecedor = 0, semNcm = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT p.cod_prod, p.cod_aux, p.desc_final_prod, p.desc_prod, p.cod_uni, p.cod_emb, "
                + "p.cod_forn, p.id_grupo, p.dias_vld_prod, p.preco_cst_prod, p.preco_vnd_prod, "
                + "p.preco_vnd2_prod, p.preco_vnd3_prod, p.preco_vnd4_prod, p.qtd_min_tab2, "
                + "p.qtd_min_tab3, p.qtd_min_tab4, p.dsct_max_prod, p.qtd_min_prod, p.stt_prod, "
                + "p.balanca_prod, p.comissao_prod, p.dt_cad_prod, p.dt_alt_prod, "
                + "p.promocao_de, p.promocao_ate, p.promocao_desconto, "
                + "p.ncm_codigo, p.cest, p.icms_origem, p.icms_cst, p.icms_alq, p.icms_red_bc, "
                + "p.pis_cst, p.pis_alq, p.cofins_cst, p.cofins_alq, p.ipi_cst, p.ipi_alq, "
                + "p.ingredientes_prod, e.desc_emb, COALESCE(s.estoque_prod, 0) AS saldo "
                + "FROM produto p "
                + "LEFT JOIN estoque s ON s.cod_prod = p.cod_prod "
                + "LEFT JOIN embalagem e ON e.cod_emb = p.cod_emb "
                + "WHERE CHAR_LENGTH(TRIM(COALESCE(p.desc_final_prod,''))) >= 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto("
                + "codigo, codigo_barras, referencia, nome, descricao, ativo, origem_produto, "
                + "pode_balanca, pode_fracionado, preco_compra, preco_custo, custo_medio, "
                + "preco_venda, preco_venda2, qtd_minimapv2, preco_venda3, qtd_minimapv3, "
                + "preco_venda4, qtd_minimapv4, desconto_max, estoque, estoque_minimo, "
                + "qtd_diasvalidade, comissao, preco_promocao, data_promocaoinicial, "
                + "data_promocaofinal, datahora_cadastro, datahora_alteracao, observacoes, "
                + "trib_icmsaliqsaida, trib_icmsaliqredbasecalcsaida, trib_pissaida, "
                + "trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, trib_ipisaida, "
                + "trib_ipialiqsaida, trib_genero, id_unidade, id_categoria, id_fornecedor, "
                + "id_ncm, id_cest, id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?, ?,?, ?,?,?, ?,?,?,?,?, ?,?,?, ?,?, ?,?, ?,?,?, ?,?,?, "
                + "?,?,?,?,?,?,?,?,?, ?,?,?,?,?,?,?," + ID_EMPRESA + ")");

            while (rs.next()) {
                String codigo = PallasUtil.s(rs.getString("cod_prod"));
                String nome   = PallasUtil.s(rs.getString("desc_final_prod"));
                if (nome.isEmpty()) { ign++; continue; }

                String codAux = PallasUtil.txt(rs, "cod_aux");
                String barras = barrasDe(codAux);
                if (barras.isEmpty()) semBarras++;
                // cod_aux que não é EAN ainda é um código do cliente: vale como referência
                String referencia = barras.isEmpty() ? codAux : "";

                String ncm  = PallasNcmStep.recompor(rs.getString("ncm_codigo"));
                String cest = PallasCestStep.limpar(rs.getString("cest"));
                if (ncm.isEmpty()) semNcm++;

                double custo  = PallasUtil.clamp(rs.getDouble("preco_cst_prod"));
                double venda  = PallasUtil.clamp(rs.getDouble("preco_vnd_prod"));
                if (venda <= 0) semPreco++;

                CstCfop fiscal = resolverCstCfop(rs.getString("icms_cst"), simples);
                Integer idCst  = mapaCst.get(fiscal.codigo);

                Integer idForn = mapaForn.get(PallasUtil.s(rs.getString("cod_forn")));
                if (idForn == null) semFornecedor++;   // inclui os 3.660 da própria loja

                boolean balanca = rs.getInt("balanca_prod") == 1;
                String genero   = ncm.length() >= 2 ? ncm.substring(0, 2) : "";

                try {
                    int i = 1;
                    pst.setString(i++, fit(codigo, 50));
                    pst.setString(i++, fit(barras, MAX_BARRAS));
                    pst.setString(i++, fit(referencia, 50));
                    pst.setString(i++, fit(nome, 250));
                    pst.setString(i++, fit(PallasUtil.txt(rs, "desc_prod"), 250));
                    pst.setString(i++, rs.getInt("stt_prod") == 0 ? "0" : "1");
                    pst.setString(i++, fit(PallasUtil.txt(rs, "icms_origem"), 1));
                    // balança de etiqueta anda junto com fracionado: produto pesado vende em kg
                    pst.setString(i++, balanca ? "S" : "N");
                    pst.setString(i++, balanca ? "S" : "N");
                    pst.setDouble(i++, custo);
                    pst.setDouble(i++, custo);
                    pst.setDouble(i++, custo);
                    pst.setDouble(i++, venda);
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("preco_vnd2_prod")));
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("qtd_min_tab2")));
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("preco_vnd3_prod")));
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("qtd_min_tab3")));
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("preco_vnd4_prod")));
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("qtd_min_tab4")));
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("dsct_max_prod")));
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("saldo")));
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("qtd_min_prod")));
                    pst.setString(i++, fit(PallasUtil.txt(rs, "dias_vld_prod"), 4));
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("comissao_prod")));
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("promocao_desconto")));
                    setData(pst, i++, PallasUtil.safeGetDate(rs, "promocao_de"));
                    setData(pst, i++, PallasUtil.safeGetDate(rs, "promocao_ate"));
                    setHora(pst, i++, PallasUtil.safeGetTimestamp(rs, "dt_cad_prod"));
                    setHora(pst, i++, PallasUtil.safeGetTimestamp(rs, "dt_alt_prod"));
                    pst.setString(i++, montarObs(rs));
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("icms_alq")));
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("icms_red_bc")));
                    pst.setString(i++, cstPisCofins(rs.getString("pis_cst")));
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("pis_alq")));
                    pst.setString(i++, cstPisCofins(rs.getString("cofins_cst")));
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("cofins_alq")));
                    pst.setString(i++, fit(PallasUtil.txt(rs, "ipi_cst"), 2));
                    pst.setDouble(i++, PallasUtil.clamp(rs.getDouble("ipi_alq")));
                    pst.setString(i++, fit(genero, 3));
                    PallasUtil.setIntOrNull(pst, i++, mapaUni.get(PallasUtil.s(rs.getString("cod_uni"))));
                    PallasUtil.setIntOrNull(pst, i++, mapaCat.get(PallasUtil.s(rs.getString("id_grupo"))));
                    PallasUtil.setIntOrNull(pst, i++, idForn);
                    PallasUtil.setIntOrNull(pst, i++, ncm.isEmpty()  ? null : mapaNcm.get(ncm));
                    PallasUtil.setIntOrNull(pst, i++, cest.isEmpty() ? null : mapaCest.get(cest));
                    PallasUtil.setIntOrNull(pst, i++, idCst);
                    pst.setInt(i++, fiscal.cfop);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[PallasProdutoStep] cod_prod=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto cod_prod=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { /* segue */ } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[PallasProdutoStep] inseridos=" + ins + " ignorados=" + ign + " erros=" + err
            + " semCodigoBarras=" + semBarras + " semPreco=" + semPreco
            + " semNcm=" + semNcm + " semFornecedor=" + semFornecedor
            + " (o 'semFornecedor' inclui os produtos da própria loja, que é o 'sem fornecedor' do PALLAS)");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Embalagem de compra: o LC não tem campo para ela, então vai na observação. */
    private static String montarObs(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String emb  = PallasUtil.txt(rs, "desc_emb");
        String ingr = PallasUtil.txt(rs, "ingredientes_prod");
        if (!emb.isEmpty())  sb.append("EMBALAGEM: ").append(emb);
        if (!ingr.isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append("INGREDIENTES: ").append(ingr);
        }
        return sb.toString();
    }

    private static void setData(PreparedStatement pst, int idx, Date d) throws SQLException {
        if (d != null) pst.setDate(idx, d); else pst.setNull(idx, Types.DATE);
    }

    private static void setHora(PreparedStatement pst, int idx, Timestamp t) throws SQLException {
        if (t != null) pst.setTimestamp(idx, t); else pst.setNull(idx, Types.TIMESTAMP);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback PallasProdutoStep");
    }
}

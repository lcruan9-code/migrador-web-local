package br.com.lcsistemas.syspdv.controlaestoque.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * CONTROLA ESTOQUE ({@code tbProduto}) → {@code lc_sistemas.produto}
 *
 * <p>Base de referência: loja de móveis e eletrodomésticos de Itarantim/BA, 658 produtos,
 * MEDIDO em 04/12/2026 a partir do {@code BancoEstoque.bak} (única fonte: não veio script
 * do setor nem relatório).
 *
 * <h3>Tudo é varchar, inclusive número</h3>
 * A origem não tem uma coluna numérica sequer nas tabelas de cadastro: preço, estoque e
 * quantidade são texto em pt-BR ({@code "2.800,08"}). Daí todo número passar por
 * {@link StepBase#numBR}, nunca por {@code getDouble} — o {@code getDouble} do driver leria
 * {@code "2.800,08"} como 2.8 ou estouraria, e o erro passaria calado.
 *
 * <h3>Tributação: a origem NÃO tem CST nem CSOSN</h3>
 * MEDIDO: {@code tbProduto.icms} é <b>'0,00' em 657 dos 658</b> (a exceção tem um NCM
 * digitado ali por engano) — é campo de <b>alíquota</b>, não de situação tributária. Não
 * existe coluna de CST/CSOSN em lugar nenhum do banco, e {@code cest} está vazio nos 658.
 * O {@code cfop} é '5102' em 656 e vazio em 2.
 *
 * <p>Com a origem muda, quem decide é o <b>regime escolhido no portal</b> (CONTRATO §5):
 * SIMPLES → CSOSN 102 (tabela 'B'), NORMAL → CST 00 (tabela 'A'), CFOP 289 nos dois. Nunca
 * por heurística em cima do nome ou do NCM do produto. Sem ST na origem, não há 355 aqui.
 *
 * <h3>Outras medições que explicam o código</h3>
 * <ul>
 *   <li>{@code codigoBarra} e {@code ean} são o mesmo valor em 534 produtos; 2 têm só
 *       {@code ean}. Por isso a barra sai de {@code codigoBarra} com {@code ean} de reserva.
 *       <b>11 códigos de barras se repetem em mais de um produto</b> — a coluna do LC não é
 *       única, então entram como estão; limpar isso é trabalho de cadastro, não de migração.</li>
 *   <li>{@code saldoEstoque} vem <b>negativo em 127</b> e zerado em 100. Não se zera aqui:
 *       negativo é zerado pelo {@code AjusteGeralStep}, no fim, para todos (CONTRATO §5).</li>
 *   <li><b>1 produto sem nome</b> (id 1152, com todos os campos vazios) é ignorado.</li>
 *   <li>{@code valorMinimoVenda} <b>não</b> é piso de venda: está em 1.605,50 num produto
 *       que vende a 800,00. Sem campo equivalente no LC e sem como confiar no significado,
 *       vai para a observação em vez de virar preço.</li>
 *   <li>{@code possuiGrade} é 'S' em 1 produto, mas a {@code tbGrade} está vazia: não há
 *       grade para migrar.</li>
 *   <li>{@code tbProduto.fornecedor} guarda o <b>nome</b> do fornecedor, não o id — 532
 *       produtos preenchidos, 26 nomes distintos, todos batendo com a {@code tbFornecedor}.</li>
 * </ul>
 */
public class ControlaEstoqueProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    static final int CFOP_VENDA = 289;

    /** Menos que isso não é código de barras, é código interno no campo errado. */
    private static final int MIN_BARRAS = 8;
    /** Tamanho da coluna {@code codigo_barras} do LC. */
    private static final int MAX_BARRAS = 15;

    @Override public String getNome() { return "ProdutoStep"; }

    /**
     * CST/CSOSN do regime escolhido no portal. A origem não informa nada: ver o javadoc da
     * classe. SIMPLES devolve o CSOSN 102 da tabela 'B'; NORMAL, o CST 00 da tabela 'A'.
     */
    static String cstDoRegime(boolean simples) { return simples ? "102" : "00"; }

    /**
     * Código de barras a partir do par {@code codigoBarra} / {@code ean}. Devolve "" quando
     * o que está lá tem menos de 8 dígitos (código interno) ou não cabe na coluna do LC.
     */
    static String barrasDe(String codigoBarra, String ean) {
        String n = ControlaEstoqueUtil.s(codigoBarra).replaceAll("[^0-9]", "");
        if (n.isEmpty()) n = ControlaEstoqueUtil.s(ean).replaceAll("[^0-9]", "");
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

        Map<String, Integer> mapaUni  = ControlaEstoqueUtil.mapa(ctx, ControlaEstoqueUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mapaCat  = ControlaEstoqueUtil.mapa(ctx, ControlaEstoqueCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaFab  = ControlaEstoqueUtil.mapa(ctx, ControlaEstoqueFabricanteStep.CHAVE_MAPA);
        Map<String, Integer> mapaNcm  = ControlaEstoqueUtil.mapa(ctx, ControlaEstoqueNcmStep.CHAVE_MAPA);
        Map<String, Integer> mapaForn = ControlaEstoqueUtil.mapa(ctx, ControlaEstoqueFornecedorStep.CHAVE_MAPA_NOME);
        Map<String, Integer> mapaCst  = ControlaEstoqueUtil.mapa(ctx,
            simples ? ControlaEstoqueCstCfopStep.CHAVE_CST_B : ControlaEstoqueCstCfopStep.CHAVE_CST_A);

        String cst = cstDoRegime(simples);
        Integer idCst = mapaCst.get(cst);
        LOG.info("[ControlaEstoqueProdutoStep] regime do portal="
            + (simples ? "SIMPLES (tabela B)" : "NORMAL (tabela A)")
            + " | CST/CSOSN aplicado a todos=" + cst + " | CFOP=" + CFOP_VENDA
            + " (a origem nao tem coluna de CST — ver javadoc)");
        if (idCst == null)
            LOG.warning("[ControlaEstoqueProdutoStep] CST '" + cst + "' nao existe na lc_sistemas.cst "
                + "da tabela escolhida — os produtos sairao sem id_cst.");

        int ins = 0, ign = 0, err = 0, semBarras = 0, semPreco = 0, semFornecedor = 0, semNcm = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT id, produto, descricao, codigoBarra, ean, categoria, marca, fornecedor, "
                + "unidadeComercial, prateleira, estoqueMinimo, estoqueMaximo, saldoEstoque, "
                + "precoCusto, valorVenda, valorMinimoVenda, valorPromocao, descontoFinal, "
                + "fretePago, despesas, comissao, diasGarantia, ncm, exTipi, genero, cfop, "
                + "obs, lote, dataCadastro, dataValidade, idProdutoFornecedor "
                + "FROM tbProduto WHERE LEN(LTRIM(RTRIM(ISNULL(produto, '')))) >= 1 "
                + "ORDER BY id");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto("
                + "codigo, codigo_barras, cod_ean, referencia, nome, descricao, ativo, "
                + "origem_produto, pode_balanca, pode_fracionado, "
                + "preco_compra, preco_custo, custo_medio, preco_venda, preco_promocao, "
                + "desconto_max, valor_frete, comissao, "
                + "estoque, estoque_minimo, estoque_max, qtd_diasvalidade, "
                + "local, ex_tipi, trib_genero, trib_icmsaliqsaida, "
                + "trib_pissaida, trib_pisaliqsaida, trib_cofinssaida, trib_cofinsaliqsaida, "
                + "datahora_cadastro, observacoes, "
                + "id_unidade, id_categoria, id_fabricante, id_fornecedor, id_ncm, "
                + "id_cst, id_cfop, id_empresa) "
                + "VALUES (?,?,?,?,?,?,'1', '0','N','N', ?,?,?,?,?, ?,?,?, ?,?,?,?, "
                + "?,?,?,0.000, '99',0.000,'99',0.000, ?,?, ?,?,?,?,?, ?,?," + ID_EMPRESA + ")");

            while (rs.next()) {
                String codigo = ControlaEstoqueUtil.txt(rs, "id");
                String nome   = ControlaEstoqueUtil.txt(rs, "produto");
                if (nome.isEmpty()) { ign++; continue; }

                String barras = barrasDe(ControlaEstoqueUtil.txt(rs, "codigoBarra"),
                                         ControlaEstoqueUtil.txt(rs, "ean"));
                if (barras.isEmpty()) semBarras++;

                String ncm = ControlaEstoqueNcmStep.limpar(ControlaEstoqueUtil.txt(rs, "ncm"));
                if (ncm.isEmpty()) semNcm++;

                double custo = ControlaEstoqueUtil.clamp(numBR(rs, "precoCusto"));
                double venda = ControlaEstoqueUtil.clamp(numBR(rs, "valorVenda"));
                if (venda <= 0) semPreco++;

                String nomeForn = ControlaEstoqueUtil.chaveNome(ControlaEstoqueUtil.txt(rs, "fornecedor"));
                Integer idForn  = nomeForn.isEmpty() ? null : mapaForn.get(nomeForn);
                if (idForn == null) semFornecedor++;

                // o genero da NF-e é o capítulo do NCM; a coluna da origem vem vazia
                String genero = ControlaEstoqueUtil.txt(rs, "genero");
                if (genero.isEmpty() && ncm.length() >= 2) genero = ncm.substring(0, 2);

                try {
                    int i = 1;
                    pst.setString(i++, fit(codigo, 50));
                    pst.setString(i++, fit(barras, MAX_BARRAS));
                    pst.setString(i++, fit(barras, 14));
                    pst.setString(i++, fit(ControlaEstoqueUtil.txt(rs, "idProdutoFornecedor"), 50));
                    pst.setString(i++, fit(nome, 250));
                    pst.setString(i++, fit(ControlaEstoqueUtil.txt(rs, "descricao"), 250));
                    pst.setDouble(i++, custo);
                    pst.setDouble(i++, custo);
                    pst.setDouble(i++, custo);
                    pst.setDouble(i++, venda);
                    pst.setDouble(i++, ControlaEstoqueUtil.clamp(numBR(rs, "valorPromocao")));
                    pst.setDouble(i++, ControlaEstoqueUtil.clamp(numBR(rs, "descontoFinal")));
                    pst.setDouble(i++, ControlaEstoqueUtil.clamp(numBR(rs, "fretePago")));
                    pst.setDouble(i++, ControlaEstoqueUtil.clamp(numBR(rs, "comissao")));
                    pst.setDouble(i++, ControlaEstoqueUtil.clamp(numBR(rs, "saldoEstoque")));
                    pst.setDouble(i++, ControlaEstoqueUtil.clamp(numBR(rs, "estoqueMinimo")));
                    pst.setDouble(i++, ControlaEstoqueUtil.clamp(numBR(rs, "estoqueMaximo")));
                    pst.setString(i++, fit(ControlaEstoqueUtil.txt(rs, "diasGarantia"), 4));
                    pst.setString(i++, fit(ControlaEstoqueUtil.txt(rs, "prateleira"), 80));
                    pst.setString(i++, fit(ControlaEstoqueUtil.txt(rs, "exTipi"), 3));
                    pst.setString(i++, fit(genero, 3));
                    ControlaEstoqueUtil.setData(pst, i++, ControlaEstoqueUtil.data(rs, "dataCadastro"));
                    pst.setString(i++, montarObs(rs));
                    ControlaEstoqueUtil.setIntOrNull(pst, i++,
                        mapaUni.get(ControlaEstoqueUtil.chaveNome(ControlaEstoqueUtil.txt(rs, "unidadeComercial"))));
                    ControlaEstoqueUtil.setIntOrNull(pst, i++,
                        mapaCat.get(ControlaEstoqueUtil.chaveNome(ControlaEstoqueUtil.txt(rs, "categoria"))));
                    ControlaEstoqueUtil.setIntOrNull(pst, i++,
                        mapaFab.get(ControlaEstoqueUtil.chaveNome(ControlaEstoqueUtil.txt(rs, "marca"))));
                    ControlaEstoqueUtil.setIntOrNull(pst, i++, idForn);
                    ControlaEstoqueUtil.setIntOrNull(pst, i++, ncm.isEmpty() ? null : mapaNcm.get(ncm));
                    ControlaEstoqueUtil.setIntOrNull(pst, i++, idCst);
                    pst.setInt(i++, CFOP_VENDA);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ControlaEstoqueProdutoStep] id=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto id=" + codigo + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { /* segue */ } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo tbProduto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[ControlaEstoqueProdutoStep] inseridos=" + ins + " ignorados=" + ign + " erros=" + err
            + " semCodigoBarras=" + semBarras + " semPreco=" + semPreco
            + " semNcm=" + semNcm + " semFornecedor=" + semFornecedor);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O que o LC não tem campo próprio para guardar. */
    private static String montarObs(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String minimo   = ControlaEstoqueUtil.txt(rs, "valorMinimoVenda");
        String despesas = ControlaEstoqueUtil.txt(rs, "despesas");
        String lote     = ControlaEstoqueUtil.txt(rs, "lote");
        String cfop     = ControlaEstoqueUtil.txt(rs, "cfop");
        String obs      = ControlaEstoqueUtil.txt(rs, "obs");
        if (!minimo.isEmpty())   sb.append("VALOR MINIMO DE VENDA (origem): ").append(minimo).append(" | ");
        if (!despesas.isEmpty()) sb.append("DESPESAS: ").append(despesas).append(" | ");
        if (!lote.isEmpty())     sb.append("LOTE: ").append(lote).append(" | ");
        if (!cfop.isEmpty())     sb.append("CFOP NA ORIGEM: ").append(cfop).append(" | ");
        if (!obs.isEmpty())      sb.append(obs);
        return sb.toString();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto",
            "rollback ControlaEstoqueProdutoStep");
    }
}

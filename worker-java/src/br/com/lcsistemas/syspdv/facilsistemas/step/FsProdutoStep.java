package br.com.lcsistemas.syspdv.facilsistemas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * FACIL SISTEMAS ({@code PRODUTOS}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>5.973 produtos na base de referência, com preço, tributação e estoque na mesma linha.
 * A alíquota de ICMS mora fora, na {@code ALIQUOTAS} (13 linhas), e vem pelo
 * {@code ALIQUOTAS_ID} — é o {@code update ... inner join aliquotas} do script.
 *
 * <p><b>A tributação tem dois caminhos, e o {@code CST_ID} tem três dígitos.</b> O script do
 * setor só escreve o caminho do SIMPLES ({@code where c.tabela = 'B'}, lendo o
 * {@code CSOSN_ID}) e deixa o regime NORMAL sem resposta. O contrato (seção 5) não permite
 * isso: quem escolhe é o regime que o portal manda, e cada regime tem a sua tabela de CST.
 *
 * <p>No NORMAL o código vem de {@code SUBSTRING(CST_ID, 2)}, porque <b>o primeiro dígito do
 * {@code CST_ID} é a origem da mercadoria, não o CST</b>. A base prova a leitura sozinha:
 * {@code CSOSN_ID = '500'} aparece em 1.583 produtos e {@code CST_ID = '060'} nos
 * <b>mesmos</b> 1.583 — 500 no SIMPLES e 60 no NORMAL são os dois a substituição tributária.
 * Os demais seguem o mesmo desenho: {@code '000'} é origem 0 + CST 00, {@code '520'} é
 * origem 5 + CST 20, {@code '041'} é origem 0 + CST 41.
 *
 * <p><b>CFOP acompanha o CST</b> (contrato seção 5): 355 quando há substituição tributária
 * (CSOSN 500 / CST 60), 289 no resto. O script faz o mesmo
 * ({@code CASE csosn_id WHEN 500 THEN 355 ELSE 289 END}), mas só pelo CSOSN.
 *
 * <p>Tudo que o script faz NA ORIGEM (ALTER TABLE + UPDATE com JOIN) vira mapa em memória; o
 * banco do cliente não é alterado.
 */
public class FsProdutoStep extends StepBase {

    private static final int AUTO_INCREMENT_INICIAL = 100000;
    /** CFOP de venda tributada normal. */
    private static final int CFOP_PADRAO = 289;
    /** CFOP de venda com substituição tributária. */
    private static final int CFOP_ST = 355;
    /** {@code codigo_barras} do LC é varchar(15). */
    private static final int BARRAS_MAX = 15;
    private static final String CSOSN_PADRAO = "102";
    private static final String CST_PADRAO = "00";
    private static final String CSOSN_ST = "500";
    private static final String CST_ST = "60";

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = " + AUTO_INCREMENT_INICIAL,
                   "reset AI produto");

        Map<String, Integer> mapaUnidade      = mapa(ctx, FsUtil.MAPA_UNIDADE);
        Map<String, Integer> mapaCategoria    = mapa(ctx, FsUtil.MAPA_CATEGORIA);
        Map<String, Integer> mapaSubcategoria = mapa(ctx, FsUtil.MAPA_SUBCATEGORIA);
        Map<String, Integer> mapaFabricante   = mapa(ctx, FsUtil.MAPA_FABRICANTE);
        Map<String, Integer> mapaNcm          = mapa(ctx, FsUtil.MAPA_NCM);
        Map<String, Integer> mapaCest         = mapa(ctx, FsUtil.MAPA_CEST);
        Map<String, Double>  aliquotas        = carregarAliquotas(ctx);

        boolean simples = ehSimples(ctx);
        Map<String, Integer> csts;
        try {
            csts = FsUtil.cstsDoRegime(my, simples);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cst: " + e.getMessage(), e);
        }
        Integer cstPadrao = csts.get(simples ? CSOSN_PADRAO : CST_PADRAO);
        LOG.info("[FsProdutoStep] regime=" + (simples ? "SIMPLES (tabela B, pelo CSOSN_ID)"
                                                      : "NORMAL (tabela A, pelo CST_ID sem a origem)")
               + " | padrao id_cst=" + cstPadrao + " | " + aliquotas.size() + " aliquota(s) de ICMS");

        int ins = 0, ign = 0, err = 0, comSt = 0, inativos = 0, barrasDescartadas = 0;
        int semCategoria = 0, semSubcategoria = 0, semUnidade = 0, semFabricante = 0, importados = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(observacoes, codigo, nome, descricao, "
                + "referencia, codigo_barras, trib_genero, datahora_cadastro, "
                + "datahora_alteracao, preco_custo, custo_medio, preco_venda, preco_venda2, "
                + "preco_venda3, preco_venda4, comissao_valor, estoque, estoque_minimo, "
                + "estoque_max, peso_liquido, peso_bruto, trib_ipisaida, trib_pissaida, "
                + "trib_cofinssaida, trib_pisaliqsaida, trib_cofinsaliqsaida, "
                + "trib_icmsaliqsaida, id_categoria, id_subcategoria, id_unidade, "
                + "id_fabricante, id_ncm, id_cest, id_cst, id_cfop, ativo, origem_produto, "
                + "id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,NOW(),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,"
                + "?,?,?,?," + ID_EMPRESA + ")");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT PRODUTOS_ID, PRODUTO_NOME, PRODUTO_NOME1, PRODUTO_CODIGO_ADICIONAL, "
              + "PRODUTO_CODIGO_BARRAS, NCM_NCM, PRODUTO_CEST, PRODUTO_CADASTRO, "
              + "PRODUTO_PRECO_CUSTO, PRODUTO_CUSTO_MEDIO, PRODUTO_PRECO, PRODUTO_PRECO1, "
              + "PRODUTO_PRECO2, PRODUTO_PRECO_ATACADO, PRODUTO_COMISSAO, PRODUTO_ESTOQUE, "
              + "PRODUTO_ESTOQUE_MINIMO, PRODUTO_ESTOQUE_MAXIMO, PRODUTO_PESO_LIQUIDO, "
              + "PRODUTO_PESO_BRUTO, CST_IPI_ID, CST_PIS_ID, CST_COFINS_ID, PRODUTO_PIS, "
              + "PRODUTO_COFINS, CST_ID, CSOSN_ID, DEPARTAMENTOS_ID, SUBGRUPOS_ID, "
              + "UNIDADES_ID, FABRICANTES_ID, ALIQUOTAS_ID, PRODUTO_DESATIVADO "
              + "FROM PRODUTOS ORDER BY PRODUTOS_ID");

            while (rs.next()) {
                // Regra do script: where length(trim(produto_nome)) >= 1.
                String nome = FsUtil.upper(rs, "PRODUTO_NOME");
                if (nome.isEmpty()) { ign++; continue; }

                String ncm = FsUtil.normNcm(FsUtil.txt(rs, "NCM_NCM"));
                String cest = FsUtil.normCest(FsUtil.txt(rs, "PRODUTO_CEST"));

                String barrasBruto = FsUtil.txt(rs, "PRODUTO_CODIGO_BARRAS");
                String barras = FsUtil.normBarras(barrasBruto);
                if (barras.isEmpty() && !barrasBruto.replaceAll("[^0-9]", "").isEmpty()) {
                    barrasDescartadas++;
                }

                String codigoTributario = simples
                        ? csosnDoScript(FsUtil.txt(rs, "CSOSN_ID"), csts)
                        : cstDoCstId(FsUtil.txt(rs, "CST_ID"), csts);
                Integer idCst = csts.get(codigoTributario);
                if (idCst == null) idCst = cstPadrao;
                boolean st_ = simples ? CSOSN_ST.equals(codigoTributario)
                                      : CST_ST.equals(codigoTributario);
                if (st_) comSt++;

                boolean desativado = FsUtil.num(rs, "PRODUTO_DESATIVADO") != 0;
                if (desativado) inativos++;

                String origem = origemDoCstId(FsUtil.txt(rs, "CST_ID"));
                if (!"0".equals(origem)) importados++;

                Integer idCategoria    = mapaCategoria.get(FsUtil.txt(rs, "DEPARTAMENTOS_ID"));
                Integer idSubcategoria = mapaSubcategoria.get(FsUtil.txt(rs, "SUBGRUPOS_ID"));
                Integer idUnidade      = mapaUnidade.get(FsUtil.txt(rs, "UNIDADES_ID"));
                Integer idFabricante   = mapaFabricante.get(FsUtil.txt(rs, "FABRICANTES_ID"));
                if (idCategoria == null)    semCategoria++;
                if (idSubcategoria == null) semSubcategoria++;
                if (idUnidade == null)      semUnidade++;
                if (idFabricante == null)   semFabricante++;

                try {
                    pst.setString(1, FsUtil.MARCA);
                    pst.setString(2, fit(FsUtil.txt(rs, "PRODUTOS_ID"), 50));
                    pst.setString(3, fit(nome, 250));
                    pst.setString(4, fit(FsUtil.upper(rs, "PRODUTO_NOME1"), 250));
                    pst.setString(5, fit(FsUtil.upper(rs, "PRODUTO_CODIGO_ADICIONAL"), 50));
                    pst.setString(6, fit(barras, BARRAS_MAX));
                    pst.setString(7, ncm.length() >= 2 ? ncm.substring(0, 2) : "");
                    pst.setString(8, dataHoraCadastro(rs));
                    pst.setDouble(9,  FsUtil.num(rs, "PRODUTO_PRECO_CUSTO"));
                    pst.setDouble(10, FsUtil.num(rs, "PRODUTO_CUSTO_MEDIO"));
                    pst.setDouble(11, FsUtil.num(rs, "PRODUTO_PRECO"));
                    pst.setDouble(12, FsUtil.num(rs, "PRODUTO_PRECO1"));
                    pst.setDouble(13, FsUtil.num(rs, "PRODUTO_PRECO2"));
                    pst.setDouble(14, FsUtil.num(rs, "PRODUTO_PRECO_ATACADO"));
                    pst.setDouble(15, FsUtil.num(rs, "PRODUTO_COMISSAO"));
                    pst.setDouble(16, FsUtil.num(rs, "PRODUTO_ESTOQUE"));
                    pst.setDouble(17, FsUtil.num(rs, "PRODUTO_ESTOQUE_MINIMO"));
                    pst.setDouble(18, FsUtil.num(rs, "PRODUTO_ESTOQUE_MAXIMO"));
                    pst.setDouble(19, FsUtil.num(rs, "PRODUTO_PESO_LIQUIDO"));
                    pst.setDouble(20, FsUtil.num(rs, "PRODUTO_PESO_BRUTO"));
                    pst.setString(21, FsUtil.normCstDoisDigitos(FsUtil.txt(rs, "CST_IPI_ID")));
                    pst.setString(22, FsUtil.normCstDoisDigitos(FsUtil.txt(rs, "CST_PIS_ID")));
                    pst.setString(23, FsUtil.normCstDoisDigitos(FsUtil.txt(rs, "CST_COFINS_ID")));
                    pst.setDouble(24, FsUtil.num(rs, "PRODUTO_PIS"));
                    pst.setDouble(25, FsUtil.num(rs, "PRODUTO_COFINS"));
                    pst.setDouble(26, aliquotaIcms(aliquotas, FsUtil.txt(rs, "ALIQUOTAS_ID")));
                    setIdOuNulo(pst, 27, idCategoria);
                    setIdOuNulo(pst, 28, idSubcategoria);
                    setIdOuNulo(pst, 29, idUnidade);
                    setIdOuNulo(pst, 30, idFabricante);
                    setIdOuNulo(pst, 31, mapaNcm.get(ncm));
                    setIdOuNulo(pst, 32, mapaCest.get(cest));
                    setIdOuNulo(pst, 33, idCst);
                    pst.setInt(34, st_ ? CFOP_ST : CFOP_PADRAO);
                    pst.setString(35, desativado ? "0" : "1");
                    pst.setString(36, origem);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[FsProdutoStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[FsProdutoStep] " + comSt + " produto(s) com substituicao tributaria (CFOP "
               + CFOP_ST + "), o resto com CFOP " + CFOP_PADRAO + ".");
        LOG.info("[FsProdutoStep] " + importados + " produto(s) com origem de mercadoria"
               + " diferente de 0 (nacional), lida do 1o digito do CST_ID.");
        // Sem isto, "categoria com 2 linhas e nenhum produto apontando" parece defeito do
        // step quando e' a cara da origem (contrato secao 4).
        LOG.info("[FsProdutoStep] FK que nao casou (o AjusteGeralStep manda para a linha 1 de"
               + " fabrica): categoria=" + semCategoria + " subcategoria=" + semSubcategoria
               + " unidade=" + semUnidade + " fabricante=" + semFabricante
               + " — de " + (ins + err) + " produto(s) gravado(s).");
        if (inativos > 0) {
            LOG.info("[FsProdutoStep] " + inativos + " produto(s) com PRODUTO_DESATIVADO ligado"
                   + " entraram como inativos.");
        }
        if (barrasDescartadas > 0) {
            LOG.info("[FsProdutoStep] " + barrasDescartadas + " codigo(s) de barras fora da faixa"
                   + " de 8 a 14 digitos ficaram de fora: e' numeracao interna da loja, nao GTIN.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * A data de cadastro com uma hora, como o script
     * ({@code concat(produto_cadastro, ' ', time(now()))}).
     *
     * <p>Sem data na origem o campo fica nulo em vez de virar hoje: um produto cadastrado
     * "hoje" por engano atrapalha relatório de curva e de giro.
     */
    private static String dataHoraCadastro(ResultSet rs) {
        String d = FsUtil.data(rs, "PRODUTO_CADASTRO");
        return d == null ? null : d + " 00:00:00";
    }

    /** A alíquota de ICMS da {@code ALIQUOTAS}, pelo {@code ALIQUOTAS_ID} do produto. */
    private static double aliquotaIcms(Map<String, Double> aliquotas, String id) {
        if (id == null || id.isEmpty()) return 0;
        Double v = aliquotas.get(id);
        return v == null ? 0 : v.doubleValue();
    }

    /**
     * A tabela {@code ALIQUOTAS} inteira — 13 linhas, cabe na memória.
     *
     * <p>Falhar aqui não derruba a migração: sem o mapa a alíquota fica zerada, e o
     * {@code GrupoTributacaoStep} ainda monta o grupo pelo CST.
     */
    private Map<String, Double> carregarAliquotas(MigracaoContext ctx) {
        Map<String, Double> m = new HashMap<String, Double>();
        Statement st = null; ResultSet rs = null;
        try {
            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery("SELECT ALIQUOTAS_ID, ALIQUOTA_VALOR FROM ALIQUOTAS");
            while (rs.next()) {
                String id = rs.getString(1);
                if (id == null || id.trim().isEmpty()) continue;
                m.put(id.trim(), Double.valueOf(rs.getDouble(2)));
            }
        } catch (SQLException e) {
            LOG.warning("[FsProdutoStep] nao consegui ler ALIQUOTAS: " + e.getMessage()
                      + " — trib_icmsaliqsaida fica zerada.");
        } finally { close(rs); close(st); }
        return m;
    }

    /**
     * O CSOSN do SIMPLES (tabela B), como o script: o valor da origem, com {@code 102} no
     * lugar do vazio e do nulo.
     *
     * <p>A base de referência tem {@code 102} (4.389), {@code 500} (1.583) e {@code 900} (1);
     * nenhum vazio. Código que não exista na tabela B cai no {@code 102}, para o produto não
     * nascer sem situação tributária.
     */
    static String csosnDoScript(String bruto, Map<String, Integer> csts) {
        String c = (bruto == null ? "" : bruto).trim();
        if (c.isEmpty()) return CSOSN_PADRAO;
        return csts.containsKey(c) ? c : CSOSN_PADRAO;
    }

    /**
     * O CST do regime NORMAL (tabela A), tirando a origem da mercadoria do {@code CST_ID}.
     *
     * <p>O {@code CST_ID} tem três dígitos e o primeiro é a <b>origem</b>: {@code '060'} é
     * origem 0 + CST 60, {@code '520'} é origem 5 + CST 20. Código que não exista na tabela A
     * cai no {@code 00}.
     */
    static String cstDoCstId(String bruto, Map<String, Integer> csts) {
        String c = (bruto == null ? "" : bruto).trim();
        if (c.length() > 2) c = c.substring(c.length() - 2);
        if (c.length() == 1) c = "0" + c;
        if (c.isEmpty()) return CST_PADRAO;
        return csts.containsKey(c) ? c : CST_PADRAO;
    }

    /**
     * A origem da mercadoria, que é o <b>primeiro dígito</b> do {@code CST_ID}.
     *
     * <p>Quem prova a leitura é a própria origem: a tabela {@code CST} do FACIL nomeia
     * {@code '000'} como "NACIONAL TRIBUTADA INTEGRALMENTE", {@code '100'} como "ESTRANGEIRA
     * - IMPORTACAO DIRETA TRIBUTADA INTEGRALMENTE" e {@code '500'} como "NACIONAL - CONTEUDO
     * DE IMPORTACAO INFERIOR OU IGUAL A 40%". É o código de origem da SEFAZ (0 a 8), e na
     * base de referência aparecem o 0 (5.644), 5 (179), 2 (130), 1 (9), 4 (4), 3 (4), 7 (2)
     * e 8 (1).
     *
     * <p><b>O script do setor não preenche esta coluna</b>, e o gabarito da migração entregue
     * a mostra sempre vazia. Mas deixá-la vazia faz os 329 produtos de origem estrangeira
     * saírem na NF-e como nacionais — erro fiscal com o dado disponível na origem. Fora da
     * faixa 0-8 devolve "0", que é o default do LC.
     */
    static String origemDoCstId(String bruto) {
        String c = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "");
        if (c.length() < 3) return "0";
        char o = c.charAt(0);
        return (o >= '0' && o <= '8') ? String.valueOf(o) : "0";
    }

    private static void setIdOuNulo(PreparedStatement pst, int pos, Integer id) throws SQLException {
        if (id == null) pst.setNull(pos, java.sql.Types.INTEGER);
        else pst.setInt(pos, id.intValue());
    }

    private static boolean ehSimples(MigracaoContext ctx) {
        String regime = ctx.getConfig().getRegimeTributario();
        return regime == null || regime.trim().isEmpty()
            || regime.trim().toUpperCase().startsWith("SIMPLES");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapa(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback produto");
    }
}

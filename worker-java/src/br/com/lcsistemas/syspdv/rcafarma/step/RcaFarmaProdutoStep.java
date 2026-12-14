package br.com.lcsistemas.syspdv.rcafarma.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.Map;

/**
 * RCA FARMA {@code dbo.Produto} -> {@code lc_sistemas.produto} (8.347 produtos).
 *
 * <h3>Tudo o que o produto precisa mora fora da tabela Produto</h3>
 * Preco, estoque, codigo de barras e tributacao estao em quatro tabelas separadas. Elas sao
 * carregadas em mapas ANTES do laco, e nao por JOIN, de proposito: um JOIN com uma tabela
 * que tenha duas linhas para o mesmo produto duplicaria o produto no destino sem avisar.
 * Hoje nao duplicaria — MEDIDO: 8.347 produtos, 8.347 linhas em {@code ProdutoPreco} e
 * 8.347 em {@code ProdutoImpostoEmpresa}, uma para cada — mas o cliente seguinte do RCA
 * pode ter duas empresas, e ai' duplicaria.
 *
 * <p>Pelo mesmo motivo <b>o id da empresa nao aparece aqui</b>. Esta base tem uma unica
 * empresa ({@code B2F40DF04B}, SUPERMERCADO LAC LTDA), e o script do setor fixava esse
 * codigo no WHERE. Fixar o id de UMA base num migrador que atende varias e' erro esperando
 * acontecer: os mapas pegam a primeira linha de cada produto e nao filtram empresa.
 *
 * <h3>Tributacao pelo REGIME do portal (CONTRATO §5)</h3>
 * O CST/CSOSN vem de {@code ProdutoImposto}, alcancado por {@code ProdutoImpostoEmpresa}.
 * MEDIDO: dos 3 impostos do catalogo so' 2 sao usados — {@code Cst40/Csosn102} (isento) em
 * 8.325 produtos e {@code Cst60/Csosn500} (ST) em 22, que sao exatamente os 22 com CEST.
 * SIMPLES le a tabela B (CSOSN), NORMAL le a tabela A (CST), e o valor e' o da origem.
 * <b>Contraintuitivo:</b> no regime normal o produto sai com CST <b>40</b>, nao 00 — a
 * origem diz isento, e forcar 00 faria a loja cobrar ICMS de mercadoria isenta.
 *
 * @see RcaUtil#ESTOQUE_MAX_PLAUSIVEL o teto do estoque e a medicao que o justifica
 * @see RcaUtil.DistribuidorCodigo de onde sai o {@code produto.codigo}
 */
public class RcaFarmaProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());
        Map<String, Integer> mapaCst = carregarCst(my, simples ? "B" : "A");

        Map<String, Integer> mapaCategoria    = mapa(ctx, RcaFarmaCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaSubcategoria = mapa(ctx, RcaFarmaSubcategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mapaUnidade      = mapa(ctx, RcaFarmaUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mapaNcm          = mapa(ctx, RcaFarmaNcmStep.CHAVE_MAPA);
        Map<String, Integer> mapaCest         = mapa(ctx, RcaFarmaCestStep.CHAVE_MAPA);

        Map<String, double[]> precos   = carregarPrecos(or, ctx);
        Map<String, Double>   estoques = carregarEstoque(or, ctx);
        Map<String, String>   eans     = carregarEans(or, ctx);
        Map<String, String[]> impostos = carregarImpostos(or, ctx);

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 1", "reset AI produto");

        RcaUtil.DistribuidorCodigo codigos = new RcaUtil.DistribuidorCodigo();
        reservarCodigosBalanca(or, codigos);

        int ins = 0, err = 0, inativos = 0, comSt = 0, semImposto = 0;
        int comEstoque = 0, estoqueDescartado = 0, semCst = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT idProduto, Descricao, idGrupo, idSubGrupo, "
                + "idProdutoUnidade, idProdutoNCM, idProdutoCEST, CodigoBalanca, "
                + "SolicitarPesoBalanca, Inativo, DataCadastro FROM "
                + RcaUtil.SCHEMA + ".Produto ORDER BY idProduto");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, codigo_barras, nome, descricao, "
                + "id_categoria, id_subcategoria, id_unidade, id_ncm, id_cest, id_cst, "
                + "id_cfop, id_empresa, pode_balanca, pode_lerpeso, datahora_cadastro, "
                + "datahora_alteracao, preco_compra, preco_custo, custo_medio, preco_venda, "
                + "estoque, origem_produto, ativo) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,NOW(),?,?,?,?,?,?,?)");

            while (rs.next()) {
                String id    = RcaUtil.txt(rs.getString("idProduto"));
                String nome  = RcaUtil.txt(rs.getString("Descricao"));
                if (id.isEmpty() || nome.isEmpty()) { contarIgnorados(ctx, 1); continue; }

                boolean inativo = rs.getBoolean("Inativo");
                if (inativo) inativos++;

                // Codigo: balanca quando houver e estiver livre, senao sequencial.
                long codBalanca = rs.getLong("CodigoBalanca");
                if (rs.wasNull()) codBalanca = 0;
                String codigo = codigos.para(codBalanca);

                String[] imp = impostos.get(id);
                if (imp == null) semImposto++;
                String cstCru   = imp != null ? imp[0] : "";
                String csosnCru = imp != null ? imp[1] : "";
                boolean st_ = RcaUtil.temSt(cstCru, csosnCru);
                if (st_) comSt++;
                Integer idCst = mapaCst.get(RcaUtil.codigoTributario(simples, cstCru, csosnCru));
                if (idCst == null) semCst++;

                // Estoque: so' o saldo plausivel entra; sentinela e negativo vao a zero.
                double saldo = 0;
                Double somado = estoques.get(id);
                if (somado != null) {
                    double v = somado.doubleValue();
                    if (v > 0 && v <= RcaUtil.ESTOQUE_MAX_PLAUSIVEL) { saldo = v; comEstoque++; }
                    else if (v > RcaUtil.ESTOQUE_MAX_PLAUSIVEL) { estoqueDescartado++; }
                }

                double[] p = precos.get(id);
                double precoVenda = p != null ? p[0] : 0;
                double precoCusto = p != null ? p[1] : 0;
                double precoCompra = p != null ? p[2] : 0;

                boolean balanca = rs.getBoolean("SolicitarPesoBalanca");
                Timestamp cadastro = rs.getTimestamp("DataCadastro");

                try {
                    pst.setString(1, fit(codigo, 50));
                    pst.setString(2, fit(eans.get(id), 15));
                    pst.setString(3, fit(nome, 250));
                    pst.setString(4, fit(nome, 250));
                    setIntOrNull(pst,  5, mapaCategoria.get(RcaUtil.txt(rs.getString("idGrupo"))));
                    setIntOrNull(pst,  6, mapaSubcategoria.get(RcaUtil.txt(rs.getString("idSubGrupo"))));
                    setIntOrNull(pst,  7, mapaUnidade.get(RcaUtil.txt(rs.getString("idProdutoUnidade"))));
                    setIntOrNull(pst,  8, mapaNcm.get(RcaUtil.txt(rs.getString("idProdutoNCM"))));
                    setIntOrNull(pst,  9, mapaCest.get(RcaUtil.txt(rs.getString("idProdutoCEST"))));
                    setIntOrNull(pst, 10, idCst);
                    pst.setInt(11, RcaUtil.cfop(st_));
                    pst.setInt(12, ID_EMPRESA);
                    pst.setString(13, balanca ? "S" : "N");
                    pst.setString(14, balanca ? "S" : "N");
                    if (cadastro != null) pst.setTimestamp(15, cadastro);
                    else pst.setNull(15, java.sql.Types.TIMESTAMP);
                    pst.setDouble(16, precoCompra);
                    pst.setDouble(17, precoCusto);
                    pst.setDouble(18, precoCusto);
                    pst.setDouble(19, precoVenda);
                    pst.setDouble(20, saldo);
                    pst.setString(21, "0");
                    pst.setString(22, inativo ? "0" : "1");
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "produto " + id + " (" + nome + ") -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.Produto: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[RcaFarmaProdutoStep] regime=" + (simples ? "SIMPLES" : "NORMAL")
            + " | " + ins + " produtos, " + inativos + " inativos, " + comSt + " com ST, "
            + codigos.getReaproveitados() + " com codigo de balanca ("
            + codigos.getDuplicados() + " perderam o codigo por ja' estar em uso), "
            + comEstoque + " com estoque migrado, " + estoqueDescartado
            + " com saldo acima do plausivel zerado.");
        if (semImposto > 0) {
            guardarAmostraErro(ctx, semImposto + " produto(s) sem linha em ProdutoImpostoEmpresa: "
                + "ficaram sem CST (o ajuste geral poe o padrao).");
        }
        if (semCst > 0) {
            guardarAmostraErro(ctx, "tabela cst " + (simples ? "B" : "A")
                + " do destino nao tinha o codigo da origem em " + semCst + " produto(s).");
        }
        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    // ---- carregadores (um mapa por tabela satelite; ver javadoc da classe) ----

    /**
     * Passa uma vez na Produto so' para reservar os codigos de balanca ANTES de distribuir
     * qualquer sequencial.
     *
     * <p>MEDIDO em 14/12/2026: o menor CodigoBalanca desta base e' 1 e o sequencial tambem
     * comeca em 1, entao sem esta passagem um produto sem balanca toma o numero primeiro e o
     * dono dele perde o codigo — 159 produtos perderam, contra os 51 realmente repetidos na
     * origem. Perder codigo de balanca quebra etiqueta ja' impressa.
     */
    private void reservarCodigosBalanca(Connection or, RcaUtil.DistribuidorCodigo codigos) {
        Statement st = null; ResultSet rs = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT CodigoBalanca FROM " + RcaUtil.SCHEMA
                + ".Produto WHERE CodigoBalanca > 0");
            while (rs.next()) codigos.reservar(rs.getLong(1));
        } catch (SQLException e) {
            // Sem a reserva a migracao ainda roda; so' perde mais codigo de balanca.
            LOG.warning("[" + getNome() + "] nao reservou codigos de balanca: " + e.getMessage());
        } finally {
            close(rs); close(st);
        }
    }

    /** Primeira linha de preco de cada produto. Sem filtro de empresa, de proposito. */
    private Map<String, double[]> carregarPrecos(Connection or, MigracaoContext ctx) {
        Map<String, double[]> mapa = new HashMap<String, double[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT idProduto, PrecoVenda, PrecoCusto, PrecoCompra FROM "
                + RcaUtil.SCHEMA + ".ProdutoPreco ORDER BY idProdutoPreco");
            while (rs.next()) {
                String id = RcaUtil.txt(rs.getString(1));
                if (id.isEmpty() || mapa.containsKey(id)) continue;
                mapa.put(id, new double[] { rs.getDouble(2), rs.getDouble(3), rs.getDouble(4) });
            }
        } catch (SQLException e) {
            guardarAmostraErro(ctx, "lendo ProdutoPreco: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** Saldo somado do razao {@code ProdutoQtd} (1,2 milhao de lancamentos). */
    private Map<String, Double> carregarEstoque(Connection or, MigracaoContext ctx) {
        Map<String, Double> mapa = new HashMap<String, Double>();
        Statement st = null; ResultSet rs = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT idProduto, SUM(Qtd) AS SALDO FROM "
                + RcaUtil.SCHEMA + ".ProdutoQtd GROUP BY idProduto");
            while (rs.next()) {
                String id = RcaUtil.txt(rs.getString(1));
                if (!id.isEmpty()) mapa.put(id, Double.valueOf(rs.getDouble(2)));
            }
        } catch (SQLException e) {
            guardarAmostraErro(ctx, "lendo ProdutoQtd: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /**
     * Primeiro codigo de barras ATIVO de cada produto.
     *
     * <p><b>O filtro {@code Inativo = 0} nao e' enfeite.</b> MEDIDO: nas 10.021 linhas ha'
     * 23 EANs que aparecem em produtos diferentes — o que faria dois produtos sairem com o
     * mesmo codigo de barras no LC. Com o filtro, esse numero cai para <b>zero</b>: em todo
     * par repetido, pelo menos um dos lados esta' inativo.
     */
    private Map<String, String> carregarEans(Connection or, MigracaoContext ctx) {
        Map<String, String> mapa = new HashMap<String, String>();
        Statement st = null; ResultSet rs = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT idProduto, EAN FROM " + RcaUtil.SCHEMA
                + ".ProdutoEan WHERE Inativo = 0 ORDER BY idProdutoEan");
            while (rs.next()) {
                String id  = RcaUtil.txt(rs.getString(1));
                String ean = RcaUtil.txt(rs.getString(2));
                if (id.isEmpty() || ean.isEmpty() || mapa.containsKey(id)) continue;
                mapa.put(id, ean);
            }
        } catch (SQLException e) {
            guardarAmostraErro(ctx, "lendo ProdutoEan: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    /** {@code idProduto -> [CST cru, CSOSN cru]}, via ProdutoImpostoEmpresa. */
    private Map<String, String[]> carregarImpostos(Connection or, MigracaoContext ctx) {
        Map<String, String[]> mapa = new HashMap<String, String[]>();
        Statement st = null; ResultSet rs = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT e.idProduto, i.ICMS_Csticms, i.ICMS_Csosnicms FROM "
                + RcaUtil.SCHEMA + ".ProdutoImpostoEmpresa e INNER JOIN " + RcaUtil.SCHEMA
                + ".ProdutoImposto i ON i.idImposto = e.idImposto ORDER BY e.idProdutoImpostoEmpresa");
            while (rs.next()) {
                String id = RcaUtil.txt(rs.getString(1));
                if (id.isEmpty() || mapa.containsKey(id)) continue;
                mapa.put(id, new String[] { RcaUtil.txt(rs.getString(2)), RcaUtil.txt(rs.getString(3)) });
            }
        } catch (SQLException e) {
            guardarAmostraErro(ctx, "lendo ProdutoImpostoEmpresa: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    private Map<String, Integer> carregarCst(Connection my, String tabela) {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, codigotributario, tabela FROM lc_sistemas.cst ORDER BY id");
            while (rs.next()) {
                if (!tabela.equalsIgnoreCase(RcaUtil.txt(rs.getString(3)))) continue;
                String cod = RcaUtil.txt(rs.getString(2));
                if (!cod.isEmpty() && !mapa.containsKey(cod)) mapa.put(cod, Integer.valueOf(rs.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[RcaFarmaProdutoStep] lendo cst: " + e.getMessage());
        } finally { close(rs); close(st); }
        return mapa;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapa(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    private static void setIntOrNull(PreparedStatement pst, int pos, Integer v) throws SQLException {
        if (v == null) pst.setNull(pos, java.sql.Types.INTEGER);
        else pst.setInt(pos, v.intValue());
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto", "rollback RcaFarmaProdutoStep");
    }
}

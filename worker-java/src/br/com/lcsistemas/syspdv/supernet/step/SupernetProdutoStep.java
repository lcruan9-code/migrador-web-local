package br.com.lcsistemas.syspdv.supernet.step;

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
 * SUPERNET ({@code supernet_produtos}) &rarr; {@code lc_sistemas.produto}.
 *
 * <p>As FKs vêm dos mapas montados pelos steps anteriores (unidade, categoria, ncm, cest,
 * fabricante, fornecedor, cst). O de-para fiscal — que nesta origem é um valor fixo por regime,
 * porque não há tributação gravada — está em {@link SupernetTributacao}.
 *
 * <h3>Coisas desta origem que não se adivinham pelo nome da coluna</h3>
 *
 * <p><b>{@code sr_deleted = 'T'} é produto apagado.</b> O script do setor <b>não</b> usa esse
 * filtro no produto (só no financeiro) e por isso levava os apagados junto. Medido: 45 dos 6.314.
 * Aqui eles ficam de fora — produto que o lojista apagou não volta à vida no sistema novo.
 *
 * <p><b>{@code ativo} não serve de filtro.</b> A coluna existe, mas o conteúdo é lixo: 6.300
 * vazios e 14 linhas espalhadas em '0', 'D', '2', '6', 'M', 'C', '7', 'N', ',' e '3' — sem tabela
 * de domínio e sem padrão. Quem diz o que está vivo é o {@code sr_deleted}. Todos entram ativos.
 *
 * <p><b>Não há preço de custo.</b> Medido nos 6.269 vivos: {@code precovndi} &gt; 0 em 6.256,
 * {@code precovndii} &gt; 0 em 18, e {@code precocusto}, {@code preconota}, {@code comissao},
 * {@code descmax} e {@code pesoliq} em <b>zero nos 6.269</b>. O LC recebe o que existe; margem e
 * custo o cliente preenche depois. As colunas continuam mapeadas para o próximo cliente.
 *
 * <p><b>O estoque é quase todo negativo e isso não se conserta aqui.</b> {@code saldo} soma
 * −565.075,28, com 5.927 produtos negativos, 340 zerados e 47 positivos — a loja nunca fechou
 * estoque. O negativo vai para o LC como está e quem zera é o {@code AjusteGeralStep}, no fim,
 * para todos os sistemas (contrato §5). Zerar aqui esconderia o tamanho do problema do operador.
 *
 * <p><b>{@code saldofil} não é a fonte.</b> Existe uma {@code supernet_saldofil} com 5.999 linhas
 * e saldo por filial (só a filial '01'), somando −540.214,32 — 24.860,96 a menos que o produto. As
 * duas discordam e nada no banco diz qual está certa; o script do setor usa {@code produtos.saldo},
 * que ainda por cima cobre os 6.314 produtos e não 5.999. Fica o {@code produtos.saldo}.
 *
 * <p><b>O código de barras cabe.</b> {@code codbarra} é varchar(14) na origem e
 * {@code codigo_barras} é varchar(15) no LC: nada é cortado. Distribuição medida: 5.938 com 13
 * dígitos (EAN-13), 159 com 12, 97 com 8, 105 vazios e 15 com 1 a 7 dígitos, que são códigos
 * internos de balança/PDV e vão do mesmo jeito.
 */
public class SupernetProdutoStep extends StepBase {

    @Override public String getNome() { return "ProdutoStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.produto");
        execIgnore(my, "ALTER TABLE lc_sistemas.produto AUTO_INCREMENT = 100000", "reset AI produto");

        boolean simples = "SIMPLES".equalsIgnoreCase(ctx.getConfig().getRegimeTributario());

        Map<String, Integer> mUnidade    = SnUtil.mapa(ctx, SupernetUnidadeStep.CHAVE_MAPA);
        Map<String, Integer> mCategoria  = SnUtil.mapa(ctx, SupernetCategoriaStep.CHAVE_MAPA);
        Map<String, Integer> mNcm        = SnUtil.mapa(ctx, SupernetNcmStep.CHAVE_MAPA);
        Map<String, Integer> mCest       = SnUtil.mapa(ctx, SupernetCestStep.CHAVE_MAPA);
        Map<String, Integer> mFabricante = SnUtil.mapa(ctx, SupernetFabricanteStep.CHAVE_MAPA);
        Map<String, Integer> mFornecedor = SnUtil.mapa(ctx, SupernetFornecedorStep.CHAVE_MAPA);
        Map<String, Integer> mCstA       = SnUtil.mapa(ctx, SupernetCstCfopStep.CHAVE_A);
        Map<String, Integer> mCstB       = SnUtil.mapa(ctx, SupernetCstCfopStep.CHAVE_B);

        Integer idCst = SupernetTributacao.resolverCst(simples, mCstA, mCstB);
        Object cfopOk = ctx.get(SupernetCstCfopStep.CHAVE_CFOP);
        Integer idCfop = Boolean.FALSE.equals(cfopOk)
            ? null : Integer.valueOf(SupernetTributacao.cfop());

        LOG.info("[SupernetProdutoStep] regime do portal=" + (simples ? "SIMPLES" : "NORMAL")
            + " -> cst codigo=" + (simples ? SupernetTributacao.CODIGO_SIMPLES
                                           : SupernetTributacao.CODIGO_NORMAL)
            + " id=" + idCst + " cfop=" + idCfop);
        if (idCst == null) {
            LOG.warning("[SupernetProdutoStep] o codigo de CST do regime nao existe em"
                + " lc_sistemas.cst — os produtos saem SEM tributacao.");
        }

        int ins = 0, ign = 0, err = 0, comNcm = 0, comCest = 0, negativos = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, nome, nomred, codbarra, referenc, localiz, und, grupo, marca, "
                + "fornec1, ncm, cest, saldo, estmin, precovndi, precovndii, preconota, "
                + "precocusto, comissao, descmax, ipi, pesoliq, pesobru, balanca, icmsv, "
                + "ppis, pcofins, cadastro "
                + "FROM supernet_produtos WHERE " + SnUtil.VIVO
                + " AND length(trim(COALESCE(nome, ''))) >= 1 ORDER BY codigo");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.produto(codigo, nome, descricao, codigo_barras, "
                + "referencia, local, estoque, estoque_minimo, preco_venda, preco_venda2, "
                + "preco_compra, preco_custo, comissao, desconto_max, trib_ipialiqsaida, "
                + "peso_liquido, peso_bruto, pode_balanca, trib_icmsaliqsaida, "
                + "trib_pisaliqsaida, trib_cofinsaliqsaida, trib_genero, datahora_cadastro, "
                + "id_unidade, id_categoria, id_ncm, id_cest, id_fabricante, id_fornecedor, "
                + "id_cst, id_cfop, id_empresa, ativo) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,"
                + ID_EMPRESA + ",'1')");

            while (rs.next()) {
                String codigo = SnUtil.s(rs.getString("codigo"));
                String nome   = SnUtil.s(rs.getString("nome"));
                if (nome.isEmpty()) { ign++; continue; }

                String ncm  = SnUtil.digitos(rs.getString("ncm"));
                String cest = SnUtil.digitos(rs.getString("cest"));
                Integer idNcm  = SnUtil.codigoUtil(ncm, 8)  ? mNcm.get(ncm)   : null;
                Integer idCest = SnUtil.codigoUtil(cest, 7) ? mCest.get(cest) : null;
                if (idNcm  != null) comNcm++;
                if (idCest != null) comCest++;

                // trib_genero é o capítulo do NCM (2 primeiros dígitos). Sem NCM de verdade não
                // há capítulo: deixar vazio é melhor que gravar "00", que é um capítulo que não
                // existe na TIPI.
                String genero = idNcm != null ? ncm.substring(0, 2) : "";

                double estoque = SnUtil.clamp(numBR(rs, "saldo"));
                if (estoque < 0) negativos++;

                String cadastro = SnUtil.soData(rs.getString("cadastro"));

                try {
                    pst.setString(1,  fit(codigo, 50));
                    pst.setString(2,  fit(nome, 250));
                    pst.setString(3,  fit(rs.getString("nomred"), 250));
                    pst.setString(4,  fit(SnUtil.s(rs.getString("codbarra")), 15));
                    pst.setString(5,  fit(rs.getString("referenc"), 50));
                    pst.setString(6,  fit(rs.getString("localiz"), 80));
                    pst.setDouble(7,  estoque);
                    pst.setDouble(8,  SnUtil.clamp(numBR(rs, "estmin")));
                    pst.setDouble(9,  SnUtil.clamp(numBR(rs, "precovndi")));
                    pst.setDouble(10, SnUtil.clamp(numBR(rs, "precovndii")));
                    pst.setDouble(11, SnUtil.clamp(numBR(rs, "preconota")));
                    pst.setDouble(12, SnUtil.clamp(numBR(rs, "precocusto")));
                    pst.setDouble(13, SnUtil.clamp(numBR(rs, "comissao")));
                    pst.setDouble(14, SnUtil.clamp(numBR(rs, "descmax")));
                    pst.setDouble(15, SnUtil.clamp(numBR(rs, "ipi")));
                    pst.setDouble(16, SnUtil.clamp(numBR(rs, "pesoliq")));
                    pst.setDouble(17, SnUtil.clamp(numBR(rs, "pesobru")));
                    pst.setString(18, podeBalanca(rs.getString("balanca")));
                    pst.setDouble(19, SnUtil.clamp(numBR(rs, "icmsv")));
                    pst.setDouble(20, SnUtil.clamp(numBR(rs, "ppis")));
                    pst.setDouble(21, SnUtil.clamp(numBR(rs, "pcofins")));
                    pst.setString(22, genero);
                    pst.setString(23, cadastro == null ? null : cadastro + " 00:00:00");
                    SnUtil.setIntOrNull(pst, 24, mUnidade.get(
                        SupernetUnidadeStep.normalizar(rs.getString("und"))));
                    SnUtil.setIntOrNull(pst, 25, mCategoria.get(SnUtil.chave(rs.getString("grupo"))));
                    SnUtil.setIntOrNull(pst, 26, idNcm);
                    SnUtil.setIntOrNull(pst, 27, idCest);
                    SnUtil.setIntOrNull(pst, 28, mFabricante.get(
                        SnUtil.s(rs.getString("marca")).toUpperCase()));
                    SnUtil.setIntOrNull(pst, 29, mFornecedor.get(SnUtil.chave(rs.getString("fornec1"))));
                    SnUtil.setIntOrNull(pst, 30, idCst);
                    SnUtil.setIntOrNull(pst, 31, idCfop);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SupernetProdutoStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "produto codigo=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo supernet_produtos: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SupernetProdutoStep] inseridos=" + ins + " ignorados=" + ign + " erros=" + err
            + "; com NCM=" + comNcm + " com CEST=" + comCest
            + "; estoque negativo na origem=" + negativos
            + " (zerado depois pelo AjusteGeralStep)");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * {@code pode_balanca} do LC.
     *
     * <p>Regra do script do setor: qualquer coisa preenchida em {@code balanca} liga a balança.
     * Nesta base é 1 produto em 6.269 — os outros estão vazios (5.349) ou nulos (920).
     */
    static String podeBalanca(String balanca) {
        return SnUtil.s(balanca).isEmpty() ? "N" : "S";
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.produto",
            "rollback SupernetProdutoStep");
    }
}

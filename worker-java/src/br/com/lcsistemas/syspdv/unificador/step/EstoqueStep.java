package br.com.lcsistemas.syspdv.unificador.step;

import br.com.lcsistemas.syspdv.unificador.dedup.AgregadorEstoque;
import br.com.lcsistemas.syspdv.unificador.dedup.SaldoOrigem;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Step 7 — o estoque da filial vira o trio {@code ajusteestoque} →
 * {@code estoque} → {@code estoquesaldo} na empresa e no local de destino.
 *
 * Duas coisas não podem falhar aqui:
 *
 * <ol>
 *   <li><b>Somar antes de gravar.</b> Dois produtos da filial podem ter casado no
 *       mesmo produto da matriz; sem o {@code SUM} um saldo sobrescreve o outro e a
 *       diferença some sem erro nenhum.</li>
 *   <li><b>Não tocar em {@code produto.estoque} da matriz.</b> Aquele campo é a
 *       visão da empresa 1. A separação por empresa vive em {@code estoquesaldo},
 *       pela combinação {@code id_empresa} + {@code id_localestoque} — e o
 *       {@code id_localestoque} vem da alocação confirmada, NUNCA do número da
 *       empresa (no caso validado o local da empresa 2 era o 3).</li>
 * </ol>
 *
 * Saldo negativo ou zerado e produto que não seja {@code tipo_produto = 'PRODUTO'}
 * ficam de fora.
 */
public class EstoqueStep extends StepUnificacaoBase {

    /** Agregado da filial, tabela de apoio desta rodada. */
    static final String SALDO_AGREGADO = "mig_saldo_filial";

    @Override public String nome() { return "Estoque"; }

    @Override
    public void executar(UnificadorContexto ctx) throws Exception {
        if (!ctx.quer("ESTOQUE")) {
            ctx.contagem(nome()).detalhe("fora do escopo escolhido");
            return;
        }
        // Sem produto no escopo o de-para fica sem destino e o SELECT abaixo
        // devolveria zero linhas — estoque sumindo em silêncio. Melhor falhar.
        exigir(ctx.quer("PRODUTO"),
               "Estoque foi escolhido sem Produto. O saldo da filial precisa dos "
             + "produtos migrados para saber onde entrar.");

        // A filial pode simplesmente não ter estoque: uma saída de migração leva só o
        // que aquela migração entregou, e há migração que não migra estoque. Sem a
        // tabela na origem não há o que trazer — e isso não pode derrubar a carga.
        if (!temTabela(ctx, ctx.getSchemaFilial(), "estoquesaldo")) {
            ctx.contagem(nome()).detalhe("a filial nao tem estoquesaldo — nada a trazer");
            ctx.log("[Estoque] A filial nao tem a tabela estoquesaldo: esta carga nao traz estoque.");
            return;
        }

        // Este step monta os INSERT/COUNT na mão (não passa pelo montarCopia), então
        // pede as tabelas aqui: numa matriz que é saída de migração elas podem não
        // existir — a loja principal pode ter vindo sem estoque e a segunda com.
        for (String t : new String[]{ "estoquesaldo", "estoque", "ajusteestoque" }) {
            garantirTabelaNoDestino(ctx, t);
        }

        // Retrato do estoque da matriz ANTES — a conferência exige que ele saia intacto.
        long       matrizAntesQtdLinhas = umNumero(ctx, contaSaldoMatriz(ctx));
        BigDecimal matrizAntesTotal     = umValor(ctx,  somaSaldoMatriz(ctx));
        BigDecimal produtoEstoqueAntes  = umValor(ctx,
                "SELECT IFNULL(SUM(estoque),0) FROM " + tabela(ctx.getSchemaMatriz(), "produto"));

        exigirIgual(0, umNumero(ctx,
                "SELECT COUNT(*) FROM " + tabela(ctx.getSchemaMatriz(), "estoquesaldo")
              + " WHERE id_empresa = " + ctx.getIdEmpresaDestino()
              + "   AND id_localestoque = " + ctx.getIdLocalEstoque()),
                "a empresa/local de destino ja tem saldo de estoque gravado");

        List<SaldoOrigem> saldos = lerSaldos(ctx);
        Map<Integer, BigDecimal> agregado = AgregadorEstoque.agregar(saldos);
        BigDecimal totalEsperado = AgregadorEstoque.total(agregado);

        gravarAgregado(ctx, agregado);

        long linhas = gravarTrio(ctx);

        // Conferência do próprio step: origem, ajuste, estoque e saldo com a mesma
        // contagem e o mesmo total, e a matriz sem um único número mexido.
        exigirIgual(agregado.size(), linhas, "linhas gravadas em estoquesaldo");
        exigirIgual(agregado.size(), umNumero(ctx, contaDestino(ctx, "ajusteestoque")),
                "linhas gravadas em ajusteestoque");
        exigirIgual(agregado.size(), umNumero(ctx, contaDestino(ctx, "estoque")),
                "linhas gravadas em estoque");

        exigirValorIgual(totalEsperado, umValor(ctx,
                "SELECT IFNULL(SUM(quantidade),0) FROM " + tabela(ctx.getSchemaMatriz(), "estoquesaldo")
              + " WHERE id_empresa = " + ctx.getIdEmpresaDestino()
              + "   AND id_localestoque = " + ctx.getIdLocalEstoque()),
                "total de estoquesaldo da filial");
        exigirValorIgual(totalEsperado, umValor(ctx,
                "SELECT IFNULL(SUM(quantidade),0) FROM " + tabela(ctx.getSchemaMatriz(), "estoque")
              + " WHERE id_empresa = " + ctx.getIdEmpresaDestino()
              + "   AND id_localestoque = " + ctx.getIdLocalEstoque()),
                "total de estoque da filial");

        exigirIgual(matrizAntesQtdLinhas, umNumero(ctx, contaSaldoMatriz(ctx)),
                "o estoque da matriz mudou de tamanho");
        exigirValorIgual(matrizAntesTotal, umValor(ctx, somaSaldoMatriz(ctx)),
                "o total de estoque da matriz mudou");
        exigirValorIgual(produtoEstoqueAntes, umValor(ctx,
                "SELECT IFNULL(SUM(estoque),0) FROM " + tabela(ctx.getSchemaMatriz(), "produto")),
                "produto.estoque da matriz foi alterado");

        long comSaldo = 0;
        for (SaldoOrigem s : saldos) if (s.getQuantidade() > 0) comSaldo++;
        long agrupados = comSaldo - agregado.size();
        ContagemStep c = ctx.contagem(nome());
        c.inseridos(linhas);
        c.detalhe(linhas + " saldo(s) na empresa " + ctx.getIdEmpresaDestino()
                + ", local " + ctx.getIdLocalEstoque()
                + (agrupados > 0 ? " (" + agrupados + " somado(s) em outro produto)" : ""));
        ctx.log("[Estoque] " + linhas + " saldo(s) gravado(s) na empresa "
                + ctx.getIdEmpresaDestino() + ", local " + ctx.getIdLocalEstoque()
                + "; total " + totalEsperado.toPlainString()
                + (agrupados > 0 ? "; " + agrupados + " produto(s) da filial somado(s) em outro." : "."));
    }

    // ── Leitura ─────────────────────────────────────────────────────────────

    /**
     * Saldo da filial, produto a produto, já com o destino resolvido.
     *
     * A fonte é {@code estoquesaldo} da filial, como no script validado — NÃO
     * {@code produto.estoque}. Os dois divergem: {@code produto.estoque} é um campo
     * agregado, com um número só por produto, enquanto {@code estoquesaldo} guarda a
     * verdade por {@code id_localestoque}. Numa filial com mais de um local, ler o
     * campo agregado traria um total que não corresponde a nenhum local.
     *
     * Uma linha por (produto, local): quem soma é o {@link AgregadorEstoque}, que já
     * precisa somar de qualquer forma quando dois produtos da filial casam no mesmo
     * produto da matriz.
     */
    private static List<SaldoOrigem> lerSaldos(UnificadorContexto ctx) throws SQLException {
        List<SaldoOrigem> saldos = new ArrayList<SaldoOrigem>();
        String sql = "SELECT es.id_produto, x.id_destino, es.quantidade "
                   + "FROM " + tabela(ctx.getSchemaFilial(), "estoquesaldo") + " es "
                   + "JOIN " + tabela(ctx.getSchemaFilial(), "produto") + " e "
                   + "  ON e.id = es.id_produto "
                   + "JOIN " + tabela(ctx.getSchemaMatriz(), Mapas.MAP_PRODUTO) + " x "
                   + "  ON x.schema_origem = '" + ctx.getSchemaFilial() + "' AND x.id_origem = es.id_produto "
                   + "WHERE es.quantidade > 0 AND UPPER(TRIM(e.tipo_produto)) = 'PRODUTO' "
                   + "  AND x.id_destino IS NOT NULL "
                   + "ORDER BY es.id_produto";
        try (Statement st = ctx.getConn().createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                saldos.add(new SaldoOrigem(rs.getInt(1), rs.getInt(2), rs.getDouble(3)));
            }
        }
        return saldos;
    }

    // ── Gravação ────────────────────────────────────────────────────────────

    private static void gravarAgregado(UnificadorContexto ctx, Map<Integer, BigDecimal> agregado)
            throws SQLException {
        // TEMPORARY de propósito: no MySQL o CREATE/DROP de tabela normal faz commit
        // implícito e arrebentaria a transação do step. A temporária vive na conexão,
        // some sozinha e não aparece no dump entregue ao cliente.
        try (Statement st = ctx.getConn().createStatement()) {
            st.execute("DROP TEMPORARY TABLE IF EXISTS " + tabela(ctx.getSchemaMatriz(), SALDO_AGREGADO));
            st.execute("CREATE TEMPORARY TABLE " + tabela(ctx.getSchemaMatriz(), SALDO_AGREGADO) + " ("
                    + " id_produto INT NOT NULL PRIMARY KEY,"
                    + " quantidade DOUBLE(12,4) NOT NULL"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=latin1");
        }
        String sql = "INSERT INTO " + tabela(ctx.getSchemaMatriz(), SALDO_AGREGADO)
                   + " (id_produto, quantidade) VALUES (?,?)";
        try (PreparedStatement ps = ctx.getConn().prepareStatement(sql)) {
            int naFila = 0;
            for (Map.Entry<Integer, BigDecimal> e : agregado.entrySet()) {
                ps.setInt(1, e.getKey().intValue());
                ps.setBigDecimal(2, e.getValue());
                ps.addBatch();
                if (++naFila % 1000 == 0) ps.executeBatch();
            }
            ps.executeBatch();
        }
    }

    /**
     * Grava o trio na mesma forma do LC: ajuste de estoque por correção de
     * divergência (entrada), movimento de tipo AE amarrado ao ajuste pelo
     * {@code id_controle}, e o saldo final.
     */
    private static long gravarTrio(UnificadorContexto ctx) throws SQLException {
        String empresa = String.valueOf(ctx.getIdEmpresaDestino());
        String local   = String.valueOf(ctx.getIdLocalEstoque());
        String natop   = String.valueOf(UnificadorContexto.ID_NATOP_AJUSTE_ENTRADA);
        String usuario = String.valueOf(UnificadorContexto.ID_USUARIO_PADRAO);
        String origem  = tabela(ctx.getSchemaMatriz(), SALDO_AGREGADO);

        executar(ctx,
                "INSERT INTO " + tabela(ctx.getSchemaMatriz(), "ajusteestoque")
              + " (id_empresa, id_localestoque, id_naturezaoperacao, id_usuario, id_produto,"
              + "  id_lote, estoque_desejado, estoque_antigo, diferenca, data_hora, obs, status) "
              + "SELECT " + empresa + ", " + local + ", " + natop + ", " + usuario + ", s.id_produto,"
              + " 0, s.quantidade, 0.0000, s.quantidade, NOW(), 'UNIFICACAO DE EMPRESAS', 'AEC' "
              + "FROM " + origem + " s");

        executar(ctx,
                "INSERT INTO " + tabela(ctx.getSchemaMatriz(), "estoque")
              + " (id_empresa, id_localestoque, id_naturezaoperacao, id_controle, id_produto,"
              + "  id_lote, quantidade, data_hora, operacao, tipo, descricao_tipo, descricao) "
              + "SELECT a.id_empresa, a.id_localestoque, a.id_naturezaoperacao, a.id, a.id_produto,"
              + " 0, a.diferenca, a.data_hora, 'E', 'AE',"
              + " 'AJUSTE DE ESTOQUE RAPIDO', 'UNIFICACAO DE EMPRESAS' "
              + "FROM " + tabela(ctx.getSchemaMatriz(), "ajusteestoque") + " a "
              + "WHERE a.id_empresa = " + empresa + " AND a.id_localestoque = " + local
              + "  AND a.obs = 'UNIFICACAO DE EMPRESAS'");

        return executar(ctx,
                "INSERT INTO " + tabela(ctx.getSchemaMatriz(), "estoquesaldo")
              + " (id_empresa, id_produto, id_localestoque, quantidade, datahora_alteracao) "
              + "SELECT " + empresa + ", s.id_produto, " + local + ", s.quantidade, NOW() "
              + "FROM " + origem + " s");
    }

    // ── Conferência ─────────────────────────────────────────────────────────

    private static String contaDestino(UnificadorContexto ctx, String tab) {
        return "SELECT COUNT(*) FROM " + tabela(ctx.getSchemaMatriz(), tab)
             + " WHERE id_empresa = " + ctx.getIdEmpresaDestino()
             + "   AND id_localestoque = " + ctx.getIdLocalEstoque();
    }

    /** O estoque da matriz é tudo que NÃO está na empresa de destino desta filial. */
    private static String contaSaldoMatriz(UnificadorContexto ctx) {
        return "SELECT COUNT(*) FROM " + tabela(ctx.getSchemaMatriz(), "estoquesaldo")
             + " WHERE id_empresa <> " + ctx.getIdEmpresaDestino();
    }

    private static String somaSaldoMatriz(UnificadorContexto ctx) {
        return "SELECT IFNULL(SUM(quantidade),0) FROM " + tabela(ctx.getSchemaMatriz(), "estoquesaldo")
             + " WHERE id_empresa <> " + ctx.getIdEmpresaDestino();
    }
}

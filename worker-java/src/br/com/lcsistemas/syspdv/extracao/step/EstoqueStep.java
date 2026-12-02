package br.com.lcsistemas.syspdv.extracao.step;

import br.com.lcsistemas.syspdv.extracao.ExtracaoContexto;
import br.com.lcsistemas.syspdv.extracao.ResumoEstoque;

import java.math.BigDecimal;

/**
 * Reconstrói o trio {@code ajusteestoque} → {@code estoque} → {@code estoquesaldo}
 * a partir do saldo que já existe no banco.
 *
 * <h3>A estrutura de locais é PRESERVADA</h3>
 * Se a empresa 1 tem os locais 1, 2 e 3, ela continua com os locais 1, 2 e 3 — cada
 * saldo fica exatamente onde estava. Nada é somado e nada é renumerado.
 *
 * Isso é diferente do unificador, que aloca um local de destino para a filial que
 * chega. Aqui não há origem e destino: é o mesmo banco sendo saneado, e mudar a
 * lotação do estoque inventaria uma reorganização que ninguém pediu — o operador
 * confere o estoque por loja, e um saldo que trocou de local vira divergência.
 *
 * <h3>Por que reconstruir, se o saldo já está lá</h3>
 * O LC monta a posição de estoque a partir do movimento. Um banco que chega com
 * {@code estoquesaldo} preenchido mas sem o {@code ajusteestoque}/{@code estoque}
 * que o justifique mostra saldo na consulta e nada no histórico — e some no primeiro
 * recálculo. O trio é regravado para que o saldo tenha lastro.
 *
 * <h3>{@code produto.estoque}</h3>
 * É um número só por produto, e o LC o lê como o estoque da empresa 1. Recebe o
 * saldo do <b>local 1 da empresa 1</b>, como no script manual. Produto sem saldo
 * ali fica zerado — não é "perda": a verdade por empresa e local vive em
 * {@code estoquesaldo}.
 */
public class EstoqueStep extends StepExtracaoBase implements ExtracaoStep {

    /** Natureza "ajuste por correção de divergência (entrada)". */
    private static final int ID_NATOP_AJUSTE = 13;
    private static final int ID_USUARIO      = 1;

    /** Onde o LC lê o estoque exibido em produto: empresa 1, local 1. */
    private static final int EMPRESA_DO_CAMPO_ESTOQUE = 1;
    private static final int LOCAL_DO_CAMPO_ESTOQUE   = 1;

    private static final String TMP = "mig_tmp_saldo";

    private final ResumoEstoque resumo;

    public EstoqueStep(ResumoEstoque resumo) {
        this.resumo = (resumo == null) ? new ResumoEstoque() : resumo;
    }

    @Override public String nome() { return "Estoque"; }

    @Override public void executar(ExtracaoContexto ctx) throws Exception {
        String schema = ctx.getSchema();
        String carimbo = carimbo();

        // 1. Congela o saldo de partida numa temporária. TEMPORARY de propósito: no
        //    MySQL o CREATE/DROP de tabela normal dá commit implícito e arrebentaria
        //    a transação do step. A temporária vive na conexão e some sozinha.
        executar(ctx, "DROP TEMPORARY TABLE IF EXISTS " + tabela(schema, TMP));
        executar(ctx,
                "CREATE TEMPORARY TABLE " + tabela(schema, TMP) + " ("
              + "  id_empresa INT NOT NULL,"
              + "  id_localestoque INT NOT NULL,"
              + "  id_produto INT NOT NULL,"
              + "  quantidade DECIMAL(18,4) NOT NULL,"
              + "  PRIMARY KEY (id_empresa, id_localestoque, id_produto)"
              + ") ENGINE=InnoDB");

        // Só saldo positivo de item que é PRODUTO. Negativo não vira ajuste de
        // entrada — entraria como se fosse mercadoria em casa.
        long linhas = executar(ctx,
                "INSERT INTO " + tabela(schema, TMP)
              + " (id_empresa, id_localestoque, id_produto, quantidade) "
              + "SELECT es.id_empresa, es.id_localestoque, es.id_produto, SUM(es.quantidade) "
              + "FROM " + tabela(schema, "estoquesaldo") + " es "
              + "JOIN " + tabela(schema, "produto") + " p ON p.id = es.id_produto "
              + "WHERE es.quantidade > 0 AND UPPER(TRIM(p.tipo_produto)) = 'PRODUTO' "
              + "GROUP BY es.id_empresa, es.id_localestoque, es.id_produto");

        BigDecimal totalPartida = umValor(ctx,
                "SELECT IFNULL(SUM(quantidade),0) FROM " + tabela(schema, TMP));

        // 2. Limpa o trio e regrava a partir do congelado, PRESERVANDO empresa e local.
        executar(ctx, "DELETE FROM " + tabela(schema, "ajusteestoque"));
        executar(ctx, "DELETE FROM " + tabela(schema, "estoque"));
        executar(ctx, "DELETE FROM " + tabela(schema, "estoquesaldo"));

        executar(ctx,
                "INSERT INTO " + tabela(schema, "ajusteestoque")
              + " (id_empresa, id_localestoque, id_naturezaoperacao, id_usuario, id_produto,"
              + "  id_lote, estoque_desejado, estoque_antigo, diferenca, data_hora, obs, status) "
              + "SELECT t.id_empresa, t.id_localestoque, " + ID_NATOP_AJUSTE + ", " + ID_USUARIO + ", t.id_produto,"
              + " 0, t.quantidade, 0.0000, t.quantidade, NOW(), '" + carimbo + "', 'AEC' "
              + "FROM " + tabela(schema, TMP) + " t");

        // id_controle aponta para o ajuste que originou o movimento.
        executar(ctx,
                "INSERT INTO " + tabela(schema, "estoque")
              + " (id_empresa, id_localestoque, id_naturezaoperacao, id_controle, id_produto,"
              + "  id_lote, quantidade, data_hora, operacao, tipo, descricao_tipo, descricao) "
              + "SELECT a.id_empresa, a.id_localestoque, a.id_naturezaoperacao, a.id, a.id_produto,"
              + " 0, a.diferenca, a.data_hora, 'E', 'AEC', 'AJUSTE DE ESTOQUE RAPIDO', 'AJUSTE DE ESTOQUE RAPIDO' "
              + "FROM " + tabela(schema, "ajusteestoque") + " a");

        executar(ctx,
                "INSERT INTO " + tabela(schema, "estoquesaldo")
              + " (id_empresa, id_produto, id_localestoque, quantidade, datahora_alteracao) "
              + "SELECT t.id_empresa, t.id_produto, t.id_localestoque, t.quantidade, NOW() "
              + "FROM " + tabela(schema, TMP) + " t");

        // 3. produto.estoque espelha a empresa 1 / local 1.
        executar(ctx, "UPDATE " + tabela(schema, "produto") + " SET estoque = 0.000");
        executar(ctx,
                "UPDATE " + tabela(schema, "produto") + " p "
              + "INNER JOIN " + tabela(schema, TMP) + " t ON t.id_produto = p.id "
              + " AND t.id_empresa = " + EMPRESA_DO_CAMPO_ESTOQUE
              + " AND t.id_localestoque = " + LOCAL_DO_CAMPO_ESTOQUE + " "
              + "SET p.estoque = t.quantidade");

        // 4. Conferência: o que saiu tem que ser o que entrou, linha a linha e no total.
        exigirIgual(linhas, umNumero(ctx,
                "SELECT COUNT(*) FROM " + tabela(schema, "estoquesaldo")),
                "linhas gravadas em estoquesaldo");
        exigirIgual(linhas, umNumero(ctx,
                "SELECT COUNT(*) FROM " + tabela(schema, "ajusteestoque")),
                "linhas gravadas em ajusteestoque");
        exigirIgual(linhas, umNumero(ctx,
                "SELECT COUNT(*) FROM " + tabela(schema, "estoque")),
                "linhas gravadas em estoque");
        exigirValorIgual(totalPartida, umValor(ctx,
                "SELECT IFNULL(SUM(quantidade),0) FROM " + tabela(schema, "estoquesaldo")),
                "total do estoquesaldo");

        // Nenhum saldo pode ter trocado de lugar: o par (empresa, local) de cada
        // produto é o mesmo de antes. É a trava desta decisão.
        exigirIgual(0, umNumero(ctx,
                "SELECT COUNT(*) FROM " + tabela(schema, TMP) + " t "
              + "LEFT JOIN " + tabela(schema, "estoquesaldo") + " es "
              + "  ON es.id_empresa = t.id_empresa AND es.id_localestoque = t.id_localestoque "
              + " AND es.id_produto = t.id_produto "
              + "WHERE es.id_produto IS NULL"),
                "saldos que mudaram de empresa ou de local");

        executar(ctx, "DROP TEMPORARY TABLE IF EXISTS " + tabela(schema, TMP));

        resumo.registrar(linhas, totalPartida);
        ctx.contagem(nome()).inseridos(linhas);
        ctx.contagem(nome()).detalhe(linhas + " saldo(s) regravado(s), total " + totalPartida.toPlainString());
        ctx.log("[Estoque] " + linhas + " saldo(s) regravado(s) nos locais de origem; total "
                + totalPartida.toPlainString() + ".");
    }
}

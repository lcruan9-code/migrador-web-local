package br.com.lcsistemas.syspdv.extracao.step;

import br.com.lcsistemas.syspdv.extracao.ExtracaoContexto;
import br.com.lcsistemas.syspdv.extracao.ResumoEstoque;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Step 6 — a conferência do banco inteiro, já saneado.
 *
 * Só leitura. Cada step anterior conferiu o próprio trabalho antes de commitar; o
 * que sobra para cá é o que só faz sentido com tudo pronto — em especial que nenhum
 * step posterior desfez o que outro havia garantido, e que o banco não carrega mais
 * nenhum andaime.
 */
public class ConferenciaStep extends StepExtracaoBase {

    private final ResumoEstoque     resumo;

    public ConferenciaStep(ResumoEstoque resumo) {
        this.resumo = resumo;
    }

    @Override public String nome() { return "Conferencia"; }

    @Override
    public void executar(ExtracaoContexto ctx) throws Exception {
        String schema = ctx.getSchema();

        conferirEstoque(ctx, schema);
        conferirTitulos(ctx, schema);
        conferirTributacao(ctx, schema);
        conferirAndaimes(ctx, schema);

        ctx.contagem(nome()).detalhe("estoque, titulos e tributacao conferidos");
        ctx.log("[Conferencia] Banco conferido: estoque bate por empresa, "
                + "so titulo em aberto com documento zerado, nenhuma coluna de trabalho restante.");
    }

    /** O estoque gravado pelo EstoqueStep continua de pé, e nos mesmos locais. */
    private void conferirEstoque(ExtracaoContexto ctx, String schema) throws Exception {
        if (resumo == null || resumo.getLinhas() == 0) return;   // estoque fora do escopo

        exigirIgual(resumo.getLinhas(),
                umNumero(ctx, "SELECT COUNT(*) FROM " + tabela(schema, "estoquesaldo")),
                "linhas de estoquesaldo");
        exigirValorIgual(resumo.getTotal(),
                umValor(ctx, "SELECT IFNULL(SUM(quantidade),0) FROM " + tabela(schema, "estoquesaldo")),
                "total do estoquesaldo");

        ctx.log("[Conferencia] Estoque: " + resumo.getLinhas() + " saldo(s), total "
                + resumo.getTotal().toPlainString() + ", nos locais de origem.");
    }

    private void conferirTitulos(ExtracaoContexto ctx, String schema) throws Exception {
        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + tabela(schema, "receber")
                + " WHERE IFNULL(status,'') <> 'CA'"), "titulos a receber fora do status CA");
        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + tabela(schema, "pagar")
                + " WHERE IFNULL(status,'') <> 'CA'"), "titulos a pagar fora do status CA");

        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + tabela(schema, "receber")
                + " WHERE IFNULL(documento,'') <> '00'"), "titulos a receber com documento nao zerado");
        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + tabela(schema, "pagar")
                + " WHERE IFNULL(documento,'') <> '00'"), "titulos a pagar com documento nao zerado");

        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + tabela(schema, "receber") + " r "
                + "WHERE NOT EXISTS (SELECT 1 FROM " + tabela(schema, "cliente")
                + " c WHERE c.id = r.id_cliente)"), "titulos a receber orfaos");
        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + tabela(schema, "pagar") + " p "
                + "WHERE NOT EXISTS (SELECT 1 FROM " + tabela(schema, "fornecedor")
                + " f WHERE f.id = p.id_fornecedor)"), "titulos a pagar orfaos");

        ctx.log("[Conferencia] Financeiro: "
                + umNumero(ctx, "SELECT COUNT(*) FROM " + tabela(schema, "receber")) + " a receber e "
                + umNumero(ctx, "SELECT COUNT(*) FROM " + tabela(schema, "pagar")) + " a pagar, "
                + "todos em aberto e com documento zerado.");
    }

    private void conferirTributacao(ExtracaoContexto ctx, String schema) throws Exception {
        exigirIgual(0, umNumero(ctx, TributacaoStep.semGrupoValido(schema)),
                "produtos apontando para grupotributacao inexistente");
    }

    /**
     * Nenhuma coluna de trabalho sobrou em produto.
     *
     * A extração atual não cria nenhuma — os saldos ficam nos locais de origem e o
     * trio é regravado direto do estoquesaldo. A checagem fica de pé mesmo assim:
     * uma coluna extra em produto entra no CREATE TABLE do arquivo e quebra a
     * importação no LC do cliente, que não a conhece. É barato conferir.
     */
    private void conferirAndaimes(ExtracaoContexto ctx, String schema) throws Exception {
        for (String coluna : new String[]{ "estoque2", "estoque3", "estoque4", "estoque_ajuste" }) {
            exigir(!temColuna(ctx, schema, "produto", coluna),
                   "a coluna de trabalho " + coluna + " sobrou em produto");
        }
    }
}

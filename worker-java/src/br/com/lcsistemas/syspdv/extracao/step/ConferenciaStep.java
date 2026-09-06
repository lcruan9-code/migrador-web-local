package br.com.lcsistemas.syspdv.extracao.step;

import br.com.lcsistemas.syspdv.extracao.ExtracaoContexto;
import br.com.lcsistemas.syspdv.extracao.ResumoEstoque;
import br.com.lcsistemas.syspdv.extracao.modelo.EmpresaAlvo;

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

    private final List<EmpresaAlvo> plano;
    private final ResumoEstoque     resumo;

    public ConferenciaStep(List<EmpresaAlvo> plano, ResumoEstoque resumo) {
        this.plano  = plano;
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

    /** O estoque gravado pelo EstoqueStep continua de pé, empresa por empresa. */
    private void conferirEstoque(ExtracaoContexto ctx, String schema) throws Exception {
        if (resumo == null || resumo.getLinhas().isEmpty()) return;   // estoque fora do escopo

        for (Map.Entry<Integer, Long> e : resumo.getLinhas().entrySet()) {
            int empresa = e.getKey().intValue();
            exigirIgual(e.getValue().longValue(),
                    umNumero(ctx, "SELECT COUNT(*) FROM " + tabela(schema, "estoquesaldo")
                            + " WHERE id_empresa = " + empresa),
                    "linhas de estoquesaldo da empresa " + empresa);

            BigDecimal esperado = resumo.getGravado().get(e.getKey());
            exigirValorIgual(esperado,
                    umValor(ctx, "SELECT IFNULL(SUM(quantidade),0) FROM "
                            + tabela(schema, "estoquesaldo") + " WHERE id_empresa = " + empresa),
                    "total de estoquesaldo da empresa " + empresa);

            ctx.log("[Conferencia] Empresa " + empresa + ": " + e.getValue()
                    + " saldo(s), total " + esperado.toPlainString()
                    + " (origem somava " + resumo.getOrigem().get(e.getKey()).toPlainString() + ").");
        }

        // Nenhum saldo em empresa que não estava no plano: a extração preserva as
        // empresas da origem, não inventa nem perde nenhuma.
        StringBuilder doPlano = new StringBuilder();
        for (EmpresaAlvo alvo : plano) {
            if (doPlano.length() > 0) doPlano.append(", ");
            doPlano.append(alvo.getIdEmpresa());
        }
        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + tabela(schema, "estoquesaldo")
                        + " WHERE id_empresa NOT IN (" + doPlano + ")"),
                "saldo de estoque em empresa fora do plano");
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
     * Nenhuma coluna de trabalho sobrou.
     *
     * É a última linha de defesa do que a spec chama de andaime: uma
     * {@code estoque2} esquecida entra no {@code CREATE TABLE produto} do arquivo e
     * quebra a importação no LC do cliente, que não conhece essa coluna.
     */
    private void conferirAndaimes(ExtracaoContexto ctx, String schema) throws Exception {
        for (EmpresaAlvo alvo : plano) {
            if (!alvo.isColunaDeTrabalho()) continue;
            exigir(!temColuna(ctx, schema, "produto", alvo.getColunaEstoque()),
                   "a coluna de trabalho " + alvo.getColunaEstoque() + " sobrou em produto");
        }
    }
}

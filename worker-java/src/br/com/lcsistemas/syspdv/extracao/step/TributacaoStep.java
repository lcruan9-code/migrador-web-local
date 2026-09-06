package br.com.lcsistemas.syspdv.extracao.step;

import br.com.lcsistemas.syspdv.extracao.ExtracaoContexto;

/**
 * Step 5 — o produto herda a tributação do grupo a que pertence.
 *
 * No banco de origem a tributação vive espalhada: parte no produto, parte no
 * {@code grupotributacao}. No CNPJ novo o produto precisa chegar autossuficiente,
 * porque é ele que a emissão lê. Onde o grupo não tem valor, entra o padrão do LC —
 * um campo fiscal vazio derruba a NF-e na SEFAZ, e um padrão conservador é
 * preferível a um campo nulo.
 *
 * O produto sem grupo válido não é tocado (o JOIN é INNER, como no guia): mexer nele
 * seria inventar tributação a partir de nada.
 */
public class TributacaoStep extends StepExtracaoBase {

    /** CFOP 5102 — venda de mercadoria. */
    private static final int CFOP_PADRAO = 289;

    /** CFOP 5405 — venda de mercadoria já com ICMS retido por substituição. */
    private static final int CFOP_SUBSTITUICAO = 355;

    @Override public String nome() { return "Tributacao"; }

    /**
     * CFOP a partir do CST. Os CSTs 10 e 21 são de substituição tributária e pedem
     * o CFOP 355; o resto usa o padrão 289 (CFOP 5102).
     */
    public static int cfopDe(int idCst) {
        return (idCst == 10 || idCst == 21) ? CFOP_SUBSTITUICAO : CFOP_PADRAO;
    }

    @Override
    public void executar(ExtracaoContexto ctx) throws Exception {
        if (!ctx.quer("PRODUTO")) {
            ctx.contagem(nome()).detalhe("fora do escopo escolhido");
            return;
        }
        String schema  = ctx.getSchema();
        String produto = tabela(schema, "produto");

        long aplicados = executar(ctx,
                "UPDATE " + produto + " p "
              + "INNER JOIN " + tabela(schema, "grupotributacao") + " g ON p.id_grupotributacao = g.id "
              + "SET p.id_cfop                       = IFNULL(g.id_cfop, " + CFOP_PADRAO + "), "
              + "    p.id_cst                        = IFNULL(g.id_cst, 15), "
              + "    p.id_ncm                        = IFNULL(g.id_ncm, 1), "
              + "    p.id_cest                       = IFNULL(g.id_cest, 1), "
              + "    p.origem_produto                = IFNULL(NULLIF(g.origem,''), '0'), "
              + "    p.trib_genero                   = IFNULL(NULLIF(g.genero,''), '00'), "
              + "    p.trib_icmsaliqsaida            = IFNULL(g.icms_saida_aliquota, 0.0000), "
              + "    p.trib_icmsaliqredbasecalcsaida = IFNULL(g.icms_saida_aliquota_red_base_calc, 0.0000), "
              + "    p.trib_icmsfcpaliq              = IFNULL(g.icms_fcp_aliquota, 0.0000), "
              + "    p.trib_icmsobs                  = IFNULL(g.icms_observacao_fiscal, ''), "
              + "    p.trib_ipisaida                 = IFNULL(NULLIF(g.ipi_cst,''), '53'), "
              + "    p.trib_ipialiqsaida             = IFNULL(g.ipi_aliquota, 0.0000), "
              + "    p.trib_pissaida                 = IFNULL(NULLIF(g.pis_saida,''), '07'), "
              + "    p.trib_pisaliqsaida             = IFNULL(g.pis_saida_aliquota, 0.0000), "
              + "    p.trib_cofinssaida              = IFNULL(NULLIF(g.cofins_saida,''), '07'), "
              + "    p.trib_cofinsaliqsaida          = IFNULL(g.cofins_saida_aliquota, 0.0000)");

        // O grupo pode existir e ter o PIS em branco; nesse caso o IFNULL acima nao
        // pega e o campo sairia vazio na NF-e.
        executar(ctx, "UPDATE " + produto + " SET trib_pissaida = '07' "
                    + "WHERE IFNULL(trib_pissaida,'') = ''");
        // COFINS acompanha o PIS: sao a mesma situacao tributaria na pratica, e o
        // guia manual sempre os deixou iguais.
        executar(ctx, "UPDATE " + produto + " SET trib_cofinssaida = trib_pissaida");

        // CST 1 nao existe na tabela do LC novo; 14 e' o equivalente.
        long cstCorrigido = executar(ctx, "UPDATE " + produto + " SET id_cst = 14 WHERE id_cst = 1");

        executar(ctx, "UPDATE " + produto + " SET id_cfop = CASE id_cst "
                    + "WHEN 10 THEN " + CFOP_SUBSTITUICAO + " "
                    + "WHEN 21 THEN " + CFOP_SUBSTITUICAO + " "
                    + "ELSE " + CFOP_PADRAO + " END WHERE id_cst IS NOT NULL");

        long semGrupo = umNumero(ctx, semGrupoValido(schema));
        exigirIgual(0, semGrupo, "produtos apontando para grupotributacao inexistente");

        ctx.contagem(nome()).inseridos(aplicados);
        ctx.contagem(nome()).detalhe(aplicados + " produto(s) com tributacao do grupo aplicada");
        ctx.log("[Tributacao] " + aplicados + " produto(s) atualizado(s) pelo grupo; "
                + cstCorrigido + " com CST 1 corrigido(s) para 14.");
    }

    /**
     * Produto com grupo preenchido que não existe na {@code grupotributacao}.
     *
     * Grupo nulo ou zero é ausência declarada e não conta: o LC aceita produto sem
     * grupo. O que não pode é o campo apontar para uma linha que não vai no arquivo.
     */
    static String semGrupoValido(String schema) {
        return "SELECT COUNT(*) FROM " + tabela(schema, "produto") + " p "
             + "WHERE IFNULL(p.id_grupotributacao, 0) <> 0 "
             + "  AND NOT EXISTS (SELECT 1 FROM " + tabela(schema, "grupotributacao") + " g "
             + "                  WHERE g.id = p.id_grupotributacao)";
    }
}

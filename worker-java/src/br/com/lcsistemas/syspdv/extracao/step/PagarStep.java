package br.com.lcsistemas.syspdv.extracao.step;

import br.com.lcsistemas.syspdv.extracao.ExtracaoContexto;

/**
 * Step 4 — sobra só o que a empresa ainda deve, no formato que o LC novo aceita.
 *
 * Mesma regra do receber: some tudo fora de {@code status = 'CA'} e o crédito de
 * compra ({@code tipo = 'PC'}). Todas as empresas continuam de pé.
 *
 * A diferença é onde o número original é guardado: {@code pagar} não tem
 * {@code n_documento}, então Documento e NF-e vão para a obs — e vão ANTES de
 * {@code documento} virar {@code '00'}.
 */
public class PagarStep extends StepExtracaoBase {

    @Override public String nome() { return "Pagar"; }

    /**
     * O UPDATE que sanea o título. A obs é montada com o valor anterior de
     * {@code documento}, na mesma instrução que o zera — o MySQL avalia o lado
     * direito com os valores de antes da linha. O {@code TitulosSqlTest} trava a ordem.
     */
    static String sqlAjuste(String schema, String carimbo) {
        return "UPDATE " + tabela(schema, "pagar") + " SET "
             + "tipo = 'FP', "
             + "status = 'CA', "
             + "id_planocontas = " + ID_PLANOCONTAS_PAGAR + ", "
             + "id_contamovimento = " + ID_CONTAMOVIMENTO_PADRAO + ", "
             + "obs = CONCAT(IFNULL(obs,''), '\\nDocumento: ', IFNULL(documento,''), "
             + "'\\nNF-e: ', IFNULL(numero_nf,''), '\\n', " + literal(carimbo) + "), "
             + "documento = '00'";
    }

    @Override
    public void executar(ExtracaoContexto ctx) throws Exception {
        if (!ctx.quer("PAGAR")) {
            // Mesma regra do Receber: fora do escopo a tabela vai VAZIA, nunca crua.
            long fora = executar(ctx, "DELETE FROM " + tabela(ctx.getSchema(), "pagar"));
            ReceberStep.renumerar(ctx, ctx.getSchema(), "pagar");
            ctx.contagem(nome()).ignorados(fora);
            ctx.contagem(nome()).detalhe("fora do escopo escolhido — tabela entregue vazia ("
                    + fora + " titulo(s) nao levado(s))");
            ctx.log("[Pagar] Fora do escopo: " + fora + " titulo(s) a pagar NAO vao para o "
                    + "CNPJ novo; a tabela e entregue vazia.");
            return;
        }
        String schema = ctx.getSchema();
        String pagar  = tabela(schema, "pagar");
        String carimbo = carimbo();

        long descartados = executar(ctx, "DELETE FROM " + pagar
                + " WHERE UPPER(TRIM(IFNULL(status,''))) <> 'CA'");
        descartados += executar(ctx, "DELETE FROM " + pagar + " WHERE IFNULL(tipo,'') = 'PC'");

        // Título sem fornecedor é APAGADO — decisão do Ruan em 2026-09-06.
        //
        // É exceção deliberada à regra §3.5 da MEMORIA_MIGRACAO ("registro que não casa
        // FK vai para o padrão, não some"). Ali a regra protege cadastro; aqui é
        // financeiro, e apontar um título para o fornecedor padrão criaria uma dívida
        // no nome de quem não deve. O LC também recusaria a linha na importação.
        //
        // Sai contado e registrado na amostra de erro, nunca em silêncio.
        long orfaos = executar(ctx, "DELETE FROM " + pagar
                + " WHERE id_fornecedor NOT IN (SELECT id FROM " + tabela(schema, "fornecedor") + ")");
        if (orfaos > 0) {
            ctx.guardarAmostraErro(nome(), orfaos + " titulo(s) a pagar sem fornecedor correspondente.");
            ctx.log("[Pagar] " + orfaos + " titulo(s) descartado(s) por apontar para fornecedor inexistente.");
        }

        long ajustados = executar(ctx, sqlAjuste(schema, carimbo));
        ReceberStep.renumerar(ctx, schema, "pagar");

        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + pagar
                + " WHERE IFNULL(status,'') <> 'CA'"), "titulos a pagar fora do status CA");
        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + pagar
                + " WHERE IFNULL(documento,'') <> '00'"), "titulos a pagar com documento nao zerado");
        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + pagar + " p "
                + "WHERE NOT EXISTS (SELECT 1 FROM " + tabela(schema, "fornecedor")
                + " f WHERE f.id = p.id_fornecedor)"), "titulos a pagar orfaos");

        ctx.contagem(nome()).inseridos(ajustados);
        ctx.contagem(nome()).ignorados(descartados + orfaos);
        ctx.contagem(nome()).detalhe(ajustados + " titulo(s) em aberto, "
                + (descartados + orfaos) + " descartado(s)");
        ctx.log("[Pagar] " + ajustados + " titulo(s) em aberto mantido(s); "
                + descartados + " fora de aberto ou credito de compra"
                + (orfaos > 0 ? " e " + orfaos + " orfao(s)" : "") + " descartado(s).");
    }
}

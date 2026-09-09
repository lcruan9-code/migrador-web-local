package br.com.lcsistemas.syspdv.extracao.step;

import br.com.lcsistemas.syspdv.extracao.ExtracaoContexto;

/**
 * Step 3 — sobra só o que o cliente ainda deve, no formato que o LC novo aceita.
 *
 * Some tudo que não está em aberto ({@code status <> 'CA'}) e o crédito de cliente
 * ({@code tipo = 'CC'}), que é saldo a favor e não título. Todas as empresas são
 * preservadas — o {@code delete ... where id_empresa = 2} do guia manual existia
 * para descartar a segunda empresa, e aqui apagaria dados de propósito.
 *
 * <b>Por que {@code documento = '00'}:</b> o campo guarda o id da venda que gerou o
 * título, e venda não vai no arquivo. Mantido, apontaria para registro inexistente.
 * O número original é preservado em {@code n_documento} ANTES de ser sobrescrito.
 */
public class ReceberStep extends StepExtracaoBase {

    @Override public String nome() { return "Receber"; }

    /**
     * O UPDATE que sanea o título.
     *
     * Um comando só, com as duas atribuições na ordem certa: o MySQL avalia o lado
     * direito com os valores anteriores à linha, então {@code n_documento} recebe o
     * documento original mesmo estando na mesma instrução que o zera. Separar em dois
     * UPDATEs perderia o número para sempre se o segundo rodasse primeiro — o
     * {@code TitulosSqlTest} trava essa ordem.
     *
     * {@code n_documento} é varchar(15) e {@code documento} é varchar(20): o LEFT
     * ajusta o valor em vez de deixar o banco recusar ou truncar em silêncio.
     */
    static String sqlAjuste(String schema, String carimbo) {
        return "UPDATE " + tabela(schema, "receber") + " SET "
             + "tipo = 'FD', "
             + "status = 'CA', "
             + "n_documento = LEFT(IFNULL(documento,''), 15), "
             + "documento = '00', "
             + "id_cobrador = 0, id_vendedor = 0, id_operador = 0, "
             + "id_planocontas = " + ID_PLANOCONTAS_RECEBER + ", "
             + "id_contamovimento = " + ID_CONTAMOVIMENTO_PADRAO + ", "
             + "obs = CONCAT(IFNULL(obs,''), '\\n', " + literal(carimbo) + ")";
    }

    @Override
    public void executar(ExtracaoContexto ctx) throws Exception {
        if (!ctx.quer("RECEBER")) {
            // Fora do escopo a tabela vai VAZIA, não vai crua.
            //
            // `receber` está sempre em TABELAS_ENTREGA, então algo é entregue de um jeito ou de
            // outro. Deixar o dado como veio entregaria o financeiro que o operador NÃO pediu, e
            // entregaria sem saneamento: `documento` apontando para venda que não existe no
            // arquivo, status misturado e título órfão — o LC do cliente recusaria na importação.
            long fora = executar(ctx, "DELETE FROM " + tabela(ctx.getSchema(), "receber"));
            renumerar(ctx, ctx.getSchema(), "receber");
            ctx.contagem(nome()).ignorados(fora);
            ctx.contagem(nome()).detalhe("fora do escopo escolhido — tabela entregue vazia ("
                    + fora + " titulo(s) nao levado(s))");
            ctx.log("[Receber] Fora do escopo: " + fora + " titulo(s) a receber NAO vao para o "
                    + "CNPJ novo; a tabela e entregue vazia.");
            return;
        }
        String schema  = ctx.getSchema();
        String receber = tabela(schema, "receber");
        String carimbo = carimbo();

        long descartados = executar(ctx, "DELETE FROM " + receber
                + " WHERE UPPER(TRIM(IFNULL(status,''))) <> 'CA'");
        descartados += executar(ctx, "DELETE FROM " + receber + " WHERE IFNULL(tipo,'') = 'CC'");

        // Título sem cliente é APAGADO — decisão do Ruan em 2026-09-06.
        //
        // É exceção deliberada à regra §3.5 da MEMORIA_MIGRACAO ("registro que não casa
        // FK vai para o padrão, não some"). Ali a regra protege cadastro; aqui é
        // financeiro, e apontar um título para o cliente padrão criaria uma cobrança
        // no nome de quem não deve. O LC também recusaria a linha na importação.
        //
        // Sai contado e registrado na amostra de erro, nunca em silêncio.
        long orfaos = executar(ctx, "DELETE FROM " + receber
                + " WHERE id_cliente NOT IN (SELECT id FROM " + tabela(schema, "cliente") + ")");
        if (orfaos > 0) {
            ctx.guardarAmostraErro(nome(), orfaos + " titulo(s) a receber sem cliente correspondente.");
            ctx.log("[Receber] " + orfaos + " titulo(s) descartado(s) por apontar para cliente inexistente.");
        }

        long ajustados = executar(ctx, sqlAjuste(schema, carimbo));
        renumerar(ctx, schema, "receber");

        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + receber
                + " WHERE IFNULL(status,'') <> 'CA'"), "titulos a receber fora do status CA");
        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + receber
                + " WHERE IFNULL(documento,'') <> '00'"), "titulos a receber com documento nao zerado");
        exigirIgual(0, umNumero(ctx, "SELECT COUNT(*) FROM " + receber + " r "
                + "WHERE NOT EXISTS (SELECT 1 FROM " + tabela(schema, "cliente")
                + " c WHERE c.id = r.id_cliente)"), "titulos a receber orfaos");

        ctx.contagem(nome()).inseridos(ajustados);
        ctx.contagem(nome()).ignorados(descartados + orfaos);
        ctx.contagem(nome()).detalhe(ajustados + " titulo(s) em aberto, "
                + (descartados + orfaos) + " descartado(s)");
        ctx.log("[Receber] " + ajustados + " titulo(s) em aberto mantido(s); "
                + descartados + " fora de aberto ou credito de cliente"
                + (orfaos > 0 ? " e " + orfaos + " orfao(s)" : "") + " descartado(s).");
    }

    /**
     * Ids a partir de 1, com o AUTO_INCREMENT no lugar.
     *
     * O banco vai começar zerado no CNPJ novo; deixar buracos de centenas de milhares
     * de ids não quebra nada, mas confunde quem confere o financeiro na mão.
     * Atribuir em ordem crescente nunca colide: o contador é sempre menor ou igual ao
     * id que está sendo reescrito.
     */
    static void renumerar(ExtracaoContexto ctx, String schema, String tab) throws java.sql.SQLException {
        executar(ctx, "SET @c = 0");
        executar(ctx, "UPDATE " + tabela(schema, tab) + " SET id = @c := @c + 1 ORDER BY id");
        executar(ctx, "ALTER TABLE " + tabela(schema, tab) + " AUTO_INCREMENT = 1");
    }
}

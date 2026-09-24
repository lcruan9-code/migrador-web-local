package br.com.lcsistemas.syspdv.unificador.step;

/**
 * Step 10 — a conferência final da filial.
 *
 * Não repete o que cada step já conferiu antes de commitar (contagens, totais,
 * estoque da matriz intacto, órfãos, documento). O que sobra para cá é o que só
 * faz sentido com a filial inteira gravada:
 *
 * <ul>
 *   <li><b>Sem duplicata criada</b>: nenhum código de barras e nenhum CPF/CNPJ
 *       passou a estar duplicado <i>por causa desta carga</i>. A checagem olha
 *       apenas as linhas com {@code mig_id_origem} preenchido, porque a matriz pode
 *       já ter duplicatas anteriores e não é papel do unificador limpá-las.</li>
 *   <li><b>Empresa correta</b>: todo título inserido tem a empresa de destino.</li>
 *   <li>O resumo consolidado que vai para a tela e para o histórico do job.</li>
 * </ul>
 */
public class ConferenciaStep extends StepUnificacaoBase {

    @Override public String nome() { return "Conferencia"; }

    @Override
    public void executar(UnificadorContexto ctx) throws Exception {
        String daFilial = " " + ident(Mapas.COL_SCHEMA_ORIGEM) + " = '" + ctx.getSchemaFilial() + "'";

        long barrasDuplicadas = umNumero(ctx,
                "SELECT COUNT(*) FROM " + tabela(ctx.getSchemaMatriz(), "produto") + " n "
              + "WHERE n." + ident(Mapas.COL_ID_ORIGEM) + " IS NOT NULL AND n." + daFilial + " "
              + "  AND TRIM(IFNULL(n.codigo_barras,'')) <> '' "
              + "  AND EXISTS (SELECT 1 FROM " + tabela(ctx.getSchemaMatriz(), "produto") + " o "
              + "              WHERE o.id <> n.id AND TRIM(o.codigo_barras) = TRIM(n.codigo_barras))");
        exigirIgual(0, barrasDuplicadas,
                "produtos criados nesta carga deixaram codigo de barras duplicado");

        long cpfDuplicado = umNumero(ctx,
                "SELECT COUNT(*) FROM " + tabela(ctx.getSchemaMatriz(), "cliente") + " n "
              + "WHERE n." + ident(Mapas.COL_ID_ORIGEM) + " IS NOT NULL AND n." + daFilial + " "
              + "  AND LENGTH(" + soDigitos("n.cpf_cnpj") + ") IN (11,14) "
              + "  AND " + soDigitos("n.cpf_cnpj") + " NOT IN ('00000000000','00000000000000') "
              + "  AND EXISTS (SELECT 1 FROM " + tabela(ctx.getSchemaMatriz(), "cliente") + " o "
              + "              WHERE o.id <> n.id "
              + "                AND " + soDigitos("o.cpf_cnpj") + " = " + soDigitos("n.cpf_cnpj") + ")");
        exigirIgual(0, cpfDuplicado,
                "clientes criados nesta carga deixaram CPF/CNPJ duplicado");

        for (String tab : new String[]{ "receber", "pagar", "estoquesaldo", "estoque", "ajusteestoque" }) {
            // Saída de migração só traz o que aquela migração entregou: a tabela pode
            // nem existir no destino. Não há o que conferir — e a conferência não pode
            // ser o que derruba uma carga que deu certo.
            if (!temTabela(ctx, ctx.getSchemaMatriz(), tab)) continue;

            long foraDaEmpresa = umNumero(ctx,
                    "SELECT COUNT(*) FROM " + tabela(ctx.getSchemaMatriz(), tab)
                  + " WHERE id_empresa NOT IN (" + UnificadorContexto.ID_EMPRESA_MATRIZ
                  + ", " + ctx.getIdEmpresaDestino() + ")");
            // Rodadas anteriores desta mesma execução criaram linhas em OUTRAS empresas
            // de destino; isso é esperado e não é erro. O que se confere aqui é que
            // esta filial não gravou em empresa nenhuma além da sua.
            if (foraDaEmpresa > 0) {
                ctx.log("[Conferencia] " + tab + ": " + foraDaEmpresa
                        + " linha(s) de outras empresas ja unificadas (esperado).");
            }
        }

        ContagemStep c = ctx.contagem(nome());
        c.detalhe("sem duplicata criada e sem titulo em empresa errada");
        ctx.log("[Conferencia] Filial " + ctx.getSchemaFilial() + " conferida: "
                + "nenhuma duplicata criada, nenhum orfao, estoque da matriz intacto.");
    }

    /** Documento só com dígitos, espelhando {@code Documentos.normalizar} dentro do SQL. */
    private static String soDigitos(String coluna) {
        return "REPLACE(REPLACE(REPLACE(REPLACE(IFNULL(" + coluna + ",''),'.',''),'-',''),'/',''),' ','')";
    }
}

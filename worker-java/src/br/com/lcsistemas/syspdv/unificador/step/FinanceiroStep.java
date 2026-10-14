package br.com.lcsistemas.syspdv.unificador.step;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Step 9 — contas a receber e a pagar EM ABERTO da filial.
 *
 * Só {@code status = 'CA'}. Fora disso, {@code tipo = 'CC'} no receber (crédito) e
 * {@code tipo = 'PC'} no pagar (pagamento) são excluídos.
 *
 * <h3>Por que {@code documento = '00'}</h3>
 * No LC o campo {@code documento} guarda o <b>id da venda</b> (receber) ou o
 * <b>id da entrada</b> (pagar) que originou o título. Vendas e entradas NÃO são
 * migradas — é decisão de produto, porque mover movimento histórico entre empresas
 * quebraria a numeração fiscal. Logo, qualquer número herdado passaria a apontar
 * para uma venda ou entrada real <i>de outra empresa</i>. Medido na unificação de
 * 2026-09-03: 164 de 164 títulos a receber e 77 de 125 a pagar apontavam para
 * registros da empresa 1.
 *
 * No receber nada se perde: o número original vai para {@code n_documento} quando
 * esse campo está vazio, e quando já tem conteúdo próprio ele é preservado e o
 * original fica registrado na {@code obs}. No pagar também não: o número da nota do
 * fornecedor já vive em {@code numero_nf}.
 */
public class FinanceiroStep extends StepUnificacaoBase {

    /**
     * Referências que não atravessam: apontam para tabelas da filial que não são
     * migradas (usuário, cobrador, vendedor, operador, convênio, plano de contas e
     * conta movimento). Trocadas pelo padrão da matriz.
     */
    public static final int ID_PADRAO_REFERENCIA = 1;

    /**
     * Plano de contas do título migrado, fixo como no script validado: o da filial
     * não vale na matriz (cada instalação numera o seu), e cair no genérico jogaria
     * todo o financeiro numa conta sem significado contábil.
     *   29  = Vendas
     *  109  = Compras de Mercadorias
     */
    public static final int ID_PLANOCONTAS_RECEBER = 29;
    public static final int ID_PLANOCONTAS_PAGAR   = 109;

    @Override public String nome() { return "Financeiro"; }

    @Override
    public void executar(UnificadorContexto ctx) throws Exception {
        // Título sem o cadastro correspondente no escopo ficaria órfão ou sumiria
        // em silêncio: o de-para não teria destino e o WHERE descartaria tudo.
        exigir(!ctx.quer("RECEBER") || ctx.quer("CLIENTE"),
               "Contas a receber foram escolhidas sem Clientes. O titulo precisa do "
             + "cliente migrado para apontar para alguem.");
        exigir(!ctx.quer("PAGAR") || ctx.quer("FORNECEDOR"),
               "Contas a pagar foram escolhidas sem Fornecedores. O titulo precisa do "
             + "fornecedor migrado para apontar para alguem.");

        // Numa matriz que é saída de migração, receber/pagar podem não existir (a loja
        // principal veio só com cadastro e a segunda tem financeiro). As contagens abaixo
        // batem na matriz antes do primeiro INSERT, então a tabela precisa estar de pé.
        if (ctx.quer("RECEBER")) garantirTabelaNoDestino(ctx, "receber");
        if (ctx.quer("PAGAR"))   garantirTabelaNoDestino(ctx, "pagar");

        long total = 0;
        if (ctx.quer("RECEBER")) total += receber(ctx);
        if (ctx.quer("PAGAR"))   total += pagar(ctx);

        if (!ctx.quer("RECEBER") && !ctx.quer("PAGAR")) {
            ctx.contagem(nome()).detalhe("fora do escopo escolhido");
            return;
        }

        ContagemStep c = ctx.contagem(nome());
        c.detalhe(total + " titulo(s) em aberto migrado(s) para a empresa "
                + ctx.getIdEmpresaDestino());
    }

    // ── Receber ─────────────────────────────────────────────────────────────

    private long receber(UnificadorContexto ctx) throws Exception {
        // A filial pode não ter a tabela: saída de migração leva só o que aquela migração
        // entregou, e há sistema sem contas a receber. Sem tabela, não há o que trazer.
        if (!temTabela(ctx, ctx.getSchemaFilial(), "receber")) {
            ctx.log("[Financeiro] A filial nao tem a tabela receber: nada a trazer.");
            return 0;
        }

        String mapa = tabela(ctx.getSchemaMatriz(), Mapas.MAP_CLIENTE);

        String emAberto = "UPPER(TRIM(IFNULL(e.status,''))) = 'CA' "
                        + "AND UPPER(TRIM(IFNULL(e.tipo,''))) <> 'CC'";
        String comCliente = "EXISTS (SELECT 1 FROM " + mapa + " x WHERE x.schema_origem = '"
                          + ctx.getSchemaFilial() + "' AND x.id_origem = e.id_cliente "
                          + "AND x.id_destino IS NOT NULL)";

        long candidatos = umNumero(ctx, "SELECT COUNT(*) FROM "
                + tabela(ctx.getSchemaFilial(), "receber") + " e WHERE " + emAberto);
        BigDecimal valorEsperado = umValor(ctx, "SELECT IFNULL(SUM(e.valor_original),0) FROM "
                + tabela(ctx.getSchemaFilial(), "receber") + " e WHERE " + emAberto
                + " AND " + comCliente);
        long semCliente = umNumero(ctx, "SELECT COUNT(*) FROM "
                + tabela(ctx.getSchemaFilial(), "receber") + " e WHERE " + emAberto
                + " AND NOT " + comCliente);

        BigDecimal valorAntes = guardaDestinoVazio(ctx, "receber", "a empresa de destino ja tem contas a receber");

        Map<String, String> ov = new LinkedHashMap<String, String>();
        ov.put("id_empresa", String.valueOf(ctx.getIdEmpresaDestino()));
        ov.put("id_cliente",
                "(SELECT x.id_destino FROM " + mapa + " x WHERE x.schema_origem = '"
              + ctx.getSchemaFilial() + "' AND x.id_origem = e.id_cliente)");
        for (String col : new String[]{ "id_usuario", "id_cobrador", "id_vendedor", "id_operador",
                                        "id_contamovimento", "id_convenio" }) {
            ov.put(col, String.valueOf(ID_PADRAO_REFERENCIA));
        }
        ov.put("id_planocontas", String.valueOf(ID_PLANOCONTAS_RECEBER));
        ov.put("id_pagamento", seExistir(ctx, "pagamento", "e.id_pagamento",
                String.valueOf(ID_PADRAO_REFERENCIA)));
        aplicarDocumento(ctx, ov, true);

        long inseridos = executar(ctx,
                montarCopia(ctx, "receber", ov, "e", emAberto + " AND " + comCliente));

        conferirTitulos(ctx, "receber", "id_cliente", "cliente",
                candidatos - semCliente, inseridos, valorAntes.add(valorEsperado), "venda");

        ContagemStep c = ctx.contagem(nome());
        c.inseridos(inseridos);
        c.ignorados(semCliente);
        ctx.log("[Financeiro] " + inseridos + " conta(s) a receber em aberto na empresa "
                + ctx.getIdEmpresaDestino()
                + (semCliente > 0
                    ? "; " + semCliente + " titulo(s) de cliente nao migrado (balcao) ficaram de fora."
                    : "."));
        return inseridos;
    }

    // ── Pagar ───────────────────────────────────────────────────────────────

    private long pagar(UnificadorContexto ctx) throws Exception {
        // Idem receber: sem a tabela na filial não há título para trazer.
        if (!temTabela(ctx, ctx.getSchemaFilial(), "pagar")) {
            ctx.log("[Financeiro] A filial nao tem a tabela pagar: nada a trazer.");
            return 0;
        }

        String mapa = tabela(ctx.getSchemaMatriz(), Mapas.MAP_FORNECEDOR);

        String emAberto = "UPPER(TRIM(IFNULL(e.status,''))) = 'CA' "
                        + "AND UPPER(TRIM(IFNULL(e.tipo,''))) <> 'PC'";
        String comFornecedor = "EXISTS (SELECT 1 FROM " + mapa + " x WHERE x.schema_origem = '"
                             + ctx.getSchemaFilial() + "' AND x.id_origem = e.id_fornecedor "
                             + "AND x.id_destino IS NOT NULL)";

        long candidatos = umNumero(ctx, "SELECT COUNT(*) FROM "
                + tabela(ctx.getSchemaFilial(), "pagar") + " e WHERE " + emAberto);
        BigDecimal valorEsperado = umValor(ctx, "SELECT IFNULL(SUM(e.valor_original),0) FROM "
                + tabela(ctx.getSchemaFilial(), "pagar") + " e WHERE " + emAberto
                + " AND " + comFornecedor);
        long semFornecedor = umNumero(ctx, "SELECT COUNT(*) FROM "
                + tabela(ctx.getSchemaFilial(), "pagar") + " e WHERE " + emAberto
                + " AND NOT " + comFornecedor);

        BigDecimal valorAntes = guardaDestinoVazio(ctx, "pagar", "a empresa de destino ja tem contas a pagar");

        Map<String, String> ov = new LinkedHashMap<String, String>();
        ov.put("id_empresa", String.valueOf(ctx.getIdEmpresaDestino()));
        ov.put("id_fornecedor",
                "(SELECT x.id_destino FROM " + mapa + " x WHERE x.schema_origem = '"
              + ctx.getSchemaFilial() + "' AND x.id_origem = e.id_fornecedor)");
        for (String col : new String[]{ "id_usuario", "id_contamovimento" }) {
            ov.put(col, String.valueOf(ID_PADRAO_REFERENCIA));
        }
        ov.put("id_planocontas", String.valueOf(ID_PLANOCONTAS_PAGAR));
        ov.put("id_pagamento", seExistir(ctx, "pagamento", "e.id_pagamento",
                String.valueOf(ID_PADRAO_REFERENCIA)));
        aplicarDocumento(ctx, ov, false);

        long inseridos = executar(ctx,
                montarCopia(ctx, "pagar", ov, "e", emAberto + " AND " + comFornecedor));

        conferirTitulos(ctx, "pagar", "id_fornecedor", "fornecedor",
                candidatos - semFornecedor, inseridos, valorAntes.add(valorEsperado), "entrada");

        ContagemStep c = ctx.contagem(nome());
        c.inseridos(inseridos);
        c.ignorados(semFornecedor);
        ctx.log("[Financeiro] " + inseridos + " conta(s) a pagar em aberto na empresa "
                + ctx.getIdEmpresaDestino()
                + (semFornecedor > 0
                    ? "; " + semFornecedor + " titulo(s) sem fornecedor de destino ficaram de fora."
                    : "."));
        return inseridos;
    }

    // ── Documento ───────────────────────────────────────────────────────────

    /**
     * Zera o {@code documento} para empresa de destino {@code >= 2} e preserva o
     * número original onde ele ainda faz sentido.
     */
    private void aplicarDocumento(UnificadorContexto ctx, Map<String, String> ov, boolean ehReceber) {
        if (ctx.getIdEmpresaDestino() < 2) return;   // empresa 1 é a própria matriz

        ov.put("documento", "'00'");
        if (!ehReceber) return;                      // no pagar o número da nota já está em numero_nf

        String temNDoc  = "TRIM(IFNULL(e.n_documento,'')) <> ''";
        String temDoc   = "TRIM(IFNULL(e.documento,'')) <> ''";

        ov.put("n_documento",
                "CASE WHEN " + temNDoc + " THEN e.n_documento ELSE LEFT(IFNULL(e.documento,''),15) END");
        ov.put("obs",
                "CASE WHEN " + temNDoc + " AND " + temDoc
              + " THEN CONCAT(IFNULL(e.obs,''), ' | documento de origem: ', e.documento) "
              + "ELSE e.obs END");
    }

    // ── Conferência ─────────────────────────────────────────────────────────

    /**
     * Confere o destino antes de gravar e devolve o valor que já está lá.
     *
     * <p>Em matriz + filial o destino tem que estar vazio: título na empresa de destino é
     * sinal de carga repetida, e deixar passar duplicaria a dívida do cliente. Quando as
     * duas cargas são da MESMA empresa não há destino vazio para exigir — a empresa 1 já
     * tem os títulos da primeira carga, e os desta se somam a eles.
     */
    private BigDecimal guardaDestinoVazio(UnificadorContexto ctx, String tab, String oQue)
            throws Exception {
        String naEmpresa = " WHERE id_empresa = " + ctx.getIdEmpresaDestino();
        long quantos = umNumero(ctx, "SELECT COUNT(*) FROM "
                + tabela(ctx.getSchemaMatriz(), tab) + naEmpresa);
        if (!ctx.isMesmaEmpresa()) {
            exigirIgual(0, quantos, oQue);
            return BigDecimal.ZERO;
        }
        if (quantos > 0) {
            ctx.log("[Financeiro] A empresa " + ctx.getIdEmpresaDestino() + " ja tem " + quantos
                    + " titulo(s) de " + tab + " da outra carga: os desta somam a eles.");
        }
        return umValor(ctx, "SELECT IFNULL(SUM(valor_original),0) FROM "
                + tabela(ctx.getSchemaMatriz(), tab) + naEmpresa);
    }

    private void conferirTitulos(UnificadorContexto ctx, String tab, String colFk, String tabFk,
                                 long esperado, long inseridos, BigDecimal valorFinal,
                                 String tabelaDocumento) throws Exception {
        String naEmpresa = " WHERE id_empresa = " + ctx.getIdEmpresaDestino();

        exigirIgual(esperado, inseridos, "titulos de " + tab + " inseridos");
        // valorFinal é o que a empresa de destino tem que somar NO FIM: o que já estava
        // lá mais o que esta carga trouxe. Em destino vazio o "já estava" é zero.
        exigirDinheiroIgual(valorFinal, umValor(ctx,
                "SELECT IFNULL(SUM(valor_original),0) FROM "
              + tabela(ctx.getSchemaMatriz(), tab) + naEmpresa),
                "soma de valor_original em " + tab);

        // Sem órfão: todo título aponta para um cadastro que existe.
        exigirIgual(0, umNumero(ctx,
                "SELECT COUNT(*) FROM " + tabela(ctx.getSchemaMatriz(), tab) + " t "
              + "WHERE t.id_empresa = " + ctx.getIdEmpresaDestino() + " AND NOT EXISTS "
              + "(SELECT 1 FROM " + tabela(ctx.getSchemaMatriz(), tabFk) + " f WHERE f.id = t." + colFk + ")"),
                "titulo de " + tab + " apontando para " + tabFk + " inexistente");

        // Documento herdado: nenhum título da empresa de destino pode apontar para
        // uma venda/entrada que existe na matriz.
        if (ctx.getIdEmpresaDestino() >= 2
                && temTabela(ctx, ctx.getSchemaMatriz(), tabelaDocumento)) {
            exigirIgual(0, umNumero(ctx,
                    "SELECT COUNT(*) FROM " + tabela(ctx.getSchemaMatriz(), tab) + " t "
                  + "JOIN " + tabela(ctx.getSchemaMatriz(), tabelaDocumento) + " v "
                  + "  ON v.id = t.documento "
                  + "WHERE t.id_empresa = " + ctx.getIdEmpresaDestino()),
                    "titulo de " + tab + " com documento apontando para " + tabelaDocumento
                  + " de outra empresa");
        }
    }

    /**
     * Mantém o id quando ele existe na matriz; senão devolve o padrão.
     *
     * <p>Numa matriz que é SAÍDA de migração a tabela {@code pagamento} nem existe — ela nasce
     * com o LC, na instalação. Sem nada contra o que conferir, o valor da filial passa direto;
     * consultar a tabela ausente derrubaria o step com "Table 'matriz.pagamento' doesn't exist".
     */
    private static String seExistir(UnificadorContexto ctx, String tab, String expr, String padrao) {
        if (!ctx.temTabelaNaMatriz(tab)) return expr;
        return "IFNULL((SELECT r.id FROM " + tabela(ctx.getSchemaMatriz(), tab) + " r "
             + "WHERE r.id = " + expr + "), " + padrao + ")";
    }
}

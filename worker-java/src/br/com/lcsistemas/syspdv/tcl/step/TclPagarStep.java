package br.com.lcsistemas.syspdv.tcl.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.*;
import java.util.Map;

/**
 * TCL ERP ({@code fin_parcela_pagar} + {@code fin_lancamento_pagar}) → {@code lc_sistemas.pagar}.
 *
 * <p><b>O fornecedor vem por {@code fornecedor.ID}, não por nome nem por {@code pessoa.ID}.</b>
 * Medido na base real em 18/11/2026, e é o achado que mais pesa neste sistema:
 * {@code fin_lancamento_pagar.ID_FORNECEDOR} casa com {@code fornecedor.ID} nos 4.150
 * lançamentos, e todos eles têm a pessoa correspondente com {@code FORNECEDOR = 'S'}.
 * Lido como {@code pessoa.ID} — que é o que o script do setor faz — o número também casa, mas
 * só <b>1.119</b> apontam para alguém que é fornecedor de verdade: os outros <b>3.031</b> caem
 * em pessoas que não são fornecedor, e <b>2.594 deles vão parar no "VENDEDOR PADRÃO"</b>.
 * Como esse não existe no cadastro de fornecedor do LC, o script os descartaria em silêncio e
 * entregaria a migração com um terço do contas a pagar faltando.
 *
 * <p><b>Aviso sobre o conteúdo, não sobre o código.</b> As <b>8.684</b> parcelas estão
 * <b>todas</b> com status ABERTO e {@code VALOR_PAGO} = 0 — somando <b>R$ 3.873.522,79</b>,
 * com 4.736 vencidas há mais de dois anos. Não existe baixa em lugar nenhum da origem: a
 * tabela {@code fin_parcela_pagamento}, que é onde o pagamento moraria, está <b>vazia</b>
 * (0 linhas), enquanto o lado do receber tem 972 recebimentos gravados. A leitura mais
 * provável é que a loja nunca usou o módulo de pagar — mas isso é conversa com o cliente, não
 * decisão do migrador. Migramos o que a origem afirma, e o log diz o total em alto e bom som
 * para o operador conferir antes de entregar.
 */
public class TclPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        Map<Integer, Integer> mapaForn = (Map<Integer, Integer>) ctx.get("mapaFornecedorTcl");
        if (mapaForn == null) {
            throw new MigracaoException(getNome(),
                "O mapa de fornecedores não chegou — rode o FornecedorStep antes do PagarStep.");
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        int ins = 0, ign = 0, err = 0;
        double soma = 0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT p.ID, p.ID_FIN_LANCAMENTO_PAGAR AS lanc, p.NUMERO_PARCELA, "
                + "       p.NUMERO_DOCUMENTO, p.DATA_EMISSAO, p.DATA_VENCIMENTO, p.VALOR, "
                + "       l.ID_FORNECEDOR, "
                + "       (SELECT COUNT(*) FROM tclerp.fin_parcela_pagar x "
                + "         WHERE x.ID_FIN_LANCAMENTO_PAGAR = p.ID_FIN_LANCAMENTO_PAGAR) AS total_parc "
                + "FROM tclerp.fin_parcela_pagar p "
                + "INNER JOIN tclerp.fin_lancamento_pagar l ON l.ID = p.ID_FIN_LANCAMENTO_PAGAR "
                + "ORDER BY p.ID");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_usuario, id_empresa, id_pagamento, id_planocontas, "
                + "id_fornecedor, id_contamovimento, tipo, status, documento, numero_nf, lancamento, "
                + "emissao, vencimento, parcela, valor_original, valor, valor_desc, valor_pag, "
                + "data_pag, juros_pag, multa_pag, multa, juros, agencia, conta, conciliado, "
                + "numero_cheque, numero_boleto, historico, valor_arec, obs) "
                + "VALUES (1,1,46,108,?,1,'FP','CA',?,?,?,?,?,?,?,?,0.000,0.000,"
                + "        NULL,0.000,0.000,0.000,0.000,'','','','','',?,0.000,'')");

            String hoje = new Date(System.currentTimeMillis()).toString();

            while (rs.next()) {
                int    idParc = rs.getInt("ID");
                int    codFor = rs.getInt("ID_FORNECEDOR");
                double valor  = numBR(rs, "VALOR");

                Integer idForn = mapaForn.get(codFor);
                if (idForn == null) { ign++; continue; }

                Date emissao = safeGetDate(rs, "DATA_EMISSAO");
                Date vencto  = safeGetDate(rs, "DATA_VENCIMENTO");
                String lanc  = emissao != null ? emissao.toString() : hoje;
                int nParc    = rs.getInt("NUMERO_PARCELA");
                int totParc  = Math.max(rs.getInt("total_parc"), nParc > 0 ? nParc : 1);

                try {
                    pst.setInt(1, idForn);
                    pst.setString(2, fit(String.valueOf(rs.getInt("lanc")), 20));
                    pst.setString(3, fit(s(rs.getString("NUMERO_DOCUMENTO")), 12));
                    pst.setString(4, lanc);
                    pst.setString(5, lanc + " 00:00:00");
                    if (vencto != null) pst.setDate(6, vencto); else pst.setNull(6, Types.DATE);
                    pst.setString(7, fit((nParc > 0 ? nParc : 1) + "/" + totParc, 6));
                    pst.setDouble(8, valor);
                    pst.setDouble(9, valor);
                    pst.setString(10, "MIGRACAO TCL: " + hoje + " · parcela de origem " + idParc);
                    pst.executeUpdate();
                    ins++; soma += valor;
                } catch (SQLException e) {
                    LOG.warning("[TclPagarStep] parcela=" + idParc + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar parcela=" + idParc + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) {
                    try { my.commit(); } catch (SQLException ignored) { /* segue */ }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fin_parcela_pagar: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info(String.format("[TclPagarStep] %d parcela(s) migrada(s), somando R$ %.2f."
            + " A origem nao tem NENHUMA baixa de pagamento (fin_parcela_pagamento esta vazia):"
            + " tudo isto vai para o LC como conta em aberto. CONFIRME com o cliente.",
            ins, soma));

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback TclPagarStep");
    }
}

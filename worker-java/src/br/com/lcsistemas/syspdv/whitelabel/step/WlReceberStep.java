package br.com.lcsistemas.syspdv.whitelabel.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.whitelabel.EsquemaWhitelabel;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.util.Map;

/**
 * C000049 (RECEBER) → lc_sistemas.receber, em dois conjuntos, como o script:
 * <ul>
 *   <li><b>abertas</b> ({@code valor_atual > 0 AND situacao = 1}): status 'CA', valor recebido 0;</li>
 *   <li><b>pagas</b> ({@code valor_pago > 0 AND situacao = 2}): status 'CR', com data e juros.</li>
 * </ul>
 * O que não é nem uma nem outra fica de fora — são títulos cancelados ou sem saldo, que entrariam
 * no LC como cobrança indevida.
 *
 * <p>Título aberto de cliente não encontrado vai para o cliente padrão (id 1) em vez de sumir:
 * dinheiro a receber que desaparece na migração é o erro que o cliente percebe primeiro. Já um
 * título PAGO sem cliente é só histórico, e esse é descartado.
 */
@SuppressWarnings("unchecked")
public class WlReceberStep extends WlStepBase {

    private static final int ID_PAGAMENTO_ABERTA = 6;
    private static final int ID_PAGAMENTO_PAGA   = 1;
    private static final int ID_CLIENTE_FALLBACK = 1;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        EsquemaWhitelabel esq = esquema(ctx);

        if (!esq.temTabela(EsquemaWhitelabel.T_RECEBER)) {
            LOG.warning("[Whitelabel] C000049 (RECEBER) não existe nesta base — contas a receber não migradas.");
            contarInseridos(ctx, 0);
            return;
        }

        Map<Integer, Integer> mapaCli = (Map<Integer, Integer>) ctx.get(WlClienteStep.CHAVE_MAPA);
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.warning("[Whitelabel] nenhum cliente migrado — contas a receber ficariam sem dono; step pulado.");
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        final String T = EsquemaWhitelabel.T_RECEBER;
        String sel = EsquemaWhitelabel.lista(
            esq.texto (T, "r_cliente",  "codcliente", "cod_cliente", "cliente"),
            esq.numero(T, "r_atual",    "valor_atual", "valor_saldo", "saldo"),
            esq.numero(T, "r_pago",     "valor_pago", "valorpago"),
            esq.numero(T, "r_original", "valor_original", "valor"),
            esq.numero(T, "r_juros",    "valor_juros", "juros"),
            esq.texto (T, "r_situacao", "situacao", "status"),
            esq.texto (T, "r_documento","documento", "numero_documento"),
            esq.data  (T, "r_emissao",  "data_emissao", "dataemissao", "emissao"),
            esq.data  (T, "r_venc",     "data_vencimento", "datavencimento", "vencimento"),
            esq.data  (T, "r_pagto",    "data_pagamento", "datapagamento", "dt_pagamento"),
            esq.texto (T, "r_venda",    "codvenda", "cod_venda"),
            esq.texto (T, "r_tipo",     "tipo"),
            esq.texto (T, "r_cupom",    "numero_cupom", "cupom", "ncupom"));

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT " + sel + " FROM " + esq.tabela(T));
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, " +
                "id_operador, id_pagamento, id_planocontas, id_contamovimento, id_convenio, tipo, status, documento, " +
                "n_documento, lancamento, emissao, vencimento, parcela, valor_original, valor_rec, data_rec, " +
                "juros_rec, multa_rec, retencao_rec, valor_arec, valor_desconto, agencia, conta, conciliado, " +
                "numero_cheque, numero_boleto, historico, obs) " +
                "VALUES (?, 1, 1, 1, 1, 1, ?, 28, 1, 0, 'FD', ?, ?, '', ?, ?, ?, '1/1', ?, ?, ?, ?, " +
                "0, 0, 0, 0, '', '', '', '', '', ?, ?)");

            String hoje = new Date(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();
            String historico = "MIGRACAO " + esq.marca().toUpperCase() + ": " + hoje;

            while (rs.next()) {
                int situacao = iCol(rs, "r_situacao");
                double valorAtual = dCol(rs, "r_atual");
                double valorPago  = dCol(rs, "r_pago");
                boolean aberta = valorAtual > 0 && situacao == 1;
                boolean paga   = valorPago > 0 && situacao == 2;
                if (!aberta && !paga) { ign++; continue; }

                int cliCod = iCol(rs, "r_cliente");
                Integer idCli = mapaCli.get(cliCod);
                if (idCli == null) {
                    if (aberta) idCli = Integer.valueOf(ID_CLIENTE_FALLBACK);
                    else { ign++; continue; }
                }

                Date dEmis = safeGetDate(rs, "r_emissao");
                Date dVen  = safeGetDate(rs, "r_venc");
                Date dPag  = safeGetDate(rs, "r_pagto");
                String lancamento = dEmis != null ? dEmis.toString() : hoje;

                String obs = "COD VENDA: " + sCol(rs, "r_venda") + "\nTIPO: " + sCol(rs, "r_tipo")
                           + "\nCUPOM: " + sCol(rs, "r_cupom");

                try {
                    pst.setInt(1, idCli.intValue());
                    pst.setInt(2, aberta ? ID_PAGAMENTO_ABERTA : ID_PAGAMENTO_PAGA);
                    pst.setString(3, aberta ? "CA" : "CR");
                    pst.setString(4, fit(sCol(rs, "r_documento"), 20));
                    pst.setString(5, lancamento);
                    pst.setString(6, lancamento + " " + horaNow);
                    if (dVen != null) pst.setDate(7, dVen); else pst.setNull(7, Types.DATE);
                    pst.setDouble(8, aberta ? valorAtual : valorOriginalPaga(rs, valorPago));
                    pst.setDouble(9, aberta ? 0 : valorPago);
                    if (aberta) {
                        pst.setNull(10, Types.DATE);
                        pst.setDouble(11, 0);
                    } else {
                        if (dPag != null) pst.setDate(10, dPag); else pst.setDate(10, Date.valueOf(hoje));
                        pst.setDouble(11, dCol(rs, "r_juros"));
                    }
                    pst.setString(12, historico);
                    pst.setString(13, obs);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    err++; guardarAmostraErro(ctx, "receber cli=" + cliCod + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000049 (RECEBER): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    /** Valor original do título pago; sem a coluna na origem, o próprio valor pago. */
    private static double valorOriginalPaga(ResultSet rs, double valorPago) {
        double v = dCol(rs, "r_original");
        return v > 0 ? v : valorPago;
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback ReceberStep");
    }
}

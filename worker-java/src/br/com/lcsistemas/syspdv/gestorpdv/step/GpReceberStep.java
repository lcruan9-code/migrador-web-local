package br.com.lcsistemas.syspdv.gestorpdv.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * GESTOR PDV ({@code vendas} no fiado) &rarr; {@code lc_sistemas.receber}.
 *
 * <p>Não existe tabela de contas a receber: o que o cliente deve é a <b>venda fiado ainda não
 * quitada</b> — {@code is_credit_sale = 1} e {@code is_pago_total = 0}, fora as excluídas
 * ({@code excluida_em}). O valor do título é o que falta: {@code total - valor_pago} (61 das 95
 * vendas em aberto da base de referência têm pagamento parcial, então usar o total cobraria a
 * mais).
 *
 * <p><b>Vencimento.</b> A origem não tem: fiado de loja de bairro não tem data combinada. O
 * título entra vencido na data da venda — que é a verdade da dívida e é como o dono do sistema
 * a enxerga. Emissão e vencimento saem os dois de {@code vendas.data}.
 */
public class GpReceberStep extends StepBase {

    private static final int ID_PAGAMENTO_GP   = 6;
    private static final int ID_PLANOCONTAS_GP = 29;
    private static final int ID_CONTAMOV_GP    = 1;
    private static final int ID_CONVENIO_GP    = 1;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection sq = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<String, Integer> mapaCliente = GpProdutoStep.mapaTexto(ctx, GpClienteStep.CHAVE_MAPA);
        String historico = "MIGRACAO GESTOR PDV: " + GpUtil.hoje();

        int ins = 0, ign = 0, err = 0, semCliente = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = sq.createStatement();
            rs = st.executeQuery(
                "SELECT cliente_id, cliente_nome, total, valor_pago, data "
                + "FROM vendas WHERE is_credit_sale = 1 AND is_pago_total = 0 "
                + "AND excluida_em IS NULL");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber("
                + "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, "
                + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
                + "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, "
                + "valor_original, valor_rec, data_rec, juros_rec, multa_rec, valor_arec, "
                + "valor_desconto, agencia, conta, conciliado, numero_cheque, numero_boleto, "
                + "historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_COBRADOR + ", "
                + ID_VENDEDOR + ", " + ID_OPERADOR + ", "
                + ID_PAGAMENTO_GP + ", " + ID_PLANOCONTAS_GP + ", "
                + ID_CONTAMOV_GP + ", " + ID_CONVENIO_GP + ", "
                + "'FD', 'CA', '00', '', ?, ?, ?, '1/1', "
                + "?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, ?)");

            while (rs.next()) {
                String idOrigem = GpUtil.txt(rs.getString("cliente_id"));
                Integer idCliente = idOrigem.isEmpty() ? null : mapaCliente.get(idOrigem);
                if (idCliente == null) { semCliente++; ign++; continue; }

                double falta = numBR(rs, "total") - numBR(rs, "valor_pago");
                if (falta <= 0) { ign++; continue; }

                String data = GpUtil.data(rs, "data");
                if (data == null) data = GpUtil.hoje();
                String obs = "VENDA FIADO DE " + GpUtil.txt(rs.getString("cliente_nome"))
                           + " | " + historico;

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, data);
                    pst.setString(3, data + " 00:00:00");
                    pst.setString(4, data);
                    pst.setDouble(5, falta);
                    pst.setString(6, historico);
                    pst.setString(7, fit(obs, 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[GpReceberStep] cliente=" + idOrigem + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber cliente=" + idOrigem + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo vendas: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semCliente > 0) {
            LOG.warning("[GpReceberStep] " + semCliente
                + " venda(s) no fiado sem cliente correspondente — nao migradas.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

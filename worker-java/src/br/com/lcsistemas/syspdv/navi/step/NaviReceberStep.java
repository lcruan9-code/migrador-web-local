package br.com.lcsistemas.syspdv.navi.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * NAVI ({@code conta_pagar_receber}) &rarr; {@code lc_sistemas.receber}.
 *
 * <p>SCRIPT: entra o título <b>em aberto</b> — sem nenhuma linha em
 * {@code recebimento_pagamento} (o script marca {@code pago='S'} nos que têm e depois filtra
 * {@code pago is null}), não deletado, {@code positiva_negativa = 1} e com cliente.
 *
 * <p><b>Emissão.</b> A conta não guarda emissão; ela vem da venda que originou o título
 * ({@code venda.data_hora_finalizada}, só de venda não deletada). Sem venda, cai no próprio
 * vencimento — um título precisa de data para o LC aceitar.
 *
 * <p><b>Parcela.</b> O documento chega como {@code 001.2751-1/1}; a parcela é o que vem depois
 * do último hífen ({@code substring_index(documento,"-",-1)}), e {@code 1/1} quando o documento
 * não traz.
 *
 * <p><b>Cliente.</b> O script casa por nome com a tabela já migrada; aqui o vínculo é pelo
 * {@code id_cliente} da origem, que é o que o mapa do ClienteStep guarda — nome igual em dois
 * clientes não embaralha título.
 */
public class NaviReceberStep extends StepBase {

    /** SCRIPT: ids fixos do bloco de receber. */
    private static final int ID_PAGAMENTO_NAVI   = 6;
    private static final int ID_PLANOCONTAS_NAVI = 29;
    private static final int ID_CONTAMOV_NAVI    = 1;
    private static final int ID_CONVENIO_NAVI    = 1;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection sq = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<String, Integer> mapaCliente =
            NaviProdutoStep.mapaTexto(ctx, NaviClienteStep.CHAVE_MAPA);
        String historico = "MIGRACAO NAVI: " + NaviUtil.hoje();

        int ins = 0, ign = 0, err = 0, semCliente = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = sq.createStatement();
            rs = st.executeQuery(
                "SELECT r.id_cliente, r.documento, r.vencimento, r.valor, v.data_hora_finalizada "
                + "FROM conta_pagar_receber r "
                + "LEFT JOIN venda v ON v.id_venda = r.id_venda "
                + "AND v.data_hora_deletado IS NULL "
                + "WHERE r.data_hora_deletado IS NULL AND r.positiva_negativa = 1 "
                + "AND r.id_cliente IS NOT NULL AND NOT EXISTS (SELECT 1 FROM recebimento_pagamento p "
                + "WHERE p.id_conta_pagar_receber = r.id_conta_pagar_receber)");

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
                + ID_PAGAMENTO_NAVI + ", " + ID_PLANOCONTAS_NAVI + ", "
                + ID_CONTAMOV_NAVI + ", " + ID_CONVENIO_NAVI + ", "
                + "'FD', 'CA', '00', ?, ?, ?, ?, ?, "
                + "?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, ?)");

            while (rs.next()) {
                String idCli = NaviUtil.txt(rs.getString("id_cliente"));
                Integer idCliente = idCli.isEmpty() ? null : mapaCliente.get(idCli);
                if (idCliente == null) { semCliente++; ign++; continue; }

                String documento  = NaviUtil.txt(rs.getString("documento"));
                String vencimento = NaviUtil.data(rs, "vencimento");
                String emissao    = NaviUtil.data(rs, "data_hora_finalizada");
                if (emissao == null) emissao = vencimento != null ? vencimento : NaviUtil.hoje();

                try {
                    pst.setString(1, fit(documento, 20));
                    pst.setString(2, emissao);
                    pst.setString(3, emissao + " " + NaviUtil.horaAgora());
                    pst.setString(4, vencimento);
                    pst.setString(5, fit(parcela(documento), 10));
                    pst.setDouble(6, numBR(rs, "valor"));
                    pst.setString(7, historico);
                    pst.setString(8, historico);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NaviReceberStep] documento=" + documento + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber doc=" + documento + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo conta_pagar_receber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semCliente > 0) {
            LOG.warning("[NaviReceberStep] " + semCliente
                + " titulo(s) em aberto sem cliente correspondente — nao migrados.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** SCRIPT: {@code if(documento not like '%/%','1/1',substring_index(documento,"-",-1))}. */
    static String parcela(String documento) {
        String d = NaviUtil.txt(documento);
        if (d.indexOf('/') < 0) return "1/1";
        int corte = d.lastIndexOf('-');
        String p = corte >= 0 ? d.substring(corte + 1).trim() : d;
        return p.isEmpty() ? "1/1" : p;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

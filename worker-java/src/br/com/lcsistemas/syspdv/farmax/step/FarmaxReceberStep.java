package br.com.lcsistemas.syspdv.farmax.step;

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
 * FARMAX ({@code CONTAS_RECEBER}) → {@code lc_sistemas.receber}.
 *
 * <p>SCRIPT: entra só o que tem saldo ({@code where vl_saldo > 0.0}) e só quando o cliente foi
 * encontrado ({@code and id_cliente is not null}) — título sem dono vira cobrança órfã no LC.
 * O valor migrado é o {@code vl_saldo} (o que falta receber), não o valor original do título.
 *
 * <p>{@code documento = ifnull(cd_venda,'00')} e {@code n_documento = ifnull(documento,'')}; a
 * obs junta nota fiscal, histórico, nosso número e observação da origem.
 *
 * <p>Os ids fixos (pagamento 6, plano de contas 28, conta movimento 1, convênio 0) são os do
 * SCRIPT deste sistema.
 */
public class FarmaxReceberStep extends StepBase {

    private static final int ID_PAGAMENTO_FARMAX   = 6;
    private static final int ID_PLANOCONTAS_FARMAX = 28;
    private static final int ID_CONTAMOV_FARMAX    = 1;
    private static final int ID_CONVENIO_FARMAX    = 0;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<Integer, Integer> mapaCliente = ctx.getMapaCliente();
        String historico = "Migracao: " + FarmaxUtil.hoje();

        int ins = 0, ign = 0, err = 0, semCliente = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CD_CLIENTE, CD_VENDA, DOCUMENTO, DT_LANCAMENTO, DT_VENCIMENTO, VL_SALDO, "
                + "NOTA_FISCAL, HISTORICO, NOSSO_NUMERO, OBSERVACAO "
                + "FROM CONTAS_RECEBER WHERE VL_SALDO > 0");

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
                + ID_PAGAMENTO_FARMAX + ", " + ID_PLANOCONTAS_FARMAX + ", "
                + ID_CONTAMOV_FARMAX + ", " + ID_CONVENIO_FARMAX + ", "
                + "'FD', 'CA', ?, ?, ?, ?, ?, '1/1', "
                + "?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, ?)");

            while (rs.next()) {
                Integer codigo = FarmaxUtil.codigoInt(rs.getString("CD_CLIENTE"));
                Integer idCliente = codigo == null ? null : mapaCliente.get(codigo);
                if (idCliente == null) { semCliente++; ign++; continue; }

                String lancamento = FarmaxUtil.data(rs, "DT_LANCAMENTO");
                String cdVenda = FarmaxUtil.txt(rs.getString("CD_VENDA"));

                StringBuilder obs = new StringBuilder();
                obs.append("Nota Fiscal: ").append(FarmaxUtil.txt(rs.getString("NOTA_FISCAL")))
                   .append("\nHistorico: ").append(FarmaxUtil.txt(rs.getString("HISTORICO")))
                   .append("\nNosso Numero: ").append(FarmaxUtil.txt(rs.getString("NOSSO_NUMERO")))
                   .append("\nObs: ").append(FarmaxUtil.txt(rs.getString("OBSERVACAO")));

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(cdVenda.isEmpty() ? "00" : cdVenda, 20));
                    pst.setString(3, fit(FarmaxUtil.txt(rs.getString("DOCUMENTO")), 20));
                    pst.setString(4, lancamento);
                    // SCRIPT: emissao = concat(date(dt_lancamento),' ',time(now()))
                    pst.setString(5, lancamento == null ? FarmaxUtil.agora()
                                                       : lancamento + " " + FarmaxUtil.horaAgora());
                    pst.setString(6, FarmaxUtil.data(rs, "DT_VENCIMENTO"));
                    pst.setDouble(7, numBR(rs, "VL_SALDO"));
                    pst.setString(8, historico);
                    pst.setString(9, obs.toString());
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[FarmaxReceberStep] cliente=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber cliente=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 1000 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CONTAS_RECEBER: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semCliente > 0) {
            LOG.warning("[FarmaxReceberStep] " + semCliente
                + " titulo(s) com saldo sem cliente correspondente — nao migrados (regra do script).");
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

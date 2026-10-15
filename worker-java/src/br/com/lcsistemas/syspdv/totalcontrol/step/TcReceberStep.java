package br.com.lcsistemas.syspdv.totalcontrol.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * TOTAL CONTROL ({@code RECEBER}) &rarr; {@code lc_sistemas.receber} (títulos EM ABERTO).
 *
 * <p>O sistema separa aberto de baixado em DUAS tabelas: o que foi recebido migra para a
 * {@code BAIXARECEBER} (363.696 linhas na base de referência). Estar na {@code RECEBER} já é
 * estar em aberto — a {@code DATABAIXA} dali é só uma marca que o sistema às vezes grava.
 *
 * <p><b>O balcão não entra.</b> Na base de referência os 168.912 títulos sem baixa são TODOS
 * {@code CLIENTE = 'BALCÃO'} com {@code FKCLIENTE} vazio, e o documento tem a cara de
 * {@code P11000004/CAR-1/-1(VISA)}: é liquidação de cartão de 2017, não dívida de ninguém.
 * Migrar isso encheria o contas a receber do cliente com 168 mil cobranças que não existem.
 * Vale a regra de sempre — sem dono no cadastro, o título fica de fora.
 */
public class TcReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(TcUtil.MAPA_CLIENTE);
        Map<String, Integer> mapaCli = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.info("[TcReceberStep] nenhum cliente no cadastro — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, "
                + "id_vendedor, id_operador, id_pagamento, id_planocontas, id_contamovimento, "
                + "id_convenio, tipo, status, documento, n_documento, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor_rec, data_rec, juros_rec, "
                + "multa_rec, valor_arec, valor_desconto, agencia, conta, conciliado, "
                + "numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_COBRADOR + ", "
                + ID_VENDEDOR + ", " + ID_OPERADOR + ", " + ID_PAGAMENTO_REC + ", "
                + ID_PLANOCONTAS_REC + ", " + ID_CONTAMOV_REC + ", " + ID_CONVENIO + ", "
                + "'FD', 'CA', '00', ?,?,?,?,?,?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, "
                + "'', '', '', '', '', ?, ?)");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery("SELECT DOCUMENTO, CLIENTE, FKCLIENTE, DTLANCA, VENCI, VALOR, "
                               + "TOTAL, VALORPAGO, NUMPARC, TOTPARC, DESCRICAO, CANCELADO, "
                               + "DATABAIXA FROM RECEBER");
            while (rs.next()) {
                if ("S".equalsIgnoreCase(TcUtil.txt(rs, "CANCELADO"))) { ign++; continue; }
                if (TcUtil.data(rs, "DATABAIXA") != null) { ign++; continue; }

                String codCli = TcUtil.txt(rs, "FKCLIENTE");
                Integer idCliente = codCli.isEmpty() ? null : mapaCli.get(codCli);
                if (idCliente == null) {
                    // Balcao (cartao) ou cliente que nao entrou: sem dono, o titulo nao vai.
                    ign++;
                    continue;
                }

                String emissao = TcUtil.data(rs, "DTLANCA");
                if (emissao == null) emissao = hoje;
                String vencimento = TcUtil.data(rs, "VENCI");
                if (vencimento == null) vencimento = emissao;

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(TcUtil.txt(rs, "DOCUMENTO"), 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(parcela(TcUtil.txt(rs, "NUMPARC"),
                                                 TcUtil.txt(rs, "TOTPARC")), 6));
                    pst.setDouble(7, saldo(rs));
                    pst.setString(8, fit(TcUtil.txt(rs, "DESCRICAO"), 100));
                    pst.setString(9, "MIGRACAO TOTAL CONTROL: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "receber " + TcUtil.txt(rs, "DOCUMENTO")
                        + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando receber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (ign > 0) {
            LOG.info("[TcReceberStep] " + ign + " titulo(s) de fora: balcao/cartao, cancelado"
                   + " ou cliente sem cadastro.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O que ainda falta receber: o título menos o que já entrou. */
    static double saldo(ResultSet rs) {
        double valor = TcUtil.num(rs, "TOTAL");
        if (valor <= 0) valor = TcUtil.num(rs, "VALOR");
        double pago = TcUtil.num(rs, "VALORPAGO");
        double resta = valor - pago;
        return resta > 0 ? resta : valor;
    }

    /** A parcela vem partida em duas colunas: {@code NUMPARC} de {@code TOTPARC}. */
    static String parcela(String num, String tot) {
        String n = (num == null ? "" : num).replaceAll("[^0-9]", "").replaceFirst("^0+", "");
        String t = (tot == null ? "" : tot).replaceAll("[^0-9]", "").replaceFirst("^0+", "");
        if (n.isEmpty()) return "1/1";
        if (t.isEmpty()) return n + "/" + n;
        return n + "/" + t;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

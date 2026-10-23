package br.com.lcsistemas.syspdv.raiol.step;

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
 * RAIOL SISTEMAS ({@code CRECEBER}) &rarr; {@code lc_sistemas.receber} (títulos EM ABERTO).
 *
 * <p>Em aberto é o que não tem {@code DATA_RECEBIMENTO} — o filtro do script, e o valor é o
 * {@code VL_RESTANTE}, o saldo que falta.
 *
 * <p><b>Na base de referência a {@code CRECEBER} está vazia</b>: 0 linhas, a fruteira não
 * vende fiado. O step roda e traz zero; numa base com crediário ele traz.
 *
 * <p>Sem dono no cadastro o título fica de fora ({@code where r.id_cliente is not null} no
 * script): o LC não tem a quem cobrar. A ligação é {@code FKCLIENTE} &rarr; o código que o
 * {@link RsClienteStep} guardou em {@code numero_cartao}.
 */
public class RsReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(RsUtil.MAPA_CLIENTE);
        Map<String, Integer> mapaCli = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.info("[RsReceberStep] nenhum cliente no cadastro — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0, semDono = 0;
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
                // 10 interrogacoes: id_cliente, n_documento, lancamento, emissao, vencimento,
                // parcela, valor_original, valor_desconto, historico e obs.
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_COBRADOR + ", "
                + ID_VENDEDOR + ", " + ID_OPERADOR + ", " + ID_PAGAMENTO_REC + ", "
                + ID_PLANOCONTAS_REC + ", " + ID_CONTAMOV_REC + ", " + ID_CONVENIO + ", "
                + "'FD', 'CA', '00', ?,?,?,?,?,?, 0.000, NULL, 0.000, 0.000, 0.000, ?, "
                + "'', '', '', '', '', ?, ?)");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, FKCLIENTE, DOC, DATA, DTVENCIMENTO, VL_RESTANTE, DESCONTO, HISTORICO "
              + "FROM CRECEBER WHERE DATA_RECEBIMENTO IS NULL ORDER BY DTVENCIMENTO");

            while (rs.next()) {
                // O script manda o VL_RESTANTE, nao o VALOR: o saldo que falta, ja' descontado
                // o que foi recebido/pago em parte. Nos abertos desta base os dois sao iguais.
                double valor = RsUtil.num(rs, "VL_RESTANTE");
                if (valor <= 0) { ign++; continue; }

                String codigo = RsUtil.txt(rs, "FKCLIENTE");
                Integer idCliente = codigo.isEmpty() ? null : mapaCli.get(codigo);
                if (idCliente == null) { semDono++; ign++; continue; }

                String emissao = RsUtil.data(rs, "DATA");
                if (emissao == null) emissao = hoje;
                String vencimento = RsUtil.data(rs, "DTVENCIMENTO");
                if (vencimento == null) vencimento = emissao;
                String doc = RsUtil.txt(rs, "DOC");
                if (doc.isEmpty()) doc = RsUtil.txt(rs, "CODIGO");

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(doc, 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, "1/1");
                    pst.setDouble(7, valor);
                    pst.setDouble(8, RsUtil.num(rs, "DESCONTO"));
                    pst.setString(9, fit(RsUtil.txt(rs, "HISTORICO"), 100));
                    pst.setString(10, "MIGRADO DO SISTEMA RAIOL SISTEMAS: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "receber doc=" + doc + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando receber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semDono > 0) {
            LOG.info("[RsReceberStep] " + semDono + " titulo(s) sem cliente no cadastro do LC.");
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

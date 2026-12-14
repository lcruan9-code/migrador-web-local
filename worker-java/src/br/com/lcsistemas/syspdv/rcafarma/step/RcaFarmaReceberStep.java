package br.com.lcsistemas.syspdv.rcafarma.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Map;

/**
 * RCA FARMA {@code dbo.VendasCrediario} -> {@code lc_sistemas.receber}.
 *
 * <h3>Aceite MEDIDO contra a base real (14/12/2026)</h3>
 * <b>939 titulos, R$ 148.286,54, 111 clientes.</b> Em aberto e' {@code ValorRestante > 0}
 * com {@code Cancelado = 0}.
 *
 * <p><b>O relatorio do proprio RCA nao serve de gabarito — ele conta errado.</b> A planilha
 * "Contas a Receber Por Cliente" entregue com a base soma R$ 159.644,99. A diferenca de
 * R$ 11.358,45 esta' em 5 clientes, e so' neles: o relatorio junta {@code VendasCrediario}
 * com {@code VendasCrediarioRecebido} e soma o saldo <b>uma vez por recebimento</b>, de modo
 * que titulo parcialmente pago entra duas, tres ou quatro vezes. Reproduzindo essa conta no
 * banco da' exatamente R$ 159.644,99. Sao 5 titulos parcialmente pagos entre os abertos; os
 * outros 106 clientes batem ao centavo. Quem conferir pela planilha vai achar que faltou
 * dinheiro — nao faltou.
 *
 * <p><b>Cancelado nao migra:</b> ha' 938 titulos cancelados com saldo, R$ 99.407,83. Sao
 * dividas que a loja ja' baixou.
 *
 * <h3>Vencimento</h3>
 * A origem <b>nao tem coluna de vencimento</b> — tem {@code DataVenda} e
 * {@code DiasVencimento}. MEDIDO: {@code DiasVencimento} e' 30 nos 939 titulos em aberto (e
 * em 20.761 dos 20.762 da base inteira; um unico titulo, cancelado, tem -31). Por isso o
 * vencimento e' {@code DataVenda + DiasVencimento}, lido do dado. O script do setor chegava
 * ao mesmo numero somando 30 fixo, mas por chute — se o cliente seguinte usar outro prazo,
 * aqui acompanha e la' nao acompanharia.
 *
 * <p>Dias nao positivo cairia antes da emissao, o que nao e' vencimento: nesse caso vence na
 * propria emissao. Nao ocorre nos 939.
 */
public class RcaFarmaReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        @SuppressWarnings("unchecked")
        Map<String, Integer> mapaCliente =
            (Map<String, Integer>) ctx.get(RcaFarmaClienteStep.CHAVE_MAPA);
        if (mapaCliente == null || mapaCliente.isEmpty()) {
            throw new MigracaoException(getNome(),
                "mapa de clientes vazio: o ReceberStep depende do ClienteStep.");
        }

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd");
        String hoje = iso.format(new Date());

        int ins = 0, err = 0, semCliente = 0, semData = 0;
        double total = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT idVendasCrediario, idVendas, idCliente, DataVenda, "
                + "DiasVencimento, ValorRestante FROM " + RcaUtil.SCHEMA + ".VendasCrediario "
                + "WHERE ValorRestante > 0 AND Cancelado = 0 ORDER BY DataVenda, idVendasCrediario");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, "
                + "id_cobrador, id_vendedor, id_operador, id_pagamento, id_planocontas, "
                + "id_contamovimento, id_convenio, tipo, status, documento, n_documento, "
                + "lancamento, emissao, vencimento, parcela, valor_original, valor_rec, "
                + "data_rec, juros_rec, multa_rec, retencao_rec, valor_arec, valor_desconto, "
                + "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_COBRADOR + ", "
                + ID_VENDEDOR + ", " + ID_OPERADOR + ", " + ID_PAGAMENTO_REC + ", "
                + ID_PLANOCONTAS_REC + ", " + ID_CONTAMOV_REC + ", " + ID_CONVENIO + ", "
                + "'FD', 'CA', '00', ?,?,?,?, '1/1', ?, 0.000, NULL, 0.000, 0.000, 0.000, "
                + "0.000, 0.000, '', '', '', '', '', ?, ?)");

            while (rs.next()) {
                String idTitulo = RcaUtil.txt(rs.getString("idVendasCrediario"));
                Integer idCli   = mapaCliente.get(RcaUtil.txt(rs.getString("idCliente")));
                if (idCli == null) {
                    semCliente++;
                    guardarAmostraErro(ctx, "titulo " + idTitulo + " sem cliente migrado.");
                    continue;
                }

                Timestamp emissao = rs.getTimestamp("DataVenda");
                if (emissao == null) { semData++; contarIgnorados(ctx, 1); continue; }

                int dias = rs.getInt("DiasVencimento");
                if (rs.wasNull() || dias < 0) dias = 0;
                Calendar cal = Calendar.getInstance();
                cal.setTime(emissao);
                cal.add(Calendar.DAY_OF_MONTH, dias);

                String dEmissao = iso.format(emissao);
                double valor = rs.getDouble("ValorRestante");

                try {
                    pst.setInt(1, idCli.intValue());
                    pst.setString(2, fit(idTitulo, 15));
                    pst.setString(3, dEmissao);
                    pst.setString(4, dEmissao + " 00:00:00");
                    pst.setString(5, iso.format(cal.getTime()));
                    pst.setDouble(6, valor);
                    pst.setString(7, "Migracao RCA FARMA: " + hoje);
                    pst.setString(8, "CREDIARIO " + idTitulo
                        + " | VENDA " + RcaUtil.txt(rs.getString("idVendas")));
                    pst.executeUpdate();
                    total += valor;
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "receber " + idTitulo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.VendasCrediario: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[RcaFarmaReceberStep] " + ins + " titulos em aberto, total R$ "
            + String.format("%.2f", Double.valueOf(total)) + ", " + semCliente
            + " sem cliente, " + semData + " sem data de venda. Esperado nesta base: "
            + "939 titulos / R$ 148.286,54 / 111 clientes.");
        contarInseridos(ctx, ins);
        contarErros(ctx, err + semCliente);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback RcaFarmaReceberStep");
    }
}

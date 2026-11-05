package br.com.lcsistemas.syspdv.ourofarma.step;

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
 * VSM ({@code pendentes}) &rarr; {@code lc_sistemas.receber}.
 *
 * <h3>O que a origem chama de "em aberto"</h3>
 *
 * <p>O filtro é o do script do setor: {@code SALDO > 0 AND STATUS = 'A' AND
 * TIPOVENDA = 'P'}, e dá <b>1.167 títulos / R$ 51.074,11</b> nas 68.948 linhas da base de
 * referência. As três partes foram medidas uma a uma:
 *
 * <ul>
 *   <li>{@code STATUS}: 'L' (liquidado) em 67.767 e 'A' (aberto) em 1.181. <b>Esse filtro
 *       não corta nada</b> — saldo positivo e {@code 'A'} são exatamente o mesmo conjunto
 *       aqui. Fica no SQL porque é o que a origem declara, não porque muda o resultado;</li>
 *   <li>{@code TIPOVENDA}: 'P' em 67.004, 'C' em 1.937 e 'V' em 7. Este <b>corta 14 títulos,
 *       R$ 1.080,89</b>, todos de {@code TIPOVENDA='C'}. Confirmado com o operador em
 *       05/11/2026: migrar <b>só o 'P'</b>;</li>
 *   <li>7 títulos têm saldo <b>negativo</b> e ficam de fora pelo {@code > 0}.</li>
 * </ul>
 *
 * <p><b>Limitação registrada:</b> não há relatório de contas a receber em aberto do VSM para
 * servir de gabarito — o operador não tem. Os R$ 51.074,11 batem com a conta da origem, mas
 * <b>não foram conferidos contra o que o sistema antigo mostra ao lojista</b>. No SUPERNET
 * foi justamente um relatório desses que revelou um corte de um centavo que nenhum dado do
 * banco explicava.
 *
 * <p>Nenhum título é órfão: dos 1.167, zero têm {@code CODCLI} inexistente ou igual a zero.
 */
public class OurofarmaReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<Integer, Integer> mapaCli =
            (Map<Integer, Integer>) ctx.get(OurofarmaClienteStep.CHAVE_MAPA);
        if (mapaCli == null || mapaCli.isEmpty()) {
            throw new MigracaoException(getNome(),
                "O mapa de clientes esta vazio — o ClienteStep tem de rodar antes.");
        }
        String hoje = new java.text.SimpleDateFormat("dd/MM/yyyy")
            .format(new java.util.Date());

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT IDPENDENTE, IDVENDA, CODCLI, CUPOM, SALDO, "
                + OfUtil.dataSql("DATAHORAVENDA") + " AS LANCAMENTO, "
                + OfUtil.dataSql("DATAVENC") + " AS VENCIMENTO "
                + "FROM " + OfUtil.SCHEMA + ".pendentes "
                + "WHERE SALDO > 0 AND STATUS = 'A' AND TIPOVENDA = 'P' "
                + "ORDER BY IDPENDENTE");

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
                int idTitulo = rs.getInt("IDPENDENTE");
                int codCli = rs.getInt("CODCLI");
                Integer idCliente = mapaCli.get(Integer.valueOf(codCli));
                if (idCliente == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (CODCLI="
                        + codCli + ", titulo=" + idTitulo + ")");
                    ign++; continue;
                }

                String lancamento = rs.getString("LANCAMENTO");
                String vencimento = rs.getString("VENCIMENTO");
                if (lancamento == null) lancamento = vencimento;
                if (vencimento == null) vencimento = lancamento;

                try {
                    pst.setInt(1, idCliente.intValue());
                    // n_documento: o cupom da venda, que é o que o lojista reconhece. Quando
                    // não há cupom, o id da venda serve de referência.
                    String cupom = OfUtil.txt(rs.getString("CUPOM"));
                    pst.setString(2, fit(cupom.isEmpty()
                        ? String.valueOf(rs.getInt("IDVENDA")) : cupom, 15));
                    pst.setString(3, lancamento);
                    pst.setString(4, lancamento == null ? null : lancamento + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setDouble(6, numBR(rs, "SALDO"));
                    pst.setString(7, "Migracao VSM: " + hoje);
                    pst.setString(8, fit("IDVENDA: " + rs.getInt("IDVENDA"), 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[OurofarmaReceberStep] titulo=" + idTitulo + ": "
                        + e.getMessage());
                    guardarAmostraErro(ctx, "receber titulo=" + idTitulo + " -> "
                        + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo pendentes: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[OurofarmaReceberStep] " + ins + " titulos em aberto migrados ("
            + ign + " sem cliente, " + err + " com erro).");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

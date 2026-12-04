package br.com.lcsistemas.syspdv.pallas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.Map;

/**
 * PALLAS (saldo de correntista em {@code movimento}) → {@code lc_sistemas.receber}
 *
 * <h3>Não existe tabela de títulos a receber</h3>
 * A {@code titulo} do PALLAS é a tabela de títulos/boletos e chegou <b>vazia</b>
 * (AUTO_INCREMENT 3, zero linhas). Os tipos de movimento 10 "Crediario" e 12 "Rec.
 * Crediario" também têm <b>zero</b> lançamentos. O fiado desta loja é <b>conta corrente de
 * correntista</b>: tipo 2 "Correntista" (3.214 lançamentos, R$ 199.427,81), tipo 3 "Rec.
 * Correntista" (841, R$ 293.437,91) e tipo 13 "Dev. Correntista" (11). MEDIDO em 03/12/2026.
 *
 * <h3>Onde está o saldo</h3>
 * <b>{@code movimento.valor1} guarda o saldo acumulado DEPOIS do lançamento</b>, negativo
 * quando o cliente deve. Provado na sequência do cliente 202: lançamento de 512,98 com
 * {@code valor1} −512,98, depois 85,30 com −598,28 (= a soma), e o recebimento de 598,28
 * com {@code valor1} 0,00.
 *
 * <p>Então o saldo de hoje é o {@code valor1} do <b>último</b> movimento de conta corrente de
 * cada cliente. São 53 clientes com conta: <b>19 devedores (R$ 14.373,94)</b>, 26 zerados e
 * 8 credores. Somar lançamentos menos recebimentos daria 22 clientes e R$ 14.343,29 — bate
 * de perto, e a diferença é saldo anterior ao histórico guardado; vale o {@code valor1},
 * que é o número que o próprio PALLAS grava e mostra na tela.
 *
 * <h3>Um título por cliente</h3>
 * Decisão do operador em 03/12/2026. A conta corrente não tem vencimento, documento nem
 * parcela: é um saldo. Abrir um título por venda exigiria deduzir quais vendas foram pagas
 * (o PALLAS não marca), o que seria chute. O vencimento é a data do último movimento
 * daquele cliente — o título nasce vencido quando a dívida é velha, que é a verdade.
 *
 * <p>Só entra quem <b>deve</b>. Saldo credor não é a receber; e o maior deles é um cadastro
 * chamado "ewxcluir" com R$ 105.003,52, lixo da base que entraria como crédito inventado.
 *
 * <p>CONTRATO §5: o saldo devido mora em {@code valor_original}; o bloco da baixa e o
 * {@code valor_arec} vão zerados.
 */
public class PallasReceberStep extends StepBase {

    /** Abaixo de um centavo é arredondamento, não dívida. */
    private static final double MINIMO = 0.01;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<String, Integer> mapaCliente = PallasUtil.mapa(ctx, PallasClienteStep.CHAVE_MAPA);
        if (mapaCliente.isEmpty())
            LOG.warning("[PallasReceberStep] mapa de clientes vazio — nenhum título será migrado.");

        String stamp = new SimpleDateFormat("dd/MM/yyyy").format(new java.util.Date());

        int ins = 0, ign = 0, err = 0, semCliente = 0;
        double total = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            // o último movimento de conta corrente de cada cliente carrega o saldo em valor1
            rs = st.executeQuery(
                "SELECT m.cod_cli, m.valor1, m.dt_hr_rec, m.cod_tipo_mov "
                + "FROM movimento m "
                + "JOIN (SELECT cod_cli, MAX(cod_mov) AS ultimo FROM movimento "
                + "      WHERE cod_tipo_mov IN (2,3,13) AND cod_cli IS NOT NULL "
                + "      GROUP BY cod_cli) x ON x.ultimo = m.cod_mov "
                + "WHERE m.valor1 < " + (-MINIMO) + " "
                + "ORDER BY m.cod_cli");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber("
                + "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, "
                + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
                + "tipo, status, documento, n_documento, "
                + "lancamento, emissao, vencimento, parcela, "
                + "valor_original, valor_rec, data_rec, juros_rec, multa_rec, "
                + "retencao_rec, valor_arec, valor_desconto, "
                + "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?," + ID_EMPRESA + "," + ID_USUARIO + "," + ID_COBRADOR + ","
                + ID_VENDEDOR + "," + ID_OPERADOR + ", "
                + ID_PAGAMENTO_REC + "," + ID_PLANOCONTAS_REC + "," + ID_CONTAMOV_REC + ","
                + ID_CONVENIO + ", "
                + "'FD','CA','00',?, ?,?,?,'1/1', "
                + "?,0.000,NULL,0.000,0.000, 0.000,0.000,0.000, "
                + "'','','','','', ?,?)");

            while (rs.next()) {
                String cod = PallasUtil.s(rs.getString("cod_cli"));
                Integer idCliente = mapaCliente.get(cod);
                if (idCliente == null) {
                    // o devedor pode ser alguém que não é "cliente_cli = 1" — funcionário, por
                    // exemplo. Sem cadastro no LC não há onde pendurar o título.
                    guardarAmostraErro(ctx, "receber sem cliente migrado (cod_cli=" + cod + ")");
                    semCliente++; ign++; continue;
                }

                double saldo = PallasUtil.clamp(-rs.getDouble("valor1"));
                if (saldo < MINIMO) { ign++; continue; }

                Date dt = PallasUtil.safeGetDate(rs, "dt_hr_rec");

                try {
                    pst.setInt(1, idCliente);
                    pst.setString(2, fit(cod, 15));
                    if (dt != null) { pst.setDate(3, dt); pst.setDate(4, dt); pst.setDate(5, dt); }
                    else { pst.setNull(3, Types.DATE); pst.setNull(4, Types.DATE); pst.setNull(5, Types.DATE); }
                    pst.setDouble(6, saldo);
                    pst.setString(7, "MIGRACAO PALLAS: " + stamp);
                    pst.setString(8, "Saldo de conta corrente (correntista) do PALLAS, cod_cli "
                        + cod + ". Ultimo movimento tipo " + rs.getInt("cod_tipo_mov") + ".");
                    pst.executeUpdate();
                    ins++; total += saldo;
                } catch (SQLException e) {
                    LOG.warning("[PallasReceberStep] cod_cli=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber cod_cli=" + cod + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo movimento (correntista): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[PallasReceberStep] titulos=" + ins + " total=" + String.format("%.2f", total)
            + " ignorados=" + ign + " (sem cliente migrado=" + semCliente + ") erros=" + err);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback PallasReceberStep");
    }
}

package br.com.lcsistemas.syspdv.datacaixa.step;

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
 * DATACAIXA ({@code CREDITOS}) &rarr; {@code lc_sistemas.receber} (saldo devedor do cliente).
 *
 * <p><b>Aqui o fiado não são títulos — é conta corrente.</b> A tabela {@code CONTAS} guarda o
 * contas a receber e a pagar do caixa, mas no banco de referência <b>todas</b> as 1.963 linhas
 * já têm {@code DATA_PGTO}: não há título em aberto. O que o cliente deve está em
 * {@code CREDITOS}, uma conta corrente por pessoa — cada venda a prazo entra como débito e
 * cada pagamento como crédito.
 *
 * <p>O {@code VALOR_REAL} já vem com sinal (débito negativo, crédito positivo), então o saldo
 * é a soma dele. {@code EXCLUIDO = 'N'} tira o movimento que o operador apagou no DATACAIXA.
 * Quem fica com saldo negativo deve; saldo positivo é crédito a favor do cliente e <b>não</b>
 * vira título.
 *
 * <p><b>Um título por cliente</b>, com o saldo devedor. Não dá para repartir em parcelas: os
 * pagamentos da conta corrente não apontam para quais débitos quitaram, então dizer que esta
 * venda está aberta e aquela não seria invenção. Emissão e vencimento recebem a data do último
 * movimento — é quando o saldo foi fechado —, e a observação diz quantos movimentos formaram
 * aquele valor.
 *
 * <p>Confere com o relatório "Saldo da Conta Corrente - Clientes" que o cliente exporta: dos
 * 22 devedores, 21 batem ao centavo. O 22º ({@code nayra eduarda}, R$ 150,00) tem o único
 * pagamento marcado como excluído na origem — o relatório não o lista, mas pela conta da
 * própria tabela ele ainda deve.
 */
public class DcReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(DcClienteStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaCli = o instanceof Map ? (Map<Integer, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.warning("[DcReceberStep] mapa de clientes vazio — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new java.sql.Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT ID_EMPRESA, SUM(VALOR_REAL) AS SALDO, COUNT(*) AS MOVIMENTOS, "
                + "MAX(DATA) AS ULTIMA, MIN(DATA) AS PRIMEIRA "
                + "FROM CREDITOS WHERE EXCLUIDO = 'N' "
                + "GROUP BY ID_EMPRESA HAVING SUM(VALOR_REAL) < 0");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, "
                + "id_vendedor, id_operador, id_pagamento, id_planocontas, id_contamovimento, "
                + "id_convenio, tipo, status, documento, n_documento, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor_rec, data_rec, juros_rec, "
                + "multa_rec, retencao_rec, valor_arec, valor_desconto, agencia, conta, "
                + "conciliado, numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_COBRADOR + ", "
                + ID_VENDEDOR + ", " + ID_OPERADOR + ", " + ID_PAGAMENTO_REC + ", "
                + ID_PLANOCONTAS_REC + ", " + ID_CONTAMOV_REC + ", " + ID_CONVENIO + ", "
                + "'FD', 'CA', '00', '', ?,?,?, '1/1', ?, 0.000, NULL, 0.000, 0.000, 0.000, "
                + "0.000, 0.000, '', '', '', '', '', ?, ?)");

            while (rs.next()) {
                int idOrigem = rs.getInt("ID_EMPRESA");
                Integer idCliente = mapaCli.get(Integer.valueOf(idOrigem));
                if (idCliente == null) {
                    guardarAmostraErro(ctx, "saldo devedor sem cliente no cadastro (ID_EMPRESA="
                        + idOrigem + ")");
                    ign++; continue;
                }

                double saldo = Math.abs(numBR(rs, "SALDO"));
                if (saldo <= 0) { ign++; continue; }

                String ultima = DcUtil.data(rs, "ULTIMA");
                if (ultima == null) ultima = hoje;

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, ultima);                    // lancamento
                    pst.setString(3, ultima + " 00:00:00");      // emissao
                    pst.setString(4, ultima);                    // vencimento
                    pst.setDouble(5, saldo);
                    pst.setString(6, "Migracao DATACAIXA: " + hoje);
                    pst.setString(7, fit("SALDO DA CONTA CORRENTE EM " + ultima + " ("
                        + rs.getInt("MOVIMENTOS") + " movimento(s) desde "
                        + DcUtil.data(rs, "PRIMEIRA") + ")", 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[DcReceberStep] ID_EMPRESA=" + idOrigem + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber ID_EMPRESA=" + idOrigem + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CREDITOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

package br.com.lcsistemas.syspdv.hos.step;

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
 * HOS ({@code CREDIARIOS}) &rarr; {@code lc_sistemas.receber}.
 *
 * <h3>Aqui não existe título: existe lançamento</h3>
 *
 * <p>{@code CREDIARIOS} é um livro-caixa do fiado. Cada linha é um lançamento com um
 * {@code MOTIVO}, e o que o cliente deve é a diferença. Medido em 10/11/2026 nas 6.858
 * linhas: COMPRA 5.441 (R$ 146.609,74 de débito), PAGAMENTO 1.405 (R$ 64.855,87 de crédito),
 * RENEGOCIACAO 9, ESTORNO 2 e DESCONTO 1.
 *
 * <p>O saldo sai da regra do script do setor, confirmada pelo Ruan em 10/11/2026: para cada
 * linha de <b>COMPRA</b>, o débito menos a soma dos <b>PAGAMENTO</b> da mesma
 * {@code VENDA_ORIGEM}. O que sobra positivo vira título. <b>Esperado: 4.171 títulos,
 * R$ 81.949,55.</b>
 *
 * <p><b>O que essa regra deixa de fora, de propósito:</b> os créditos de RENEGOCIACAO
 * (R$ 652,24), o ESTORNO e o DESCONTO não entram na conta. Foi a opção escolhida por ser a
 * mesma das migrações anteriores do HOS — o número bate com o que o setor já entregou. Se
 * algum dia o cliente reclamar de cobrança renegociada, é aqui que se mexe.
 *
 * <p>Nenhuma compra de balcão existe em {@code CREDIARIOS} (medido), então excluir os três
 * cadastros de balcão no {@link HosClienteStep} não deixa título órfão.
 */
public class HosReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1",
            "reset AI receber");

        Map<String, Integer> mapaCliente = mapaDo(ctx, HosClienteStep.CHAVE_MAPA);
        String hoje = new java.text.SimpleDateFormat("dd/MM/yyyy")
            .format(new java.util.Date());

        int ins = 0, err = 0, quitados = 0, semCliente = 0;
        double total = 0.0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            /*
             * id_convenio = 0, e NÃO a constante ID_CONVENIO (=1) que os outros sistemas usam.
             *
             * Nos outros 68 sistemas o 1 é inofensivo porque `convenio` nasce vazia no
             * banco_novo.sql — 1 não é convênio nenhum. O HOS é o PRIMEIRO sistema que preenche
             * essa tabela: depois do HosConvenioStep, o id 1 passa a ser o primeiro convênio
             * migrado de verdade. Carimbar os títulos com ele atribuiria todo o fiado de balcão
             * a um convênio que não tem nada com aquilo. O script do setor também grava 0.
             */
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, "
                + "id_cobrador, id_vendedor, id_operador, id_pagamento, id_planocontas, "
                + "id_contamovimento, id_convenio, tipo, status, documento, n_documento, "
                + "lancamento, emissao, vencimento, parcela, valor_original, valor_rec, "
                + "data_rec, juros_rec, multa_rec, retencao_rec, valor_arec, valor_desconto, "
                + "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_COBRADOR + ", "
                + ID_VENDEDOR + ", " + ID_OPERADOR + ", " + ID_PAGAMENTO_REC + ", "
                + ID_PLANOCONTAS_REC + ", " + ID_CONTAMOV_REC + ", 0, "
                + "'FD', 'CA', ?, '', ?, ?, ?, '1/1', ?, 0.000, NULL, 0.000, 0.000, 0.000, "
                + "0.000, 0.000, '', '', '', '', '', ?, ?)");

            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT c.CLIENTE, c.CUPOM, c.VENDA_ORIGEM, c.DEBITO, c.DATA_HORA, "
                + "c.VENCIMENTO, "
                + "(SELECT COALESCE(SUM(p.CREDITO), 0) FROM CREDIARIOS p "
                + "  WHERE p.VENDA_ORIGEM = c.VENDA_ORIGEM AND p.MOTIVO = 'PAGAMENTO') AS PAGO "
                + "FROM CREDIARIOS c "
                + "WHERE c.MOTIVO = 'COMPRA' "
                + "ORDER BY c.VENDA_ORIGEM");

            while (rs.next()) {
                double saldo = arredondar(HosUtil.num(rs, "DEBITO") - HosUtil.num(rs, "PAGO"));
                if (saldo <= 0) { quitados++; continue; }

                String codCliente = HosUtil.numeroInteiro(rs, "CLIENTE");
                Integer idCliente = mapaCliente.get(codCliente);
                if (idCliente == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (cliente="
                        + codCliente + ", venda=" + HosUtil.numeroInteiro(rs, "VENDA_ORIGEM")
                        + ")");
                    semCliente++;
                    continue;
                }

                String cupom = HosUtil.numeroInteiro(rs, "CUPOM");
                if (cupom.isEmpty()) cupom = "00";

                java.sql.Timestamp emissao = rs.getTimestamp("DATA_HORA");
                if (emissao == null) emissao = new java.sql.Timestamp(System.currentTimeMillis());
                java.sql.Date vencimento = rs.getDate("VENCIMENTO");
                if (vencimento == null) vencimento = new java.sql.Date(emissao.getTime());

                try {
                    pst.setInt(1,     idCliente.intValue());
                    pst.setString(2,  fit(cupom, 20));
                    pst.setDate(3,    new java.sql.Date(emissao.getTime()));
                    pst.setTimestamp(4, emissao);
                    pst.setDate(5,    vencimento);
                    pst.setDouble(6,  saldo);
                    pst.setString(7,  "Migracao: " + hoje);
                    pst.setString(8,  "CUPOM: " + cupom + "\nVENDA: "
                        + HosUtil.numeroInteiro(rs, "VENDA_ORIGEM"));
                    pst.executeUpdate();
                    ins++;
                    total += saldo;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "receber cliente=" + codCliente + " venda="
                        + HosUtil.numeroInteiro(rs, "VENDA_ORIGEM") + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) {
                    try { my.commit(); } catch (SQLException ignored) { /* segue */ }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo CREDIARIOS: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[HosReceberStep] " + ins + " titulo(s) em aberto, somando "
            + arredondar(total) + " | " + quitados + " compra(s) ja quitada(s) | "
            + semCliente + " sem cliente no destino.");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, quitados + semCliente);
        contarErros(ctx, err);
    }

    private static double arredondar(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaDo(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return (o instanceof Map) ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

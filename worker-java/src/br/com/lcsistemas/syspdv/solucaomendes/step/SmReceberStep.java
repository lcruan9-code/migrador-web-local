package br.com.lcsistemas.syspdv.solucaomendes.step;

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
 * SOLUÇÃO MENDES ({@code CONTAS} do cliente) &rarr; {@code lc_sistemas.receber}
 * (títulos EM ABERTO).
 *
 * <p><b>Receber e pagar dividem a tabela {@code CONTAS}</b>, com saldo em {@code CON_SALDO},
 * baixa em {@code CON_BAIXA} e dono em {@code CLI_CODIGO}. Existe também um {@code CON_TIPO}
 * de uma posição, mas <b>o que separa os dois lados aqui é o tipo do dono</b>
 * ({@code CLIENTES.CLI_TIPO}): esse é o critério que a base confirma, enquanto o conteúdo do
 * {@code CON_TIPO} não pôde ser verificado (ver abaixo). Título de quem é cliente vira
 * receber; de quem é fornecedor vira pagar.
 *
 * <p><b>A base de referência não tem financeiro.</b> A {@code CONTAS} veio com <b>0 linhas</b>,
 * e não é dado escondido na venda: nenhuma das 1.038 vendas e nenhuma das 2.567 compras tem
 * crediário, nenhum cliente tem crédito ou vale, e {@code BXCONTAS}, {@code CHEQUES},
 * {@code BORDERO}, {@code CAIXA} e {@code DPA} estão todas vazias. A farmácia não usa o
 * módulo. O mapeamento sai da estrutura e <b>ainda não foi conferido contra dado de
 * cliente</b> — serve de norte para a próxima migração do SOLUÇÃO MENDES, e quando ela chegar
 * vale conferir os valores contra um relatório do cliente antes de entregar.
 *
 * <p>Em aberto é o que tem saldo e não tem baixa. Sem dono no cadastro, o título fica de fora —
 * regra de sempre.
 */
public class SmReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(SmUtil.MAPA_CLIENTE);
        Map<String, Integer> mapaCli = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.info("[SmReceberStep] nenhum cliente no cadastro — receber fica vazio.");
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
                + "'', '', '', ?, ?, ?, ?)");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(SmContas.CONSULTA + " AND c.CLI_TIPO = '"
                               + SmUtil.TIPO_CLIENTE + "'");

            while (rs.next()) {
                double saldo = SmContas.saldo(rs);
                if (saldo <= 0) { ign++; continue; }

                String codigo = SmUtil.txt(rs, "CLI_CODIGO");
                Integer idCliente = codigo.isEmpty() ? null : mapaCli.get(codigo);
                if (idCliente == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (doc="
                        + SmUtil.txt(rs, "CON_DOCUMENTO") + ", nome="
                        + SmUtil.txt(rs, "CLIENTE") + ")");
                    ign++; continue;
                }

                String emissao = SmUtil.data(rs, "CON_LANCTO");
                if (emissao == null) emissao = hoje;
                String vencimento = SmUtil.data(rs, "CON_VENCTO");
                if (vencimento == null) vencimento = emissao;

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(SmUtil.txt(rs, "CON_DOCUMENTO"), 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(SmContas.parcela(rs), 6));
                    pst.setDouble(7, saldo);
                    pst.setString(8, fit(SmUtil.txt(rs, "CHEQUE"), 20));
                    pst.setString(9, fit(SmUtil.txt(rs, "BOLETO"), 20));
                    pst.setString(10, fit(SmContas.historico(rs), 100));
                    pst.setString(11, "MIGRADO DO SISTEMA SOLUCAO MENDES: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "receber " + SmUtil.txt(rs, "CON_DOCUMENTO")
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
            LOG.info("[SmReceberStep] " + ign + " titulo(s) de fora: sem saldo ou sem cliente"
                   + " no cadastro.");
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

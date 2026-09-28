package br.com.lcsistemas.syspdv.sigecomplus.step;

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
 * SIGECOM PLUS ({@code venda} a prazo) &rarr; {@code lc_sistemas.receber}.
 *
 * <p>Não existe tabela de título: o que o cliente deve é a <b>venda com forma de pagamento a
 * prazo</b> — {@code lktippag = 2} ("Prazo" em {@code tipopag}) e {@code efetivada}. Atenção ao
 * tipo: {@code efetivada} é <b>boolean</b> no PostgreSQL (o script usa {@code = 1} porque lá o
 * banco já tinha virado MySQL).
 *
 * <p>O cliente vem pelo {@code lkcliente}, que é o código do cadastro. Sem vencimento na
 * origem, o título entra vencido na data da venda. Só entra a <b>loja 1</b>, como no script: a
 * migração entrega uma empresa.
 *
 * <p>No banco de referência não há venda a prazo — todas as 2.376 são à vista —, então o step
 * termina em zero. É o cadastro do cliente, não defeito.
 */
public class SgReceberStep extends StepBase {

    /** {@code tipopag}: 1 = À Vista, 2 = Prazo. */
    private static final int TIPO_PAGAMENTO_PRAZO = 2;

    /** SCRIPT: só a loja 1 — a migração entrega uma empresa. */
    private static final int LOJA = 1;

    private static final int ID_PAGAMENTO_SG   = 6;
    private static final int ID_PLANOCONTAS_SG = 28;
    private static final int ID_CONTAMOV_SG    = 1;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        if (!SgEsquema.tem(ctx, pg, "venda")) {
            LOG.info("[SgReceberStep] banco sem a tabela venda (PDV) — nada a migrar.");
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<String, Integer> mapaCliente = SgProdutoStep.mapaTexto(ctx, SgClienteStep.CHAVE_MAPA);
        String historico = "Migracao: " + SgUtil.hoje();

        int ins = 0, ign = 0, err = 0, semCliente = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT codigo, data, total, lkcliente, descliente, obs FROM venda "
                + "WHERE lktippag = " + TIPO_PAGAMENTO_PRAZO + " AND efetivada "
                + "AND lkloja = " + LOJA);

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
                + ID_PAGAMENTO_SG + ", " + ID_PLANOCONTAS_SG + ", " + ID_CONTAMOV_SG + ", 0, "
                + "'FD', 'CA', '00', ?, ?, ?, ?, '1/1', "
                + "?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, ?)");

            while (rs.next()) {
                String codCliente = SgUtil.txt(rs.getString("lkcliente"));
                Integer idCliente = codCliente.isEmpty() ? null : mapaCliente.get(codCliente);
                if (idCliente == null) { semCliente++; ign++; continue; }

                String data = SgUtil.data(rs, "data");
                if (data == null) data = SgUtil.hoje();
                String obs = "Cliente: " + SgUtil.txt(rs.getString("descliente"))
                           + " | OBS: " + SgUtil.txt(rs.getString("obs"));

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(SgUtil.txt(rs.getString("codigo")), 20));
                    pst.setString(3, data);
                    pst.setString(4, data + " " + SgUtil.horaAgora());
                    pst.setString(5, data);
                    pst.setDouble(6, numBR(rs, "total"));
                    pst.setString(7, historico);
                    pst.setString(8, fit(obs, 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgReceberStep] venda=" + codCliente + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber cliente=" + codCliente + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo venda: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semCliente > 0) {
            LOG.warning("[SgReceberStep] " + semCliente
                + " venda(s) a prazo sem cliente correspondente — nao migradas.");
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

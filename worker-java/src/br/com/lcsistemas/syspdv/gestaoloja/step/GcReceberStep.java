package br.com.lcsistemas.syspdv.gestaoloja.step;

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
 * GESTÃO LOJA / GC ({@code ctasrec}) &rarr; {@code lc_sistemas.receber} (títulos EM ABERTO).
 *
 * <p>O script do setor para no cliente e não cobre o financeiro. A regra veio do relatório que
 * o próprio GC exporta ("RELATÓRIO FINANCEIRO DE CONTAS A RECEBER - TÍTULOS EM ABERTO") e foi
 * conferida contra ele linha a linha.
 *
 * <p><b>Em aberto é {@code sit_car = 1}</b> (quitado é 2, e sempre com {@code datpg_car}
 * preenchido). O filtro repete o {@code datpg_car IS NULL} porque é o que o relatório mostra —
 * no banco de referência os dois dizem a mesma coisa, e manter os dois impede que um título
 * meio-baixado entre como se estivesse inteiro.
 *
 * <p><b>O valor do título é o saldo</b>, não o valor de face:
 * {@code val_car + jur_car + desp_car − dedu_car − desc_car} (ver {@link GcUtil#saldo}). Sem
 * descontar a dedução, 7 dos 111 títulos chegariam ao LC inflados em R$ 3.668,50 no total.
 *
 * <p>Confere com o relatório do cliente: <b>111 títulos, R$ 40.583,00, de 17 clientes</b>.
 *
 * <p>{@code documento = '00'}: o campo guarda o id da venda no LC, e venda não é migrada; o
 * número do título do GC ({@code numt_car}) vai para {@code n_documento}.
 */
public class GcReceberStep extends StepBase {

    /** Situação de título ainda não quitado. */
    private static final int SITUACAO_ABERTO = 1;

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(GcClienteStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaCli = o instanceof Map ? (Map<Integer, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.warning("[GcReceberStep] mapa de clientes vazio — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new java.sql.Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id_car, cli_car, numt_car, doct_car, ems_car, datv_car, "
                + "val_car, jur_car, desp_car, dedu_car, desc_car, obs_car "
                + "FROM " + GcUtil.SCHEMA + ".ctasrec "
                + "WHERE sit_car = " + SITUACAO_ABERTO + " AND datpg_car IS NULL");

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
                + "'FD', 'CA', '00', ?,?,?,?, '1/1', ?, 0.000, NULL, 0.000, 0.000, 0.000, "
                + "0.000, 0.000, '', '', '', '', '', ?, ?)");

            while (rs.next()) {
                int idOrigem = rs.getInt("cli_car");
                Integer idCliente = mapaCli.get(Integer.valueOf(idOrigem));
                if (idCliente == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (cli_car="
                        + idOrigem + ", titulo=" + GcUtil.txt(rs, "numt_car") + ")");
                    ign++; continue;
                }

                double saldo = GcUtil.saldo(numBR(rs, "val_car"), numBR(rs, "jur_car"),
                                            numBR(rs, "desp_car"), numBR(rs, "dedu_car"),
                                            numBR(rs, "desc_car"));
                if (saldo <= 0) { ign++; continue; }

                String emissao = GcUtil.data(rs, "ems_car");
                String vencimento = GcUtil.data(rs, "datv_car");
                if (emissao == null) emissao = vencimento != null ? vencimento : hoje;
                if (vencimento == null) vencimento = emissao;

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(GcUtil.txt(rs, "numt_car"), 15));   // n_documento
                    pst.setString(3, emissao);                               // lancamento
                    pst.setString(4, emissao + " 00:00:00");                 // emissao
                    pst.setString(5, vencimento);
                    pst.setDouble(6, saldo);
                    pst.setString(7, "Migracao GC: " + hoje);
                    pst.setString(8, fit(observacao(rs), 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[GcReceberStep] titulo=" + GcUtil.txt(rs, "numt_car")
                        + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber titulo=" + GcUtil.txt(rs, "numt_car")
                        + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ctasrec: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O pedido que originou o título e a observação da origem, quando houver. */
    private static String observacao(ResultSet rs) {
        StringBuilder sb = new StringBuilder();
        String obs = GcUtil.txt(rs, "obs_car");
        if (!obs.isEmpty()) sb.append(obs).append(' ');
        String doc = GcUtil.txt(rs, "doct_car");
        if (!doc.isEmpty() && !"0".equals(doc)) sb.append("DOC GC: ").append(doc);
        return sb.toString().trim();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

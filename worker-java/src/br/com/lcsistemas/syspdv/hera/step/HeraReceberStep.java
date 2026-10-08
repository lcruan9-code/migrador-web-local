package br.com.lcsistemas.syspdv.hera.step;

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
 * HERA ({@code contasreceber}) &rarr; {@code lc_sistemas.receber} (títulos EM ABERTO).
 *
 * <p>SCRIPT: entra o que ainda tem saldo ({@code valorRestante > 0}) e não foi cancelado
 * ({@code dataCancelamento IS NULL}); o valor do título é o <b>saldo</b>, não o original. Na
 * base de referência são 104 títulos em aberto, todos com cliente no cadastro.
 *
 * <p>A ligação é pelo {@code ID_CLIENTE} da origem, que o {@link HeraClienteStep} guardou no
 * {@code numero_cartao} do LC. Título de cliente que não entrou no cadastro é ignorado com
 * amostra de erro — é o {@code SELECT ... and idCliente is null} que o script manda analisar.
 *
 * <p>A parcela segue o script: quando há observação com 3 caracteres ou mais, ela vira a
 * parcela; senão {@code n/n} com o número da parcela dos dois lados.
 */
public class HeraReceberStep extends StepBase {

    /** SCRIPT: plano de contas 28 — não a constante 29 do LC. */
    private static final int ID_PLANOCONTAS_HERA = 28;
    /** Observação com menos que isto não serve como descrição de parcela. */
    private static final int OBS_MINIMA = 3;

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(HeraClienteStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaCli = o instanceof Map ? (Map<Integer, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.warning("[HeraReceberStep] mapa de clientes vazio — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new java.sql.Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT id, ID_CLIENTE, numeroDocumento, observacao, parcela, valorRestante, "
                + "dataLancamento, dataEmissao, dataVencimento "
                + "FROM " + HeraUtil.SCHEMA + ".contasreceber "
                + "WHERE valorRestante > 0 AND dataCancelamento IS NULL");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, "
                + "id_vendedor, id_operador, id_pagamento, id_planocontas, id_contamovimento, "
                + "id_convenio, tipo, status, documento, n_documento, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor_rec, data_rec, juros_rec, "
                + "multa_rec, retencao_rec, valor_arec, valor_desconto, agencia, conta, "
                + "conciliado, numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_COBRADOR + ", "
                + ID_VENDEDOR + ", " + ID_OPERADOR + ", " + ID_PAGAMENTO_REC + ", "
                + ID_PLANOCONTAS_HERA + ", " + ID_CONTAMOV_REC + ", 0, 'FD', 'CA', '00', "
                + "?,?,?,?,?,?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, 0.000, "
                + "'', '', '', '', '', ?, '')");

            while (rs.next()) {
                int idPessoa = rs.getInt("ID_CLIENTE");
                Integer idCliente = mapaCli.get(Integer.valueOf(idPessoa));
                if (idCliente == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (ID_CLIENTE="
                        + idPessoa + ", titulo=" + rs.getInt("id") + ")");
                    ign++; continue;
                }

                String emissao = HeraUtil.data(rs, "dataEmissao");
                String lancamento = HeraUtil.data(rs, "dataLancamento");
                String vencimento = HeraUtil.data(rs, "dataVencimento");
                if (emissao == null) emissao = lancamento != null ? lancamento : hoje;
                if (lancamento == null) lancamento = emissao;
                if (vencimento == null) vencimento = emissao;

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(HeraUtil.txt(rs.getString("numeroDocumento")), 15));
                    pst.setString(3, lancamento);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(parcela(rs), 6));
                    pst.setDouble(7, numBR(rs, "valorRestante"));
                    pst.setString(8, "Migracao HERA: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[HeraReceberStep] titulo=" + rs.getInt("id") + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber titulo=" + rs.getInt("id") + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo contasreceber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** SCRIPT: a observação vira a parcela quando diz alguma coisa; senão, {@code n/n}. */
    static String parcela(ResultSet rs) {
        String obs = HeraUtil.txt(rs, "observacao");
        if (obs.length() >= OBS_MINIMA) return obs;
        int n;
        try { n = rs.getInt("parcela"); } catch (SQLException e) { n = 1; }
        if (n <= 0) n = 1;
        return n + "/" + n;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

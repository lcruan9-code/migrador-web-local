package br.com.lcsistemas.syspdv.ecocentauro.step;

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
 * ECO CENTAURO ({@code TRECPARCELA}) → {@code lc_sistemas.receber}.
 *
 * <p>SCRIPT: {@code where valorpendente > 0 and empresa = 1 and id_cliente is not null} — o
 * valor migrado é o <b>pendente</b>, não o valor original do título. A parcela vira
 * {@code n/n} ({@code trim(leading 0 from parcela)} nos dois lados, como no script).
 *
 * <p>Ids fixos do SCRIPT: pagamento 6, plano de contas 29, conta movimento 1, convênio 1.
 */
public class EcoReceberStep extends StepBase {

    private static final int ID_PAGAMENTO_ECO   = 6;
    private static final int ID_PLANOCONTAS_ECO = 29;
    private static final int ID_CONTAMOV_ECO    = 1;
    private static final int ID_CONVENIO_ECO    = 1;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<String, Integer> mapaCliente = mapaTexto(ctx, EcoClienteStep.CHAVE_MAPA);
        String historico = "MIGRACAO ECO CENTAURO: " + EcoUtil.hoje();

        int ins = 0, ign = 0, err = 0, semCliente = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CLIENTE, DOCUMENTO, PARCELA, VENCIMENTO, VALORPENDENTE, DATAHORAALTERACAO "
                + "FROM TRECPARCELA WHERE VALORPENDENTE > 0 AND EMPRESA = " + EcoUtil.EMPRESA_ORIGEM);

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
                + ID_PAGAMENTO_ECO + ", " + ID_PLANOCONTAS_ECO + ", "
                + ID_CONTAMOV_ECO + ", " + ID_CONVENIO_ECO + ", "
                + "'FD', 'CA', '00', ?, ?, ?, ?, ?, "
                + "?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', '', ?)");

            while (rs.next()) {
                String codigo = EcoUtil.txt(rs.getString("CLIENTE"));
                Integer idCliente = codigo.isEmpty() ? null : mapaCliente.get(codigo);
                if (idCliente == null) { semCliente++; ign++; continue; }

                String lancamento = EcoUtil.data(rs, "DATAHORAALTERACAO");
                String parcela = EcoUtil.semZeros(rs.getString("PARCELA"));
                if (parcela.isEmpty()) parcela = "1";

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(EcoUtil.txt(rs.getString("DOCUMENTO")), 20));
                    pst.setString(3, lancamento);
                    pst.setString(4, lancamento == null ? EcoUtil.agora()
                                                        : lancamento + " " + EcoUtil.horaAgora());
                    pst.setString(5, EcoUtil.data(rs, "VENCIMENTO"));
                    pst.setString(6, fit(parcela + "/" + parcela, 10));
                    pst.setDouble(7, numBR(rs, "VALORPENDENTE"));
                    pst.setString(8, historico);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[EcoReceberStep] cliente=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber cliente=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 1000 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TRECPARCELA: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semCliente > 0) {
            LOG.warning("[EcoReceberStep] " + semCliente
                + " titulo(s) pendente(s) sem cliente correspondente — nao migrados (regra do script).");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @SuppressWarnings("unchecked")
    static Map<String, Integer> mapaTexto(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

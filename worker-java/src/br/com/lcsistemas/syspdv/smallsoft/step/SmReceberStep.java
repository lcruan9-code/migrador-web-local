package br.com.lcsistemas.syspdv.smallsoft.step;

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
 * SMALLSOFT ({@code RECEBER} sem baixa) &rarr; {@code lc_sistemas.receber}.
 *
 * <p>SCRIPT: em aberto é {@code RECEBIMENT IS NULL}. O cliente é encontrado pelo <b>nome</b>
 * ({@code RECEBER.NOME}), porque o título não guarda código.
 *
 * <p><b>Cuidado com o que é esse "nome".</b> No banco de referência os 426 títulos em aberto
 * têm {@code NOME = "VISA"} — são recebíveis de <b>cartão</b>, não fiado de cliente, e nenhum
 * casa com o cadastro. O script manda esses para o <b>cliente 1</b>, e é o que este step faz,
 * avisando no log quantos foram. Se o número vier alto, é isso: cartão, não venda a prazo.
 */
public class SmReceberStep extends StepBase {

    private static final int ID_PAGAMENTO_SM   = 6;
    private static final int ID_PLANOCONTAS_SM = 28;
    private static final int ID_CONTAMOV_SM    = 1;

    /** SCRIPT: título sem cliente casado fica no cliente 1. */
    private static final int CLIENTE_PADRAO = 1;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<String, Integer> mapaCliente =
            SmProdutoStep.mapaTexto(ctx, SmClienteStep.CHAVE_MAPA_NOME);
        String historico = "MIGRACAO SMALLSOFT: " + SmUtil.hoje();

        int ins = 0, ign = 0, err = 0, semCliente = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT NOME, DOCUMENTO, EMISSAO, VENCIMENTO, VALOR_DUPL, HISTORICO "
                + "FROM RECEBER WHERE RECEBIMENT IS NULL");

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
                + ID_PAGAMENTO_SM + ", " + ID_PLANOCONTAS_SM + ", " + ID_CONTAMOV_SM + ", 0, "
                + "'FD', 'CA', '00', ?, ?, ?, ?, '1/1', "
                + "?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, ?)");

            while (rs.next()) {
                String nome = SmUtil.txt(rs.getString("NOME"));
                Integer idCliente = mapaCliente.get(nome.toUpperCase());
                if (idCliente == null) { semCliente++; idCliente = Integer.valueOf(CLIENTE_PADRAO); }

                String emissao = SmUtil.data(rs, "EMISSAO");
                if (emissao == null) emissao = SmUtil.hoje();
                String obs = "CLIENTE: " + nome + " | HIST: " + SmUtil.txt(rs.getString("HISTORICO"));

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(SmUtil.txt(rs.getString("DOCUMENTO")), 20));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " " + SmUtil.horaAgora());
                    pst.setString(5, SmUtil.data(rs, "VENCIMENTO"));
                    pst.setDouble(6, numBR(rs, "VALOR_DUPL"));
                    pst.setString(7, historico);
                    pst.setString(8, fit(obs, 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SmReceberStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber " + nome + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo RECEBER: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semCliente > 0) {
            LOG.warning("[SmReceberStep] " + semCliente + " titulo(s) sem cliente casado pelo nome "
                + "— foram para o cliente 1 (no banco de referencia sao recebiveis de cartao).");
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

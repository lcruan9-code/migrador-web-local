package br.com.lcsistemas.syspdv.lestore.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.Map;

/**
 * LE STORE ({@code public.creceber} em aberto) &rarr; {@code lc_sistemas.receber}.
 *
 * <p>A consulta e o porquê dela estão em {@link LestoreFinanceiro}.
 *
 * <p>Título sem cliente, ou de cliente que não veio na migração (o balcão, por exemplo), não tem
 * em quem pendurar no LC: fica contado como ignorado e aparece no log.
 */
public class LestoreReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<Integer, Integer> mapaCliente = LeUtil.mapa(ctx, LestoreClienteStep.CHAVE_MAPA);
        String hoje = new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        String historico = "MIGRACAO LE STORE: " + hoje;

        int ins = 0, ign = 0, err = 0, semCliente = 0, naoMigrado = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(LestoreFinanceiro.receber());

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
                + ID_PAGAMENTO_REC + ", " + ID_PLANOCONTAS_REC + ", "
                + ID_CONTAMOV_REC + ", " + ID_CONVENIO + ", "
                + "'FD', 'CA', '00', ?, ?, ?, ?, '1/1', "
                + "?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, ?)");

            while (rs.next()) {
                Integer idOrigem = toIntOrNull(rs.getString("id_contraparte"));
                if (idOrigem == null) { semCliente++; ign++; continue; }

                Integer idCliente = mapaCliente.get(idOrigem);
                if (idCliente == null) { naoMigrado++; ign++; continue; }

                String lancamento = soData(rs.getString("data"));
                if (lancamento == null) lancamento = hoje;
                String vencimento = soData(rs.getString("data_vencimento"));
                if (vencimento == null) vencimento = lancamento;

                String documento = LeUtil.primeiroPreenchido(
                    rs.getString("nota"), rs.getString("documento"));
                String descricao = LeUtil.s(rs.getString("descricao"));

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(documento, 20));
                    pst.setString(3, lancamento);                 // lancamento é DATE
                    pst.setString(4, lancamento + " 00:00:00");   // emissao é DATETIME
                    pst.setString(5, vencimento);
                    pst.setDouble(6, LeUtil.clamp(numBR(rs, "saldo")));
                    pst.setString(7, historico);
                    pst.setString(8, fit((descricao.isEmpty() ? "" : descricao + " | ")
                        + "DOC " + documento + " | " + historico, 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[LestoreReceberStep] doc=" + documento + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber doc=" + documento + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo creceber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semCliente > 0) {
            LOG.warning("[LestoreReceberStep] " + semCliente + " titulo(s) sem cliente na origem.");
        }
        if (naoMigrado > 0) {
            LOG.warning("[LestoreReceberStep] " + naoMigrado
                + " titulo(s) de cliente que nao veio na migracao.");
        }
        LOG.info("[LestoreReceberStep] inseridos=" + ins + " ignorados=" + ign + " erros=" + err);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Só a parte da data de um timestamp em texto ({@code 2026-01-27 00:00:00}). */
    static String soData(String v) {
        if (v == null || v.trim().length() < 10) return null;
        return v.trim().substring(0, 10);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber",
            "rollback LestoreReceberStep");
    }
}

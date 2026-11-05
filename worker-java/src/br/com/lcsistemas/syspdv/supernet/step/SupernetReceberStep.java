package br.com.lcsistemas.syspdv.supernet.step;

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
 * SUPERNET ({@code supernet_faturas} em aberto) &rarr; {@code lc_sistemas.receber}.
 *
 * <p>A consulta e o porquê dela estão em {@link SupernetFinanceiro}.
 *
 * <p>O título aponta para o cliente por {@code supernet_faturas.cliente} =
 * {@code supernet_clientes.codigo} ({@code varchar(6)}, com zeros à esquerda). Título de cliente
 * que não veio na migração — o balcão, ou um cadastro apagado — não tem em quem pendurar no LC:
 * fica contado como ignorado e aparece no log.
 *
 * <p><b>{@code lancamento} é DATE e {@code emissao} é DATETIME no destino</b> — não é simétrico,
 * e inverter os dois derruba o step inteiro com {@code Cannot parse "DATE" constant} (ver
 * {@code DatasDoTituloTest}). O SUPERNET não guarda hora no título, então a emissão leva
 * {@code 00:00:00}.
 *
 * <p>Toda parcela desta base é {@code 1/1} (medido nos 533 abertos): o fiado do SUPERNET é um
 * título por venda, não carnê.
 */
public class SupernetReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<String, Integer> mapaCliente = SnUtil.mapa(ctx, SupernetClienteStep.CHAVE_MAPA);
        String hoje = new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        String historico = "MIGRACAO SUPERNET: " + hoje;

        conferirTotais(pg);

        int ins = 0, ign = 0, err = 0, semCliente = 0, naoMigrado = 0;
        double somaInserida = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(SupernetFinanceiro.receber());

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber("
                + "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, "
                + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
                + "tipo, status, documento, n_documento, lancamento, emissao, vencimento, "
                + "parcela, valor_original, valor_rec, data_rec, juros_rec, multa_rec, "
                + "valor_arec, valor_desconto, agencia, conta, conciliado, numero_cheque, "
                + "numero_boleto, historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_COBRADOR + ", "
                + ID_VENDEDOR + ", " + ID_OPERADOR + ", "
                + ID_PAGAMENTO_REC + ", " + ID_PLANOCONTAS_REC + ", "
                + ID_CONTAMOV_REC + ", " + ID_CONVENIO + ", "
                + "'FD', 'CA', '00', ?, ?, ?, ?, ?, "
                + "?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, ?)");

            while (rs.next()) {
                String codCli = SnUtil.chave(rs.getString("cliente"));
                if (codCli.isEmpty()) { semCliente++; ign++; continue; }

                Integer idCliente = mapaCliente.get(codCli);
                if (idCliente == null) { naoMigrado++; ign++; continue; }

                String lancamento = SnUtil.soData(rs.getString("data"));
                if (lancamento == null) lancamento = hoje;
                String vencimento = SnUtil.soData(rs.getString("venc"));
                if (vencimento == null) vencimento = lancamento;

                String documento = SnUtil.primeiroPreenchido(
                    rs.getString("notas"), rs.getString("nfiscal"));
                double saldo = SnUtil.clamp(numBR(rs, "saldo"));

                String obs = montarObs(rs.getString("nome"), documento,
                    SnUtil.soData(rs.getString("dtparc")), rs.getString("observacao"));

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(documento, 15));          // n_documento varchar(15)
                    pst.setString(3, lancamento);                  // lancamento  DATE
                    pst.setString(4, lancamento + " 00:00:00");    // emissao     DATETIME
                    pst.setString(5, vencimento);                  // vencimento  DATE
                    pst.setString(6, parcela(rs.getString("numparc"), rs.getString("totparc")));
                    pst.setDouble(7, saldo);
                    pst.setString(8, historico);
                    pst.setString(9, fit(obs, 100));
                    pst.executeUpdate();
                    ins++;
                    somaInserida += saldo;
                } catch (SQLException e) {
                    LOG.warning("[SupernetReceberStep] doc=" + documento + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber doc=" + documento + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo supernet_faturas: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semCliente > 0) {
            LOG.warning("[SupernetReceberStep] " + semCliente + " titulo(s) sem cliente na origem.");
        }
        if (naoMigrado > 0) {
            LOG.warning("[SupernetReceberStep] " + naoMigrado
                + " titulo(s) de cliente que nao veio na migracao (balcao ou cadastro apagado).");
        }
        LOG.info("[SupernetReceberStep] inseridos=" + ins + " ignorados=" + ign + " erros=" + err
            + " total inserido=" + String.format("%.2f", Double.valueOf(somaInserida)));
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Imprime quanto a origem diz que está em aberto, para conferir com o relatório do operador. */
    private void conferirTotais(Connection pg) {
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(SupernetFinanceiro.totais());
            if (rs.next()) {
                LOG.info("[SupernetReceberStep] em aberto na ORIGEM: " + rs.getString("titulos")
                    + " titulo(s), total " + rs.getString("total")
                    + " (confira com o relatorio de faturas em aberto do sistema antigo)");
            }
        } catch (SQLException e) {
            LOG.warning("[SupernetReceberStep] nao foi possivel somar a origem: " + e.getMessage());
        } finally { close(rs); close(st); }
    }

    /** {@code parcela} é varchar(6) no destino; a origem traz os dois números separados. */
    static String parcela(String num, String tot) {
        Integer n = toIntOrNull(num);
        Integer t = toIntOrNull(tot);
        if (n == null || n.intValue() <= 0) n = Integer.valueOf(1);
        if (t == null || t.intValue() <= 0) t = Integer.valueOf(1);
        String p = n + "/" + t;
        return p.length() <= 6 ? p : "1/1";
    }

    private static String montarObs(String nome, String documento, String ultimoPag, String livre) {
        StringBuilder sb = new StringBuilder();
        String n = SnUtil.s(nome);
        if (!n.isEmpty()) sb.append("CLIENTE: ").append(n);
        if (!SnUtil.s(documento).isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append("DOC: ").append(SnUtil.s(documento));
        }
        if (ultimoPag != null) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append("ULT PAG: ").append(ultimoPag);
        }
        String obs = SnUtil.s(livre);
        if (!obs.isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append(obs);
        }
        return sb.toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber",
            "rollback SupernetReceberStep");
    }
}

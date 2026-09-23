package br.com.lcsistemas.syspdv.sgf.step;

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
 * SGF ({@code TABRECEBER}) → {@code lc_sistemas.receber}.
 *
 * <p>No SERVSIC o aberto e o pago moram em tabelas diferentes ({@code tabcr1} / {@code tabcr2});
 * aqui é <b>uma tabela só</b>, com a marca {@code BAIXA}. Migra o que <b>não está baixado</b>
 * ({@code BAIXA &lt;&gt; 'S'}) e que tem cliente correspondente — título sem dono vira cobrança
 * órfã no LC.
 *
 * <p><b>Valor — medido.</b> Dos 3.352 títulos em aberto, só 774 têm {@code RESTANTE} preenchido;
 * nos outros 2.578 ele é zero e a dívida é o {@code VALOR} (soma R$ 190 mil contra R$ 60 mil de
 * RESTANTE). Por isso o valor migrado é o {@code RESTANTE} quando existe e o {@code VALOR}
 * quando não — usar só o RESTANTE apagaria a maior parte da dívida.
 */
public class SgfReceberStep extends StepBase {

    /** Ids fixos do SCRIPT deste sistema. */
    private static final int ID_PAGAMENTO_SGF   = 6;
    private static final int ID_PLANOCONTAS_SGF = 28;
    private static final int ID_CONTAMOV_SGF    = 1;
    private static final int ID_CONVENIO_SGF    = 0;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<String, Integer> mapaCliente = mapaTexto(ctx, SgfClienteStep.CHAVE_MAPA);
        String historico = "Migracao: " + SgfUtil.hoje();

        int ins = 0, ign = 0, err = 0, semCliente = 0, semValor = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT LKCLIENTE, DATACOMPRA, VENC, VALOR, RESTANTE, PARCELA, NUMERO, TIPO "
                + "FROM TABRECEBER WHERE BAIXA <> 'S'");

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
                + ID_PAGAMENTO_SGF + ", " + ID_PLANOCONTAS_SGF + ", "
                + ID_CONTAMOV_SGF + ", " + ID_CONVENIO_SGF + ", "
                + "'FD', 'CA', ?, '', ?, ?, ?, ?, "
                + "?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, '')");

            while (rs.next()) {
                String chave = SgfUtil.chave(rs.getString("LKCLIENTE"));
                Integer idCliente = chave.isEmpty() ? null : mapaCliente.get(chave);
                if (idCliente == null) { semCliente++; ign++; continue; }

                double restante = numBR(rs, "RESTANTE");
                double valor = restante > 0 ? restante : numBR(rs, "VALOR");
                if (valor <= 0) { semValor++; ign++; continue; }

                String lancamento = SgfUtil.data(rs, "DATACOMPRA");
                String numero  = SgfUtil.txt(rs.getString("NUMERO"));
                String parcela = SgfUtil.txt(rs.getString("PARCELA"));

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(numero.isEmpty() ? "00" : numero, 20));
                    pst.setString(3, lancamento);
                    // SCRIPT: emissao = concat(date(data),' ',time(now()))
                    pst.setString(4, lancamento == null ? SgfUtil.agora()
                                                        : lancamento + " " + SgfUtil.horaAgora());
                    pst.setString(5, SgfUtil.data(rs, "VENC"));
                    pst.setString(6, fit(parcela.isEmpty() ? "1/1" : parcela, 10));
                    pst.setDouble(7, valor);
                    pst.setString(8, historico);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgfReceberStep] cliente=" + chave + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber cliente=" + chave + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABRECEBER: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semCliente > 0) {
            LOG.warning("[SgfReceberStep] " + semCliente
                + " titulo(s) em aberto sem cliente correspondente — nao migrados.");
        }
        if (semValor > 0) {
            LOG.info("[SgfReceberStep] " + semValor + " titulo(s) em aberto com valor zero — ignorados.");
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

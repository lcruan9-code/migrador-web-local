package br.com.lcsistemas.syspdv.teksistemas.step;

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
 * TEK Sistemas ({@code CONTASRECEBER}) &rarr; {@code lc_sistemas.receber} (títulos EM ABERTO).
 *
 * <p>A tabela tem 100.095 linhas na base de referência — é o histórico inteiro desde 2023.
 * Em aberto é o que <b>não tem data de recebimento</b>: 3.496 títulos.
 *
 * <p><b>A armadilha é o {@code STATUS}.</b> Ele parece o campo de pago/aberto e não é: existe
 * título com e sem {@code DATARECEBIMENTO} nos dois valores que a coluna assume ('C' e 'E').
 * O que o {@code STATUS} guarda é outra coisa, e só o cruzamento com a venda mostrou qual:
 *
 * <pre>cr.STATUS='C' &rarr; venda.STATUS='C' e venda.DATACANCELAMENTO preenchida, nos 283</pre>
 *
 * <p><b>'C' é cancelado.</b> Os 283 títulos 'C' em aberto apontam, sem exceção, para venda
 * cancelada — R$ 40.190,74 de dívida que não existe. Sem esse filtro o cliente receberia uma
 * cobrança inventada.
 *
 * <p>Nenhum título em aberto tem recebimento parcial ({@code VALORRECEBIDO} é zero nos 3.496),
 * então o {@code VALOR} já é o saldo. O balcão fica de fora junto com o cadastro dele: sem dono
 * no mapa do {@link TekClienteStep}, o título não entra — regra de sempre.
 *
 * <p>Resultado na base de referência: <b>3.201 títulos, R$ 573.538,94</b>, de 423 clientes.
 */
public class TekReceberStep extends StepBase {

    /** O {@code STATUS} de venda cancelada, na origem. */
    private static final String STATUS_CANCELADO = "C";

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(TekUtil.MAPA_CLIENTE);
        Map<String, Integer> mapaCli = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.info("[TekReceberStep] nenhum cliente no cadastro — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0, cancelados = 0, semDono = 0;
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
                // 10 interrogacoes, nesta ordem: id_cliente, n_documento, lancamento,
                // emissao, vencimento, parcela, valor_original, valor_desconto,
                // historico e obs. O numero_boleto entra vazio: o TEK nao tem boleto.
                + "'FD', 'CA', '00', ?,?,?,?,?,?, 0.000, NULL, 0.000, 0.000, 0.000, ?, "
                + "'', '', '', '', '', ?, ?)");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT PRK, FRK_CLIENTE, FRK_VENDA, DATALANCAMENTO, DATAVENCIMENTO, VALOR, "
              + "DESCONTO, PARCELA, STATUS FROM CONTASRECEBER "
              + "WHERE DATARECEBIMENTO IS NULL ORDER BY DATAVENCIMENTO");

            while (rs.next()) {
                // 'C' e' venda cancelada — provado no cruzamento com VENDA.DATACANCELAMENTO.
                if (STATUS_CANCELADO.equalsIgnoreCase(TekUtil.txt(rs, "STATUS"))) {
                    cancelados++; ign++; continue;
                }
                double valor = TekUtil.num(rs, "VALOR");
                if (valor <= 0) { ign++; continue; }

                String codigo = TekUtil.txt(rs, "FRK_CLIENTE");
                Integer idCliente = codigo.isEmpty() ? null : mapaCli.get(codigo);
                if (idCliente == null) { semDono++; ign++; continue; }

                String emissao = TekUtil.data(rs, "DATALANCAMENTO");
                if (emissao == null) emissao = hoje;
                String vencimento = TekUtil.data(rs, "DATAVENCIMENTO");
                if (vencimento == null) vencimento = emissao;
                String numero = TekUtil.txt(rs, "FRK_VENDA");
                if (numero.isEmpty() || "0".equals(numero)) numero = TekUtil.txt(rs, "PRK");

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(numero, 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(parcela(TekUtil.txt(rs, "PARCELA")), 6));
                    pst.setDouble(7, valor);
                    pst.setDouble(8, TekUtil.num(rs, "DESCONTO"));
                    pst.setString(9, fit(historico(rs), 100));
                    pst.setString(10, "MIGRADO DO SISTEMA TEK SISTEMAS: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "receber titulo=" + TekUtil.txt(rs, "PRK")
                        + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando receber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (cancelados > 0) {
            LOG.info("[TekReceberStep] " + cancelados + " titulo(s) de venda CANCELADA ficaram"
                   + " de fora (STATUS='C' na origem).");
        }
        if (semDono > 0) {
            LOG.info("[TekReceberStep] " + semDono + " titulo(s) sem cliente no cadastro do LC"
                   + " (o balcao entra nessa conta).");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A parcela é um número só na origem (0 ou 1 na base de referência); o LC quer "n/n". */
    static String parcela(String bruto) {
        String n = (bruto == null ? "" : bruto).replaceAll("[^0-9]", "").replaceFirst("^0+", "");
        if (n.isEmpty()) return "1/1";
        return n + "/" + n;
    }

    /** O histórico do título: de onde ele veio. */
    private static String historico(ResultSet rs) {
        String venda = TekUtil.txt(rs, "FRK_VENDA");
        if (!venda.isEmpty() && !"0".equals(venda)) return "VENDA " + venda;
        return "LANCAMENTO MANUAL";
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

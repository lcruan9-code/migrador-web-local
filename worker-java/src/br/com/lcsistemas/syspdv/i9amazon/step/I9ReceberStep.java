package br.com.lcsistemas.syspdv.i9amazon.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/**
 * I9 ({@code fin_receber}) → {@code lc_sistemas.receber}.
 *
 * <h3>O que entra</h3>
 *
 * <p>Título sem data de quitação e com situação em aberto, com o saldo
 * ({@code v_principal − v_pago}) ainda positivo.
 *
 * <p><b>{@code VINCENDO} entra, e o script do setor não traz.</b> A coluna
 * {@code situacao} tem {@code DEFAULT 'VINCENDO'} no schema, e o filtro do script é só
 * {@code ABERTO}/{@code VENCIDO} — um título a vencer, que é dívida em aberto que ainda não
 * passou do prazo, ficava de fora. Ver {@link I9Produtos#situacoesEmAberto}.
 *
 * <p>O step <b>loga a distribuição de {@code situacao}</b> da tabela inteira, para que um
 * valor que ninguém previu apareça no log do job em vez de sumir calado.
 *
 * <p>Na base medida {@code fin_receber} está <b>vazia</b>: este step não foi exercitado
 * contra dado real ainda.
 */
public class I9ReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<Integer, Integer> mapaCliente = I9SubcategoriaStep.mapaInt(ctx, I9ClienteStep.MAPA);
        if (mapaCliente.isEmpty()) {
            LOG.warning("[" + getNome() + "] mapa de cliente vazio - nenhum titulo vai entrar");
        }
        LOG.info("[" + getNome() + "] situacao na origem: "
               + distribuicao(origem, I9Produtos.TABELA_RECEBER));

        int ins = 0, ign = 0, err = 0, baixados = 0, semCliente = 0;
        double soma = 0.0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT id, cliente_id, numero, parcela, dt_inclusao, dt_vencimento, "
              + "v_principal, v_pago FROM " + I9Produtos.TABELA_RECEBER
              + " WHERE dt_quitacao IS NULL"
              + " AND UPPER(situacao) IN (" + I9Produtos.situacoesEmAberto() + ")"
              + " ORDER BY id");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber("
              + "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, "
              + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
              + "tipo, status, documento, n_documento, "
              + "lancamento, emissao, vencimento, parcela, "
              + "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, "
              + "valor_arec, valor_desconto, agencia, conta, conciliado, "
              + "numero_cheque, numero_boleto, historico, obs) "
              + "VALUES (?," + ID_EMPRESA + "," + ID_USUARIO + "," + ID_COBRADOR + ","
              + ID_VENDEDOR + "," + ID_OPERADOR + ","
              + ID_PAGAMENTO_REC + "," + ID_PLANOCONTAS_REC + "," + ID_CONTAMOV_REC + ","
              + ID_CONVENIO + ","
              + "'FD','CA','00',?,"
              + "?,?,?,?,"
              + "?,0,NULL,0,0,0,"
              + "?,0,'','','',"
              + "'','',?,?)");

            while (rs.next()) {
                Integer cliente = toIntOrNull(rs.getString("cliente_id"));
                Integer idCliente = cliente == null ? null : mapaCliente.get(cliente);
                if (idCliente == null) { semCliente++; ign++; continue; }

                double saldo = I9Util.clamp(numBR(rs, "v_principal") - numBR(rs, "v_pago"));
                if (saldo <= 0.0) { baixados++; ign++; continue; }

                Integer id = toIntOrNull(rs.getString("id"));
                // Numero com barra nao e' numero de documento: e' "3/12" do parcelamento.
                String numero = I9Util.s(rs.getString("numero"));
                if (numero.indexOf('/') >= 0) numero = "";

                Timestamp lancamento = rs.getTimestamp("dt_inclusao");

                try {
                    int i = 1;
                    pst.setInt(i++, idCliente.intValue());
                    pst.setString(i++, fit(numero, 15));
                    setData(pst, i++, lancamento == null ? null : new Date(lancamento.getTime()));
                    setHora(pst, i++, lancamento);
                    setData(pst, i++, rs.getDate("dt_vencimento"));
                    pst.setString(i++, fit(I9Util.s(rs.getString("parcela")), 6));
                    pst.setDouble(i++, saldo);
                    pst.setDouble(i++, saldo);
                    pst.setString(i++, "MIGRACAO I9");
                    pst.setString(i++, fit("TITULO " + id, 100));
                    pst.executeUpdate();
                    ins++;
                    soma += saldo;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] titulo=" + id + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber titulo=" + id + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo contas a receber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] em aberto=" + ins
               + " soma=" + String.format(java.util.Locale.US, "%.2f", Double.valueOf(soma))
               + " | descartados: ja pagos por valor=" + baixados
               + " sem cliente no destino=" + semCliente);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * A distribuição de {@code situacao}, para o log do job.
     *
     * <p>É a trava contra o vocabulário que ninguém mapeou: se a base de um cliente trouxer
     * uma situação nova, ela aparece aqui com a contagem, em vez de o título sumir em
     * silêncio (contrato, seção 4).
     */
    static String distribuicao(Connection origem, String tabela) {
        StringBuilder sb = new StringBuilder();
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT situacao, COUNT(*) AS qtd FROM " + tabela
                               + " GROUP BY situacao ORDER BY qtd DESC");
            while (rs.next()) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(I9Util.s(rs.getString(1))).append("=").append(rs.getInt(2));
            }
        } catch (SQLException e) {
            return "indisponivel (" + e.getMessage() + ")";
        } finally { close(rs); close(st); }
        return sb.length() == 0 ? "tabela vazia" : sb.toString();
    }

    static void setData(PreparedStatement pst, int i, Date d) throws SQLException {
        if (d == null) pst.setNull(i, Types.DATE); else pst.setDate(i, d);
    }

    static void setHora(PreparedStatement pst, int i, Timestamp t) throws SQLException {
        if (t == null) pst.setNull(i, Types.TIMESTAMP); else pst.setTimestamp(i, t);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback I9ReceberStep");
    }
}

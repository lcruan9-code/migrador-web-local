package br.com.lcsistemas.syspdv.facilsistemas.step;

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
 * FACIL SISTEMAS ({@code ARECEBER}) &rarr; {@code lc_sistemas.receber} (títulos EM ABERTO).
 *
 * <p>Em aberto é {@code ARECEBER_SALDO &gt; 0} — o filtro do script, e aqui ele é confiável:
 * dos 210.385 títulos da base de referência, 209.345 têm {@code ARECEBER_PAGO &gt; 0} e linha
 * na {@code RECEBIMENTOS}. <b>Este sistema registra a baixa do cliente de verdade</b>, então
 * o saldo quer dizer o que parece querer dizer.
 *
 * <p>Sobram <b>1.053 títulos, R$ 24.640,50</b>: 1.038 com {@code ARECEBER_STATUS = 1} (nunca
 * recebidos) e 15 com status 3 (recebimento parcial, em que o saldo é o que falta). O status
 * 2 — 209.332 títulos — tem saldo zero em todos, e por isso fica de fora sozinho, sem
 * precisar de regra própria.
 *
 * <p>Sem dono no cadastro o título fica de fora ({@code where r.id_cliente is not null} no
 * script). Nesta base não há órfão: os 1.053 apontam para cliente existente. E o que apontava
 * para o balcão já não existe — o {@code CONSUMIDOR FINAL} tem 185.532 títulos e <b>nenhum</b>
 * em aberto.
 */
public class FsReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(FsUtil.MAPA_CLIENTE);
        Map<String, Integer> mapaCli = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.info("[FsReceberStep] nenhum cliente no cadastro — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0, semDono = 0;
        double soma = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, "
                + "id_vendedor, id_operador, id_pagamento, id_planocontas, id_contamovimento, "
                + "id_convenio, tipo, status, documento, n_documento, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor_rec, data_rec, juros_rec, "
                + "multa_rec, retencao_rec, valor_arec, valor_desconto, agencia, conta, "
                + "conciliado, numero_cheque, numero_boleto, historico, obs) "
                // 9 interrogacoes: id_cliente, n_documento, lancamento, emissao, vencimento,
                // parcela, valor_original, historico e obs.
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_COBRADOR + ", "
                + ID_VENDEDOR + ", " + ID_OPERADOR + ", " + ID_PAGAMENTO_REC + ", "
                + ID_PLANOCONTAS_REC + ", " + ID_CONTAMOV_REC + ", " + ID_CONVENIO + ", "
                + "'FD', 'CA', '00', ?,?,?,?,?,?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, "
                + "0.000, '', '', '', '', '', ?, ?)");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT ARECEBER_ID, CLIENTES_ID, ARECEBER_DOCUMENTO, ARECEBER_EMISSAO, "
              + "ARECEBER_VENCIMENTO, ARECEBER_SALDO, ARECEBER_OBSERVACAO "
              + "FROM ARECEBER WHERE ARECEBER_SALDO > 0 ORDER BY ARECEBER_VENCIMENTO");

            while (rs.next()) {
                double valor = FsUtil.num(rs, "ARECEBER_SALDO");
                if (valor <= 0) { ign++; continue; }

                String codigo = FsUtil.txt(rs, "CLIENTES_ID");
                Integer idCliente = codigo.isEmpty() ? null : mapaCli.get(codigo);
                if (idCliente == null) { semDono++; ign++; continue; }

                String emissao = FsUtil.data(rs, "ARECEBER_EMISSAO");
                if (emissao == null) emissao = hoje;
                String vencimento = FsUtil.data(rs, "ARECEBER_VENCIMENTO");
                if (vencimento == null) vencimento = emissao;
                String doc = FsUtil.txt(rs, "ARECEBER_DOCUMENTO");
                if (doc.isEmpty()) doc = FsUtil.txt(rs, "ARECEBER_ID");

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(doc, 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, "1/1");
                    pst.setDouble(7, valor);
                    pst.setString(8, FsUtil.MARCA + ": " + hoje);
                    pst.setString(9, obs(rs, doc));
                    pst.executeUpdate();
                    ins++;
                    soma += valor;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "receber doc=" + doc + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando receber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[FsReceberStep] " + ins + " titulo(s) em aberto, somando "
               + String.format("%.2f", Double.valueOf(soma)) + ".");
        if (semDono > 0) {
            LOG.info("[FsReceberStep] " + semDono + " titulo(s) sem cliente no cadastro do LC"
                   + " (inclui o que era do balcao, que nao entra no cadastro).");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A observação da origem e o documento, como o script monta. */
    private static String obs(ResultSet rs, String doc) {
        StringBuilder sb = new StringBuilder("OBS: ");
        sb.append(FsUtil.txt(rs, "ARECEBER_OBSERVACAO"));
        sb.append("\nDOCUMENTO: ").append(doc);
        return sb.toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

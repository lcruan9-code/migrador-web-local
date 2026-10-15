package br.com.lcsistemas.syspdv.sic.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Map;

/**
 * SIC ({@code TabCr1}) &rarr; {@code lc_sistemas.receber} (títulos EM ABERTO).
 *
 * <p>Em aberto é o que a própria origem diz que ainda deve: {@code DIVIDA > 0}. Na base de
 * referência são 1.597 de 1.613 linhas — as outras 16 já estão quitadas.
 *
 * <p><b>O valor que vai para o LC é o saldo</b>, não o valor do título: o SIC guarda o
 * {@code Valor} original e o {@code TotalPago} na mesma linha, e quem pagou metade não pode
 * reaparecer no LC devendo tudo de novo.
 *
 * <p><b>O dono sai do {@code LkCliente}</b>, que aponta para o {@code Controle} da
 * {@code TabCli} — não para o código impresso no cadastro. Título de cliente que não entrou
 * (balcão) fica de fora, com a regra de sempre: some o cliente, some a dívida dele.
 */
public class SicReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(SicUtil.MAPA_CLIENTE);
        Map<String, Integer> mapaCli = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.info("[SicReceberStep] nenhum cliente no cadastro — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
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
                + "'FD', 'CA', '00', ?,?,?,?,?,?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, "
                + "'', '', '', '', '', ?, ?)");

            for (Map<String, Object> r : SicUtil.banco(ctx).ler(SicUtil.T_RECEBER)) {
                if (!emAberto(r)) continue;

                String codCli = SicUtil.chave(r, "LkCliente");
                Integer idCliente = mapaCli.get(codCli);
                if (idCliente == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (LkCliente=" + codCli
                        + ", doc=" + SicUtil.txt(r, "NUMDOC") + ") — balcao ou cadastro apagado");
                    ign++; continue;
                }

                String emissao = SicUtil.data(r, "DATA");
                if (emissao == null) emissao = hoje;
                String vencimento = SicUtil.data(r, "Vencimento");
                if (vencimento == null) vencimento = emissao;

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(SicUtil.txt(r, "NUMDOC"), 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(parcela(SicUtil.txt(r, "PARCELA")), 6));
                    pst.setDouble(7, saldo(r));
                    pst.setString(8, fit(SicUtil.txt(r, "ORIGEM"), 100));
                    pst.setString(9, "MIGRACAO SIC: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SicReceberStep] doc=" + SicUtil.txt(r, "NUMDOC")
                        + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber " + SicUtil.txt(r, "NUMDOC")
                        + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando receber: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A própria origem marca o que ainda deve, na {@code DIVIDA}. */
    static boolean emAberto(Map<String, Object> r) {
        return SicUtil.num(r, "DIVIDA") > 0;
    }

    /**
     * O que ainda falta receber: o título menos o que já entrou.
     *
     * <p>Quando a conta dá zero ou negativo vale o valor do título — melhor migrar o valor
     * cheio do que gravar uma cobrança de R$ 0,00 na conta do cliente.
     */
    static double saldo(Map<String, Object> r) {
        double valor = SicUtil.num(r, "Valor");
        double pago = SicUtil.num(r, "TotalPago");
        double resta = valor - pago;
        return resta > 0 ? resta : valor;
    }

    /**
     * A parcela, que o SIC grava solta na {@code PARCELA} ({@code 01}, {@code 1/3}).
     *
     * <p>Quando vem só o número da parcela, sem total, sai {@code n/n} — o LC só precisa de um
     * rótulo e inventar um total seria mentir sobre o parcelamento.
     */
    static String parcela(String bruto) {
        String p = bruto == null ? "" : bruto.trim();
        if (p.isEmpty()) return "1/1";
        if (p.matches("[0-9]+\\s*/\\s*[0-9]+")) return p.replaceAll("\\s+", "");
        String n = p.replaceAll("[^0-9]", "").replaceFirst("^0+", "");
        if (n.isEmpty()) return "1/1";
        return n + "/" + n;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

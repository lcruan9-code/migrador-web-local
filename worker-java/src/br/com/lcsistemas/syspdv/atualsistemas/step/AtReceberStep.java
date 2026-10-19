package br.com.lcsistemas.syspdv.atualsistemas.step;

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
 * ATUAL SISTEMAS ({@code clidoc}) &rarr; {@code lc_sistemas.receber} (títulos EM ABERTO).
 *
 * <p>O financeiro do cliente é a {@code clidoc}: uma linha por parcela, com {@code vr_parcela},
 * {@code vr_pago}, {@code dt_vencimento} e {@code dt_pagamento}. Na base de referência são 7
 * títulos, R$ 4.030,00 — a loja usa pouco o crediário.
 *
 * <p><b>Em aberto é o que não tem data de pagamento</b>, e aqui isso tem uma armadilha: o
 * sistema não grava NULL em data, grava {@code 0001-01-01} (ver {@link AtUtil#data}). Testar
 * {@code IS NULL} daria zero título em aberto quando todos estão.
 *
 * <p>Sem dono no cadastro, o título fica de fora — regra de sempre.
 */
public class AtReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(AtUtil.MAPA_CLIENTE);
        Map<String, Integer> mapaCli = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.info("[AtReceberStep] nenhum cliente no cadastro — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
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
                + "'FD', 'CA', '00', ?,?,?,?,?,?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, "
                + "'', '', '', '', ?, ?, ?)");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT cliente, parcela, dt_emissao, dt_vencimento, dt_pagamento, vr_parcela, "
              + "vr_pago, vr_desconto, nota_fiscal, duplicata, nosso_numero, texto "
              + "FROM " + AtUtil.SCHEMA + ".clidoc WHERE filial = " + AtUtil.FILIAL
              + " ORDER BY dt_vencimento");

            while (rs.next()) {
                // A data sentinela do sistema e' 0001-01-01: AtUtil.data devolve null nela.
                if (AtUtil.data(rs, "dt_pagamento") != null) { ign++; continue; }
                double saldo = AtUtil.num(rs, "vr_parcela") - AtUtil.num(rs, "vr_pago")
                             - AtUtil.num(rs, "vr_desconto");
                if (saldo <= 0) { ign++; continue; }

                String codigo = AtUtil.txt(rs, "cliente");
                Integer idCliente = codigo.isEmpty() ? null : mapaCli.get(codigo);
                if (idCliente == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (cliente="
                        + codigo + ", nf=" + AtUtil.txt(rs, "nota_fiscal") + ")");
                    ign++; continue;
                }

                String emissao = AtUtil.data(rs, "dt_emissao");
                if (emissao == null) emissao = hoje;
                String vencimento = AtUtil.data(rs, "dt_vencimento");
                if (vencimento == null) vencimento = emissao;

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(AtUtil.txt(rs, "nota_fiscal"), 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(parcela(rs), 6));
                    pst.setDouble(7, saldo);
                    pst.setString(8, fit(AtUtil.txt(rs, "nosso_numero"), 20));
                    pst.setString(9, fit(historico(rs), 100));
                    pst.setString(10, "MIGRADO DO SISTEMA ATUAL SISTEMAS: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "receber " + AtUtil.txt(rs, "nota_fiscal")
                        + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando receber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (ign > 0) {
            LOG.info("[AtReceberStep] " + ign + " titulo(s) de fora: baixados, sem saldo ou"
                   + " sem cliente no cadastro.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A parcela é um número só na origem; o LC quer "n/n". */
    static String parcela(ResultSet rs) {
        String n = AtUtil.txt(rs, "parcela").replaceAll("[^0-9]", "").replaceFirst("^0+", "");
        if (n.isEmpty()) return "1/1";
        return n + "/" + n;
    }

    /** O histórico do título: o texto da origem, ou a duplicata. */
    static String historico(ResultSet rs) {
        String t = AtUtil.txt(rs, "texto");
        if (!t.isEmpty()) return t;
        String dup = AtUtil.txt(rs, "duplicata");
        return dup.isEmpty() ? "" : "DUPLICATA " + dup;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

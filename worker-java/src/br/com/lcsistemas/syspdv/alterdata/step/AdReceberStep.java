package br.com.lcsistemas.syspdv.alterdata.step;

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
 * ALTERDATA SHOP ({@code wshop.fluxo} com {@code tptitulo = 'R'}) &rarr;
 * {@code lc_sistemas.receber} (títulos EM ABERTO).
 *
 * <p><b>O financeiro está no banco, não só no Excel.</b> O script do setor trazia receber e
 * pagar de uma planilha exportada do ALTERDATA; as colunas daquela planilha são, uma a uma, as
 * da {@code fluxo}: "Título - Fornecedor/Cliente" é o {@code nmtitulo}, "número" é o
 * {@code nrtitulo}, "Emissão" é {@code dtemissao}, "Valor do título" é {@code vltitulo},
 * "Valor pago" é {@code vlpago} e "Exclusão" é {@code dtexclusao}. Receber e pagar dividem a
 * mesma tabela, separados pelo {@code tptitulo} ({@code R}/{@code P}).
 *
 * <p><b>Em aberto é o que não tem baixa nem exclusão.</b> Na base de referência são 47.549
 * títulos no total e só <b>129 em aberto</b> — 128 a receber (R$ 18.176,60) e 1 a pagar. Todos
 * os 128 têm cliente de verdade no cadastro, nenhum é balcão.
 *
 * <p><b>Este cliente declarou que não usa financeiro</b>, então o mapeamento foi conferido
 * contra a base mas vale sobretudo como norte para as próximas migrações do ALTERDATA.
 *
 * <p>Sem dono no cadastro, o título fica de fora — regra de sempre.
 */
public class AdReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(AdUtil.MAPA_CLIENTE);
        Map<String, Integer> mapaCli = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.info("[AdReceberStep] nenhum cliente no cadastro — receber fica vazio.");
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
                + "'FD', 'CA', '00', ?,?,?,?, '1/1', ?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, "
                + "'', '', '', '', '', ?, ?)");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT f.idpessoa, f.nrtitulo, f.nmtitulo, f.dtemissao, f.dtvencimento, "
              + "f.vltitulo, f.vlpago, f.vldesconto, f.dshistorico, f.nmobservacao, n.dsnatlanc "
              + "FROM " + AdUtil.SCHEMA + ".fluxo f "
              + "LEFT JOIN " + AdUtil.SCHEMA + ".natlanc n ON n.idnatlanc = f.idnatlanc "
              + "WHERE f.tptitulo = 'R' AND f.dtbaixa IS NULL AND f.dtexclusao IS NULL "
              + "ORDER BY f.dtvencimento");

            while (rs.next()) {
                double saldo = saldo(rs);
                if (saldo <= 0) { ign++; continue; }

                String idpessoa = AdUtil.txt(rs, "idpessoa");
                Integer idCliente = idpessoa.isEmpty() ? null : mapaCli.get(idpessoa);
                if (idCliente == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (titulo="
                        + AdUtil.txt(rs, "nrtitulo") + ", nome=" + AdUtil.txt(rs, "nmtitulo") + ")");
                    ign++; continue;
                }

                String emissao = AdUtil.data(rs, "dtemissao");
                if (emissao == null) emissao = hoje;
                String vencimento = AdUtil.data(rs, "dtvencimento");
                if (vencimento == null) vencimento = emissao;

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(AdUtil.txt(rs, "nrtitulo"), 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setDouble(6, saldo);
                    pst.setString(7, fit(historico(rs), 100));
                    pst.setString(8, "MIGRADO DO SISTEMA ALTERDATA: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "receber " + AdUtil.txt(rs, "nrtitulo")
                        + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando receber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (ign > 0) {
            LOG.info("[AdReceberStep] " + ign + " titulo(s) de fora: sem saldo ou sem cliente"
                   + " no cadastro.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * O que ainda falta receber: o título menos o que já entrou e menos o desconto concedido.
     *
     * <p>É a mesma conta do script ({@code Valor do título − Valor pago}) com o desconto
     * incluído: ignorá-lo cobraria do cliente um abatimento que ele já tem. Na base de
     * referência nenhum título em aberto tem pagamento parcial nem desconto, então a conta
     * devolve o próprio valor.
     */
    static double saldo(ResultSet rs) {
        double valor = AdUtil.num(rs, "vltitulo");
        double pago = AdUtil.num(rs, "vlpago");
        double desconto = AdUtil.num(rs, "vldesconto");
        return valor - pago - desconto;
    }

    /** O histórico do título: o que a origem escreveu, ou a natureza do lançamento. */
    static String historico(ResultSet rs) {
        String h = AdUtil.txt(rs, "dshistorico");
        if (!h.isEmpty()) return h;
        String nat = AdUtil.txt(rs, "dsnatlanc");
        if (!nat.isEmpty()) return nat;
        return AdUtil.txt(rs, "nmtitulo");
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

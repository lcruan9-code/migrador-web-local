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
 * FACIL SISTEMAS ({@code APAGAR}) &rarr; {@code lc_sistemas.pagar} (títulos EM ABERTO).
 *
 * <p><b>ATENÇÃO — este step depende de uma decisão do cliente, não do código.</b>
 *
 * <p>O filtro do script é {@code APAGAR_SALDO &gt; 0}, e na base de referência ele devolve
 * <b>todas as 1.693 linhas</b>: R$ 1.477.387,55. Medido no banco de origem:
 *
 * <ul>
 *   <li>{@code APAGAR_PAGO} vale 0,00 nas 1.693 linhas e {@code APAGAR_PAGAMENTO} é NULL em
 *       todas — nenhuma baixa, nunca;</li>
 *   <li>não existe coluna de status, situação ou cancelamento na {@code APAGAR};</li>
 *   <li>a tabela {@code PAGAMENTOS} tem 0 linhas, e nenhuma outra tabela referencia
 *       {@code APAGAR_ID};</li>
 *   <li>a {@code LANCAMENTOS} (188.035 linhas) tem {@code FORNECEDORES_ID} nulo em
 *       <b>todas</b> — é só o lado do caixa e do cliente;</li>
 *   <li>a {@code APAGAR} é cópia 1:1 da {@code COMPRAS}: data, fornecedor e valor batem nos
 *       1.693 títulos.</li>
 * </ul>
 *
 * <p>Ou seja: a loja lança a compra e <b>nunca dá baixa no fornecedor dentro do sistema</b> —
 * ao contrário do contas a receber, que registra a baixa direitinho (209.345 títulos
 * recebidos, com linha na {@code RECEBIMENTOS}). O banco não consegue dizer se a dívida é
 * real; o pagamento pode ter saído pelo banco, fora do sistema.
 *
 * <p>O contrato (seção 5) manda não migrar título já baixado, porque vira cobrança inventada.
 * Aqui não dá para saber qual foi baixado, então o step faz o que o script faz — traz tudo
 * que tem saldo — e <b>grita no log</b> o tamanho do que está trazendo. Se o cliente
 * confirmar que paga fornecedor fora do sistema, o caminho é desmarcar PAGAR na tela do
 * portal: o adapter não monta este step quando ele não está selecionado.
 *
 * <p>Sem fornecedor no cadastro o título fica de fora ({@code where id_fornecedor is not null}
 * no script). Nesta base não há órfão.
 */
public class FsPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Object o = ctx.get(FsUtil.MAPA_FORNECEDOR);
        Map<String, Integer> mapaForn = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaForn == null || mapaForn.isEmpty()) {
            LOG.info("[FsPagarStep] nenhum fornecedor no cadastro — pagar fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        avisarSobreBaixa(ctx);

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0, semDono = 0;
        double soma = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, competencia, parcela, "
                + "valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, "
                + "multa_pag, multa, juros, agencia, conta, conciliado, numero_cheque, "
                + "numero_boleto, historico, valor_arec, obs) "
                // 10 interrogacoes: id_fornecedor, documento, lancamento, emissao, vencimento,
                // valor_original, valor, historico, valor_arec e obs.
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', ?, '', "
                + "?,?,?,NULL,'1/1', ?,?,0.000,0.000,NULL,0.000,0.000, 0.000,0.000, "
                + "'','','','','', ?,?,?)");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT APAGAR_ID, FORNECEDORES_ID, APAGAR_DOCUMENTO, APAGAR_EMISSAO, "
              + "APAGAR_VENCIMENTO, APAGAR_SALDO, APAGAR_OBSERVACAO "
              + "FROM APAGAR WHERE APAGAR_SALDO > 0 ORDER BY APAGAR_VENCIMENTO");

            while (rs.next()) {
                double valor = FsUtil.num(rs, "APAGAR_SALDO");
                if (valor <= 0) { ign++; continue; }

                String codigo = FsUtil.txt(rs, "FORNECEDORES_ID");
                Integer idForn = codigo.isEmpty() ? null : mapaForn.get(codigo);
                if (idForn == null) { semDono++; ign++; continue; }

                String emissao = FsUtil.data(rs, "APAGAR_EMISSAO");
                if (emissao == null) emissao = hoje;
                String vencimento = FsUtil.data(rs, "APAGAR_VENCIMENTO");
                if (vencimento == null) vencimento = emissao;
                // Regra do script: documento vazio vira '00'.
                String doc = FsUtil.txt(rs, "APAGAR_DOCUMENTO");
                if (doc.isEmpty()) doc = "00";

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(doc, 20));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setDouble(6, valor);
                    pst.setDouble(7, valor);
                    pst.setString(8, "MIGRACAO: " + hoje);
                    pst.setDouble(9, valor);
                    pst.setString(10, obs(rs, doc));
                    pst.executeUpdate();
                    ins++;
                    soma += valor;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "pagar doc=" + doc + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando pagar: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[FsPagarStep] " + ins + " titulo(s) a pagar migrado(s), somando "
               + String.format("%.2f", Double.valueOf(soma)) + ".");
        if (semDono > 0) {
            LOG.info("[FsPagarStep] " + semDono + " titulo(s) sem fornecedor no cadastro do LC.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Mede, na hora, se a origem registra <b>alguma</b> baixa de fornecedor — e avisa quando
     * não registra.
     *
     * <p>Não é enfeite de log: é a diferença entre "a loja deve isto" e "a loja lança a compra
     * e paga pelo banco". Quem ler o log da migração precisa ver a conta antes de o cliente
     * abrir o contas a pagar do LC e encontrar uma dívida que não reconhece.
     */
    private void avisarSobreBaixa(MigracaoContext ctx) {
        Statement st = null; ResultSet rs = null;
        try {
            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT COUNT(*), SUM(APAGAR_SALDO), "
              + "SUM(CASE WHEN APAGAR_PAGAMENTO IS NOT NULL THEN 1 ELSE 0 END), "
              + "SUM(CASE WHEN APAGAR_PAGO > 0 THEN 1 ELSE 0 END) FROM APAGAR");
            if (!rs.next()) return;
            int total = rs.getInt(1);
            double saldo = rs.getDouble(2);
            int comData = rs.getInt(3);
            int comPago = rs.getInt(4);
            LOG.info("[FsPagarStep] APAGAR na origem: " + total + " titulo(s), saldo total "
                   + String.format("%.2f", Double.valueOf(saldo)) + "; com data de pagamento: "
                   + comData + "; com valor pago: " + comPago + ".");
            if (total > 0 && comData == 0 && comPago == 0) {
                LOG.warning("[FsPagarStep] A origem NAO registra nenhuma baixa de fornecedor:"
                    + " os " + total + " titulos entram como EM ABERTO, somando "
                    + String.format("%.2f", Double.valueOf(saldo)) + "."
                    + " Confirme com o cliente se ele paga fornecedor fora do sistema antes de"
                    + " entregar — se pagar, desmarque PAGAR na tela do portal e migre de novo.");
            }
        } catch (SQLException e) {
            LOG.warning("[FsPagarStep] nao consegui medir a baixa da APAGAR: " + e.getMessage());
        } finally { close(rs); close(st); }
    }

    /** A observação da origem e o documento, como o script monta. */
    private static String obs(ResultSet rs, String doc) {
        StringBuilder sb = new StringBuilder("OBS: ");
        sb.append(FsUtil.txt(rs, "APAGAR_OBSERVACAO"));
        sb.append("\nDOCUMENTO: ").append(doc);
        return sb.toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

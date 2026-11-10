package br.com.lcsistemas.syspdv.hos.step;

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
 * HOS ({@code FIN_CONTAS_PAGAR}) &rarr; {@code lc_sistemas.pagar}.
 *
 * <h3>O filtro do script do setor devolve zero</h3>
 *
 * <p>O script filtra {@code pago = 'Não'}. O banco grava <b>{@code 'NÃO'}</b> — maiúsculo,
 * com til. Medido em 10/11/2026: com o literal do script, <b>0 linhas</b>; com o literal
 * certo, <b>419 títulos somando R$ 312.678,68</b>. Um step que sai com zero e sem erro
 * nenhum passa despercebido na conferência, e o cliente recebe a migração sem o contas a
 * pagar.
 *
 * <p><b>E {@code PAGO} nem é uma coluna armazenada:</b> é calculada, por
 * {@code TOTAL_PAGO_LIQUIDO >= TOTAL}. Por isso aqui o filtro compara os números, em vez de
 * depender de como o texto foi escrito — o mesmo resultado, sem depender de acento.
 *
 * <h3>O valor é o que está em aberto, não o do título</h3>
 *
 * <p>O script leva {@code VALOR} para todos os campos. Nesta base dá no mesmo, porque nenhum
 * título tem pagamento parcial (os 419 estão integralmente em aberto, e a soma de
 * {@code VALOR_TOTAL_ABERTO} é a mesma R$ 312.678,68). Mas num cliente com pagamento parcial
 * {@code VALOR} cobraria de novo o que já foi pago — contrato §5, "só o que está em aberto".
 * Então: {@code valor_original} é o título cheio e {@code valor} é o que falta pagar.
 *
 * <p>O fornecedor vem do mapa do {@link HosFornecedorStep}, por {@code COD_CEDENTE}. Na base
 * medida, os 419 títulos casam com fornecedor — nenhum fica para trás.
 */
public class HosPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<String, Integer> mapaFornecedor = mapaDo(ctx, HosFornecedorStep.CHAVE_MAPA);
        String hoje = new java.text.SimpleDateFormat("dd/MM/yyyy")
            .format(new java.util.Date());

        int ins = 0, err = 0, semFornecedor = 0, cancelados = 0;
        double total = 0.0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, competencia, parcela, "
                + "valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, "
                + "multa_pag, multa, juros, agencia, conta, conciliado, numero_cheque, "
                + "numero_boleto, historico, valor_arec, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR
                + ", " + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", "
                + "'FP', 'CA', '00', ?, ?, ?, ?, NULL, ?, ?, ?, 0.000, 0.000, NULL, 0.000, "
                + "0.000, 0.000, 0.000, '', '', '', '', '', ?, ?, ?)");

            st = fb.createStatement();
            // O filtro é numérico: PAGO é coluna calculada (TOTAL_PAGO_LIQUIDO >= TOTAL) e
            // comparar o texto 'NÃO' dependeria do acento chegar intacto.
            rs = st.executeQuery(
                "SELECT p.CODIGO, p.DESCRICAO, p.COD_CEDENTE, p.DATA_EMISSAO, p.DATA_VCTO, "
                + "p.PARCELA, p.NUM_PARCELAS, p.VALOR, p.VALOR_TOTAL_ABERTO, p.TOTAL, "
                + "p.NUM_DOCUMENTO, p.TIPO_NOTA, p.COD_MOTIVO_CANCELADO "
                + "FROM FIN_CONTAS_PAGAR p "
                + "WHERE p.COD_EMPRESA = " + ID_EMPRESA + " "
                + "  AND p.DATA_CANCELADO IS NULL "
                + "  AND p.TOTAL_PAGO_LIQUIDO < p.TOTAL "
                + "ORDER BY p.DATA_VCTO");

            while (rs.next()) {
                String codCedente = HosUtil.numeroInteiro(rs, "COD_CEDENTE");
                Integer idFornecedor = mapaFornecedor.get(codCedente);
                if (idFornecedor == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor no cadastro (cedente="
                        + codCedente + ", titulo=" + HosUtil.numeroInteiro(rs, "CODIGO") + ")");
                    semFornecedor++;
                    continue;
                }

                // Cancelado sem data de cancelamento: a origem marca os dois jeitos, e o
                // script só olha a data. Aqui ele passa, mas o operador fica sabendo.
                if (!HosUtil.numeroInteiro(rs, "COD_MOTIVO_CANCELADO").isEmpty()) cancelados++;

                double emAberto = HosUtil.num(rs, "VALOR_TOTAL_ABERTO");
                if (emAberto <= 0) emAberto = HosUtil.num(rs, "VALOR");

                java.sql.Date emissao = rs.getDate("DATA_EMISSAO");
                if (emissao == null) emissao = new java.sql.Date(System.currentTimeMillis());
                java.sql.Date vencimento = rs.getDate("DATA_VCTO");
                if (vencimento == null) vencimento = emissao;

                try {
                    pst.setInt(1,     idFornecedor.intValue());
                    pst.setString(2,  fit(HosUtil.txt(rs.getString("NUM_DOCUMENTO")), 12));
                    pst.setDate(3,    emissao);
                    pst.setTimestamp(4, new java.sql.Timestamp(emissao.getTime()));
                    pst.setDate(5,    vencimento);
                    pst.setString(6,  fit(parcela(rs), 6));
                    pst.setDouble(7,  HosUtil.num(rs, "VALOR"));
                    pst.setDouble(8,  emAberto);
                    pst.setString(9,  "Migracao: " + hoje);
                    pst.setDouble(10, emAberto);
                    pst.setString(11, "FORNECEDOR: " + HosUtil.txt(rs.getString("DESCRICAO"))
                        + "\nDOCUMENTO: " + HosUtil.txt(rs.getString("NUM_DOCUMENTO"))
                        + "\nTIPO: " + HosUtil.txt(rs.getString("TIPO_NOTA")));
                    pst.executeUpdate();
                    ins++;
                    total += emAberto;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "pagar titulo="
                        + HosUtil.numeroInteiro(rs, "CODIGO") + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo FIN_CONTAS_PAGAR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[HosPagarStep] " + ins + " titulo(s) em aberto, somando "
            + (Math.round(total * 100.0) / 100.0) + " | " + semFornecedor
            + " sem fornecedor no destino | " + cancelados
            + " com motivo de cancelamento mas sem data de cancelamento.");
        if (cancelados > 0) {
            guardarAmostraErro(ctx, "ATENCAO: " + cancelados + " titulo(s) tem motivo de "
                + "cancelamento preenchido mas nao tem data de cancelamento - foram migrados, "
                + "como no criterio do setor. Conferir com o cliente.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, semFornecedor);
        contarErros(ctx, err);
    }

    /**
     * "1/3" em vez do "1/1" do script.
     *
     * <p>O script escreve {@code parcela/parcela}, o que mostra "3/3" na terceira parcela de
     * um título de três — some a informação de quantas são. A origem tem
     * {@code NUM_PARCELAS}, que conta as parcelas do mesmo título.
     */
    private static String parcela(ResultSet rs) throws SQLException {
        String p = HosUtil.numeroInteiro(rs, "PARCELA");
        if (p.isEmpty()) p = "1";
        String n = HosUtil.numeroInteiro(rs, "NUM_PARCELAS");
        if (n.isEmpty()) n = p;
        try {
            if (Integer.parseInt(n) < Integer.parseInt(p)) n = p;
        } catch (NumberFormatException e) {
            n = p;
        }
        return p + "/" + n;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> mapaDo(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return (o instanceof Map) ? (Map<String, Integer>) o : new HashMap<String, Integer>();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

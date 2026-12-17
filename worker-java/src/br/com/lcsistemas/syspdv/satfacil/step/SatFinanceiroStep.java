package br.com.lcsistemas.syspdv.satfacil.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * SAT FÁCIL — {@code CONTAS_RECEBER} e {@code CONTAS_PAGAR}. Só o que está EM ABERTO,
 * como manda o CONTRATO_MIGRACAO.md §5.
 *
 * <h3>Atenção: as duas tabelas estavam VAZIAS na base medida</h3>
 *
 * <p>MEDIDO em 17/12/2026: {@code CONTAS_RECEBER} 0 linhas, {@code CONTAS_PAGAR} 0,
 * {@code CONTAS_RECEBER_PAGAMENTOS} 0. A loja usa o sistema só como PDV. Logo, o critério
 * de "em aberto" abaixo foi deduzido do SCHEMA e <b>nunca foi conferido contra dado real</b>
 * — a primeira base de SATFACIL com financeiro TEM de ser conferida antes de entregar.
 *
 * <ul>
 *   <li><b>Receber:</b> a tabela <b>não tem coluna de status, de baixa nem de saldo</b> —
 *       lidas as 35 colunas uma a uma. Os pagamentos moram noutra tabela
 *       ({@code CONTAS_RECEBER_PAGAMENTOS}), o que indica que {@code CONTAS_RECEBER} guarda
 *       o título enquanto ele existe. Migra-se tudo que estiver lá, com
 *       {@code valor_original = VALOR_PARCELA}. <b>Não</b> se soma {@code VALOR_JUROS}:
 *       juros são da tela, não do título.</li>
 *   <li><b>Pagar:</b> aqui existe {@code SITUACAO VARCHAR(2)}, {@code VALOR_PAGO} e
 *       {@code DATA_PAGTO}. O filtro usa a <b>data de pagamento e o saldo</b>, não a
 *       SITUACAO: nos sistemas deste projeto o campo de status já mentiu antes (MEGASYS),
 *       enquanto a data de baixa não mente.</li>
 * </ul>
 */
public final class SatFinanceiroStep {

    private SatFinanceiroStep() {}

    // =========================================================================
    //  CONTAS_RECEBER → receber
    // =========================================================================
    public static class Receber extends StepBase {

        @Override public String getNome() { return "ReceberStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn();
            Connection my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.receber");
            execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

            Map<Integer, Integer> mapaCliente = ctx.getMapaCliente();
            int ins = 0, err = 0, semCliente = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery(
                    "SELECT CODIGO, DOCUMENTO, CODIGO_CLIENTE, DATA_EMISSAO, DATA_VENCIMENTO, "
                    + "VALOR_PARCELA, VALOR_FATURADO, FATURA, OBS1 "
                    + "FROM CONTAS_RECEBER "
                    + "WHERE COALESCE(VALOR_PARCELA, VALOR_FATURADO, 0) > 0 "
                    + "ORDER BY CODIGO");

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
                    + "?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', '', ?)");

                while (rs.next()) {
                    Integer codCli = toIntOrNull(rs.getString("CODIGO_CLIENTE"));
                    Integer idCliente = codCli == null || mapaCliente == null
                                      ? null : mapaCliente.get(codCli);
                    // Sem cliente no destino o título vira órfão e o LC não abre a tela.
                    if (idCliente == null) { semCliente++; contarIgnorados(ctx, 1); continue; }

                    try {
                        String emissao = SatProdutoStep.dataOuVazio(rs.getString("DATA_EMISSAO"));
                        String venc    = SatProdutoStep.dataOuVazio(rs.getString("DATA_VENCIMENTO"));
                        Double valor = SatPessoasStep.toDoubleOuZero(rs.getString("VALOR_PARCELA"));
                        if (valor == null || valor <= 0d) {
                            valor = SatPessoasStep.toDoubleOuZero(rs.getString("VALOR_FATURADO"));
                        }

                        pst.setInt(1, idCliente.intValue());
                        pst.setString(2, fit(SatCadastrosStep.txt(rs.getString("DOCUMENTO")), 20));
                        pst.setString(3, emissao);
                        pst.setString(4, emissao);
                        pst.setString(5, venc);
                        pst.setString(6, parcelaOuUm(rs.getString("FATURA")));
                        pst.setDouble(7, valor == null ? 0d : valor.doubleValue());
                        pst.setString(8, fit(SatCadastrosStep.txt(rs.getString("OBS1")), 100));
                        pst.executeUpdate();
                        ins++;
                    } catch (SQLException e) {
                        LOG.warning("[" + getNome() + "] codigo=" + rs.getString("CODIGO")
                                    + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "receber -> " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo CONTAS_RECEBER: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            if (semCliente > 0) {
                LOG.info("[" + getNome() + "] " + semCliente + " titulo(s) sem cliente no destino.");
            }
            contarInseridos(ctx, ins);
            contarErros(ctx, err);
        }

        @Override
        public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
        }
    }

    // =========================================================================
    //  CONTAS_PAGAR → pagar
    // =========================================================================
    public static class Pagar extends StepBase {

        @Override public String getNome() { return "PagarStep"; }

        @Override
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn();
            Connection my = ctx.getDestinoConn();

            exec(my, "DELETE FROM lc_sistemas.pagar");
            execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

            Map<Integer, Integer> mapaForn = ctx.getMapaFornecedor();
            int ins = 0, err = 0, semFornecedor = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                // EM ABERTO pela DATA DE BAIXA e pelo SALDO, não pela SITUACAO — ver javadoc.
                rs = st.executeQuery(
                    "SELECT ID_DOCUMENTO, NUM_DOCUMENTO, CODIGO_FORNECEDOR, DATA_EMISSAO, "
                    + "VENCIMENTO, VALOR, VALOR_PAGO, PARCELA, OBSERVACAO "
                    + "FROM CONTAS_PAGAR "
                    + "WHERE DATA_PAGTO IS NULL "
                    + "  AND (COALESCE(VALOR, 0) - COALESCE(VALOR_PAGO, 0)) > 0 "
                    + "ORDER BY ID_DOCUMENTO");

                pst = prepararInsert(my,
                    "INSERT INTO lc_sistemas.pagar("
                    + "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, "
                    + "id_contamovimento, tipo, status, documento, numero_nf, lancamento, "
                    + "emissao, vencimento, parcela, valor_original, valor, valor_desc, "
                    + "valor_pag, data_pag, juros_pag, multa_pag, multa, juros, agencia, "
                    + "conta, conciliado, numero_cheque, numero_boleto, historico, "
                    + "valor_arec, obs) "
                    + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
                    + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", "
                    + "'FP', 'CA', ?, '', ?, ?, ?, ?, ?, ?, 0.000, 0.000, NULL, "
                    + "0.000, 0.000, 0.000, 0.000, '', '', '', '', '', '', 0.000, ?)");

                while (rs.next()) {
                    Integer codForn = toIntOrNull(rs.getString("CODIGO_FORNECEDOR"));
                    Integer idForn = codForn == null || mapaForn == null
                                   ? null : mapaForn.get(codForn);
                    // Nunca cair no fornecedor PADRÃO (id 1) — lição do PALLAS.
                    if (idForn == null) { semFornecedor++; contarIgnorados(ctx, 1); continue; }

                    try {
                        String emissao = SatProdutoStep.dataOuVazio(rs.getString("DATA_EMISSAO"));
                        String venc    = SatProdutoStep.dataOuVazio(rs.getString("VENCIMENTO"));
                        Double total = SatPessoasStep.toDoubleOuZero(rs.getString("VALOR"));
                        Double pago  = SatPessoasStep.toDoubleOuZero(rs.getString("VALOR_PAGO"));
                        // O que o cliente ainda deve, não o valor cheio do título.
                        double saldo = (total == null ? 0d : total) - (pago == null ? 0d : pago);

                        pst.setInt(1, idForn.intValue());
                        pst.setString(2, fit(SatCadastrosStep.txt(rs.getString("NUM_DOCUMENTO")), 20));
                        pst.setString(3, emissao);
                        pst.setString(4, emissao);
                        pst.setString(5, venc);
                        pst.setString(6, parcelaOuUm(rs.getString("PARCELA")));
                        pst.setDouble(7, saldo);
                        pst.setDouble(8, saldo);
                        pst.setString(9, fit(SatCadastrosStep.txt(rs.getString("OBSERVACAO")), 100));
                        pst.executeUpdate();
                        ins++;
                    } catch (SQLException e) {
                        LOG.warning("[" + getNome() + "] doc=" + rs.getString("ID_DOCUMENTO")
                                    + ": " + e.getMessage());
                        guardarAmostraErro(ctx, "pagar -> " + e.getMessage());
                        err++;
                    }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo CONTAS_PAGAR: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            if (semFornecedor > 0) {
                LOG.info("[" + getNome() + "] " + semFornecedor + " titulo(s) sem fornecedor no destino.");
            }
            contarInseridos(ctx, ins);
            contarErros(ctx, err);
        }

        @Override
        public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
        }
    }

    /** "1/1" quando a origem não diz a parcela. */
    static String parcelaOuUm(String bruto) {
        String s = SatCadastrosStep.txt(bruto);
        return s.isEmpty() ? "1/1" : SatCadastrosStep.corta(s, 10);
    }
}

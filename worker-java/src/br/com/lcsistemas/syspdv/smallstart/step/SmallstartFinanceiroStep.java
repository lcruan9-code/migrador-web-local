package br.com.lcsistemas.syspdv.smallstart.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Financeiro do SMALL START — títulos EM ABERTO, como o script filtra:
 * {@code RECEBER.RECEBIMENT is null} e {@code PAGAR.PAGAMENTO is null}.
 *
 * <p>Nos dois casos a origem aponta para a pessoa <b>pelo nome</b> (não por código):
 * o script faz {@code join lc_sistemas.cliente c on r.nome = c.nome} e
 * {@code join lc_sistemas.fornecedor f on f.nome = pagar.nome}. Aqui isso vira consulta ao mapa
 * que Cliente/Fornecedor publicaram.
 *
 * <p><b>Divergência declarada:</b> o script joga o título sem cliente para o cliente 1
 * ({@code update ... set id_cliente = 1 where id_cliente is null}) — está marcado como
 * "## ANALISAR" no próprio script. Não replico: título sem cliente resolvido é ignorado e
 * contabilizado, porque pendurar dívida no cliente errado é pior que não migrar a dívida.
 */
public abstract class SmallstartFinanceiroStep extends SmallstartStepBase {

    /** id_planocontas do RECEBER conforme o script (o padrão do worker é 29). */
    static final int ID_PLANOCONTAS_REC_SMALLSTART = 28;
    /** id_planocontas do PAGAR conforme o script (o padrão do worker é 108). */
    static final int ID_PLANOCONTAS_PAG_SMALLSTART = 36;

    /** RECEBER ← RECEBER (RECEBIMENT nulo). */
    public static class Receber extends SmallstartFinanceiroStep {
        @Override public String getNome() { return "ReceberStep"; }

        @Override
        @SuppressWarnings("unchecked")
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn(), my = ctx.getDestinoConn();
            Map<String, Integer> mapaCli = (Map<String, Integer>) ctx.get("mapaClienteSmallstart");
            if (mapaCli == null || mapaCli.isEmpty()) {
                LOG.warning("[SmallstartReceberStep] mapaClienteSmallstart ausente — receber vazio.");
                contarInseridos(ctx, 0); return;
            }

            exec(my, "DELETE FROM lc_sistemas.receber");

            int ins = 0, ign = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery(
                    "SELECT NOME, DOCUMENTO, EMISSAO, VENCIMENTO, VALOR_DUPL, HISTORICO "
                    + "FROM RECEBER WHERE RECEBIMENT IS NULL");

                pst = my.prepareStatement(
                    "INSERT INTO lc_sistemas.receber("
                    + "id_cliente, id_operador, id_usuario, id_cobrador, id_vendedor, id_empresa, "
                    + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
                    + "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, "
                    + "valor_original, valor_rec, juros_rec, multa_rec, valor_arec, valor_desconto, "
                    + "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, obs) "
                    + "VALUES (?," + ID_OPERADOR + "," + ID_USUARIO + "," + ID_COBRADOR + ","
                    + ID_VENDEDOR + "," + ID_EMPRESA + "," + ID_PAGAMENTO_REC + ","
                    + ID_PLANOCONTAS_REC_SMALLSTART + "," + ID_CONTAMOV_REC + ",0,"
                    + "'FD','CA','00',?,?,?,?,'1/1',?,0.000,0.000,0.000,0.000,0.000,"
                    + "'','','','','',?,?)");

                while (rs.next()) {
                    String nome = sCol(rs, "NOME");
                    Integer idCli = mapaCli.get(nome.toUpperCase());
                    if (idCli == null) { ign++; continue; }   // não pendura no cliente 1

                    String doc = sCol(rs, "DOCUMENTO");
                    Date emissao = dataCol(rs, "EMISSAO");
                    try {
                        pst.setInt(1, idCli.intValue());
                        pst.setString(2, fit(doc, 20));
                        setDataOrNull(pst, 3, emissao);
                        if (emissao == null) pst.setNull(4, Types.TIMESTAMP);
                        else pst.setTimestamp(4, Timestamp.valueOf(emissao.toString() + " 23:59:59"));
                        setDataOrNull(pst, 5, dataCol(rs, "VENCIMENTO"));
                        pst.setDouble(6, dCol(rs, "VALOR_DUPL"));
                        pst.setString(7, fit("MIGRACAO SMALLSTART", 255));
                        pst.setString(8, fit("CLIENTE: " + nome + "\nHIST: " + sCol(rs, "HISTORICO"), 255));
                        pst.executeUpdate();
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "receber documento=" + doc + " → " + e.getMessage());
                        err++;
                    }
                    if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo RECEBER: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
        }

        @Override public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
        }
    }

    /** PAGAR ← PAGAR (PAGAMENTO nulo), fornecedor por nome. */
    public static class Pagar extends SmallstartFinanceiroStep {
        @Override public String getNome() { return "PagarStep"; }

        @Override
        @SuppressWarnings("unchecked")
        public void execute(MigracaoContext ctx) throws MigracaoException {
            Connection fb = ctx.getOrigemConn(), my = ctx.getDestinoConn();
            Map<String, Integer> mapaForn = (Map<String, Integer>) ctx.get("mapaFornecedorSmallstart");
            if (mapaForn == null || mapaForn.isEmpty()) {
                LOG.warning("[SmallstartPagarStep] mapaFornecedorSmallstart ausente — pagar vazio. "
                    + "O grupo 'pagar' depende de 'fornecedores'.");
                contarInseridos(ctx, 0); return;
            }

            exec(my, "DELETE FROM lc_sistemas.pagar");

            int ins = 0, ign = 0, err = 0;
            Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
            try {
                st = fb.createStatement();
                rs = st.executeQuery(
                    "SELECT NOME, DOCUMENTO, NUMERONF, EMISSAO, VENCIMENTO, VALOR_DUPL, HISTORICO "
                    + "FROM PAGAR WHERE PAGAMENTO IS NULL");

                pst = my.prepareStatement(
                    "INSERT INTO lc_sistemas.pagar("
                    + "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, "
                    + "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, "
                    + "vencimento, parcela, valor_original, valor, historico, obs) "
                    + "VALUES (?," + ID_USUARIO + "," + ID_EMPRESA + "," + ID_PAGAMENTO_PAGAR + ","
                    + ID_PLANOCONTAS_PAG_SMALLSTART + "," + ID_CONTAMOV_PAGAR + ",'FP','CA',?,?,?,?,?,"
                    + "'1/1',?,?,?,'MIGRACAO SMALLSTART')");

                while (rs.next()) {
                    String nome = sCol(rs, "NOME");
                    Integer idForn = mapaForn.get(nome.toUpperCase());
                    if (idForn == null) { ign++; continue; }

                    String doc = sCol(rs, "DOCUMENTO");
                    Date emissao = dataCol(rs, "EMISSAO");
                    double valor = dCol(rs, "VALOR_DUPL");
                    try {
                        pst.setInt(1, idForn.intValue());
                        pst.setString(2, fit(doc, 20));
                        pst.setString(3, fit(sCol(rs, "NUMERONF"), 20));
                        setDataOrNull(pst, 4, emissao);
                        if (emissao == null) pst.setNull(5, Types.TIMESTAMP);
                        else pst.setTimestamp(5, Timestamp.valueOf(emissao.toString() + " 23:59:59"));
                        setDataOrNull(pst, 6, dataCol(rs, "VENCIMENTO"));
                        pst.setDouble(7, valor);
                        pst.setDouble(8, valor);
                        pst.setString(9, fit(sCol(rs, "HISTORICO"), 255));
                        pst.executeUpdate();
                        ins++;
                    } catch (SQLException e) {
                        guardarAmostraErro(ctx, "pagar documento=" + doc + " → " + e.getMessage());
                        err++;
                    }
                    if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
                }
                my.commit();
            } catch (SQLException e) {
                throw new MigracaoException(getNome(), "Erro lendo PAGAR: " + e.getMessage(), e);
            } finally { close(rs); close(st); close(pst); }

            contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
        }

        @Override public void rollback(MigracaoContext ctx) {
            execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
        }
    }
}

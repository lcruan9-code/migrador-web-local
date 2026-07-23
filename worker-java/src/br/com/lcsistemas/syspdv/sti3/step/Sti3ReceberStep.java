package br.com.lcsistemas.syspdv.sti3.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * STI3 (MySQL sti3database.cond_pagto + vendas) → lc_sistemas.receber
 *
 * <p>SCRIPT.txt (linhas 316-349): parcelas em aberto (dataPagto IS NULL) de vendas
 * (codVenda NOT NULL) da empresa 1. Ligação: {@code cond_pagto.codVenda → vendas.codigo →
 * vendas.codCli} (= cliente.numero_cartao = clientes.codigo_cliente) → mapaCliente. Ignora
 * registros sem cliente mapeado. valor_original = valor - (valorPagto + desconto).
 *
 * <p>Defaults (.txt): id_pagamento=6, id_planocontas=28, id_contamovimento=1, id_convenio=0,
 * tipo='FD', status='CA', documento='00', parcela='N/N', historico='MIGRACAO: ...'.
 */
@SuppressWarnings("unchecked")
public class Sti3ReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    private static final int ID_PLANOCONTAS_STI3 = 28;   // SCRIPT usa 28 (não a constante 29)

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        Map<String, Integer> mapaCli = (Map<String, Integer>) ctx.get("mapaClienteSti3");
        if (mapaCli == null) {
            LOG.warning("[Sti3ReceberStep] mapaClienteSti3 ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT cp.numDocto, cp.dataEmissao, cp.vencimento, cp.parcela, cp.valor, " +
                "cp.valorPagto, cp.desconto, cp.codVenda, v.codCli " +
                "FROM sti3database.cond_pagto cp " +
                "INNER JOIN sti3database.vendas v ON v.codigo = cp.codVenda " +
                "WHERE cp.dataPagto IS NULL AND cp.codVenda IS NOT NULL AND v.codEmp = 1");

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.receber(" +
                "id_empresa, id_cliente, id_usuario, id_cobrador, id_vendedor, id_operador, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
                "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, " +
                "valor_arec, valor_desconto, agencia, conta, conciliado, numero_cheque, " +
                "numero_boleto, historico, obs) " +
                "VALUES (1,?,1,1,1,1, ?,?,1,0, 'FD','CA','00',?, ?,?,?,?, " +
                "        ?,0.000,NULL,0.000,0.000,0.000, 0.000,0.000,'','','','', '',?,?)");

            String hoje    = new Date(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String numdoc  = s(rs.getString("numDocto"));
                Date   dataEm  = safeGetDate(rs, "dataEmissao");
                Date   vencto  = safeGetDate(rs, "vencimento");
                String parcela = s(rs.getString("parcela"));
                double valor   = clamp(rs.getDouble("valor"));
                double valorPg = clamp(rs.getDouble("valorPagto"));
                double descto  = clamp(rs.getDouble("desconto"));
                String codVenda= s(rs.getString("codVenda"));
                String codCli  = s(rs.getString("codCli"));

                Integer idCli = mapaCli.get(codCli);
                if (idCli == null) { ign++; continue; }

                double valorOrig = valor - (valorPg + descto);
                String lancStr   = (dataEm != null ? dataEm.toString() : hoje);
                String emissao   = lancStr + " " + horaNow;
                String parc      = parcela + "/" + parcela;
                String obs = "VENDA: " + codVenda + "\nPAGO RS: " + fmt(valorPg)
                    + "\nDESCONTO RS: " + fmt(descto) + "\nCLIENTE STI3: " + codCli;

                try {
                    pst.setInt(1, idCli);
                    pst.setInt(2, ID_PAGAMENTO_REC);           // 6
                    pst.setInt(3, ID_PLANOCONTAS_STI3);        // 28
                    pst.setString(4, fit(numdoc, 15));         // n_documento
                    pst.setString(5, lancStr);                 // lancamento (date)
                    pst.setString(6, emissao);                 // emissao (datetime)
                    if (vencto != null) pst.setDate(7, vencto); else pst.setNull(7, Types.DATE);
                    pst.setString(8, fit(parc, 6));            // parcela
                    pst.setDouble(9, valorOrig);               // valor_original
                    pst.setString(10, "MIGRACAO: " + hoje);    // historico (longtext)
                    pst.setString(11, obs);                    // obs (longtext)
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[Sti3ReceberStep] codVenda=" + codVenda + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber codVenda=" + codVenda + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cond_pagto/vendas: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String fmt(double v) { return String.format(java.util.Locale.US, "%.2f", v); }
    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback Sti3ReceberStep");
    }
}

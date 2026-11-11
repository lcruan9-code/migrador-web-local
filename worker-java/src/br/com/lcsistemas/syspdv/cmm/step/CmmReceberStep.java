package br.com.lcsistemas.syspdv.cmm.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * CMM SISTEMAS (SQL Server dbo.ContasReceber) → lc_sistemas.receber
 *
 * <p>SCRIPT: source onde {@code Situacao='A' and CodFil=1}, resolvido via CodCli →
 * mapaClienteCmm (pula a linha se não casar). id_pagamento=6, <b>id_planocontas=28</b>
 * (diferente da constante padrão do worker, 29 — conforme o SCRIPT deste sistema), demais IDs
 * fixos (empresa/usuário/cobrador/vendedor/operador/contamovimento=1, convênio=0), tipo='FD',
 * status='CA', documento='00' fixo, n_documento=NumDoc, parcela=Parcela concatenado consigo
 * mesmo ("1/1"). <b>valor_original = Valor − Recebido</b> (saldo em aberto, nunca o valor
 * bruto da nota). obs = DESCRICAO + NUMERO VENDA.
 */
@SuppressWarnings("unchecked")
public class CmmReceberStep extends StepBase {

    /** id_planocontas do RECEBER conforme SCRIPT CMM (difere da constante padrão 29). */
    private static final int ID_PLANOCONTAS_REC_CMM = 28;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaCli = (Map<String, Integer>) ctx.get("mapaClienteCmm");
        if (mapaCli == null) {
            LOG.warning("[CmmReceberStep] mapaClienteCmm ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CodCli, NumDoc, DataEmissao, DataVencimento, Parcela, Valor, Recebido, " +
                "Descricao, NumVenda " +
                "FROM dbo.ContasReceber WHERE Situacao = 'A' AND CodFil = 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_operador, id_empresa, id_usuario, id_cobrador, id_vendedor, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
                "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, " +
                "valor_arec, valor_desconto, historico, obs) " +
                "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,?, ?,?,?,?, ?, " +
                "0.000, NULL, 0.000, 0.000, 0.000, 0.000, 0.000, ?, ?)");

            String stamp = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String codCli = s(rs.getString("CodCli"));
                Integer idCli = mapaCli.get(codCli);
                if (idCli == null) { ign++; continue; }

                String numDoc = s(rs.getString("NumDoc"));
                Date emissao = safeGetDate(rs, "DataEmissao");
                Date vencto  = safeGetDate(rs, "DataVencimento");
                int parcelaNum = rs.getInt("Parcela");
                double valor    = clamp(numBR(rs, "Valor"));
                double recebido = clamp(numBR(rs, "Recebido"));
                String descricao = s(rs.getString("Descricao"));
                String numVenda  = s(rs.getString("NumVenda"));

                String emiStr = (emissao != null ? emissao.toString()
                    : new Date(System.currentTimeMillis()).toString());
                String emiDatetime = emiStr + " " + new Time(System.currentTimeMillis()).toString();
                String parcela = parcelaNum + "/" + parcelaNum;
                double valorOriginal = valor - recebido;
                String obs = "DESCRICAO: " + descricao + "\nNUMERO VENDA: " + numVenda;

                try {
                    int i = 1;
                    pst.setInt(i++, idCli);
                    pst.setInt(i++, ID_OPERADOR);
                    pst.setInt(i++, ID_EMPRESA);
                    pst.setInt(i++, ID_USUARIO);
                    pst.setInt(i++, ID_COBRADOR);
                    pst.setInt(i++, ID_VENDEDOR);
                    pst.setInt(i++, ID_PAGAMENTO_REC);
                    pst.setInt(i++, ID_PLANOCONTAS_REC_CMM);
                    pst.setInt(i++, ID_CONTAMOV_REC);
                    pst.setInt(i++, 0); // id_convenio (SCRIPT usa 0, não a constante 1)
                    pst.setString(i++, "FD");
                    pst.setString(i++, "CA");
                    pst.setString(i++, "00");
                    pst.setString(i++, fit(numDoc, 15));
                    pst.setString(i++, emiStr);
                    pst.setString(i++, emiDatetime);
                    if (vencto != null) pst.setDate(i++, vencto); else pst.setNull(i++, Types.DATE);
                    pst.setString(i++, fit(parcela, 6));
                    pst.setDouble(i++, valorOriginal);
                    pst.setString(i++, "MIGRACAO CMM SISTEMAS: " + stamp);
                    pst.setString(i++, obs);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[CmmReceberStep] CodCli=" + codCli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber CodCli=" + codCli + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo ContasReceber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback CmmReceberStep");
    }
}

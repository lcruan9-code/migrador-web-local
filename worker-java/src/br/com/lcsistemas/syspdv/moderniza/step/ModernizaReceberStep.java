package br.com.lcsistemas.syspdv.moderniza.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * MODERNIZA (SQL Server dbo.documento_receber WHERE data_quitacao IS NULL) → lc_sistemas.receber
 *
 * <p>SCRIPT MODERNIZA (linhas 257-274 do .txt): "em aberto" = {@code data_quitacao IS NULL}
 * (sem status por texto, diferente de RM/ESYSTEM). id_cliente via {@code id_entidade} →
 * {@link ModernizaClienteStep} (cliente.numero_cartao = id_entidade). id_operador/cobrador/
 * vendedor/usuario/empresa=1 (ID_OPERADOR/ID_COBRADOR/ID_VENDEDOR/ID_USUARIO/ID_EMPRESA),
 * id_pagamento=6 (ID_PAGAMENTO_REC), id_planocontas=29 (ID_PLANOCONTAS_REC — MODERNIZA usa
 * a MESMA constante padrão do worker, diferente do RM que precisou de override=30),
 * id_contamovimento=1 (ID_CONTAMOV_REC), id_convenio=1 (ID_CONVENIO). tipo='FD',
 * status='CA', documento='00', n_documento=numero_documento_receber, parcela='1/1' fixo
 * (sem regra de comprimento — diferente do RM), historico=null, obs="MIGRACAO MODERNIZA"
 * (literal). Pula linha se id_cliente não resolver.
 */
@SuppressWarnings("unchecked")
public class ModernizaReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaCli = (Map<Integer, Integer>) ctx.get("mapaClienteModerniza");
        if (mapaCli == null) {
            LOG.warning("[ModernizaReceberStep] mapaClienteModerniza ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT id_entidade, CAST(numero_documento_receber AS VARCHAR(30)) AS numero_documento, " +
                "data_emissao, data_vencimento_original, CAST(valor AS VARCHAR(30)) AS valor " +
                "FROM dbo.documento_receber WHERE data_quitacao IS NULL");

            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_operador, id_empresa, id_usuario, id_cobrador, id_vendedor, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
                "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, " +
                "valor_arec, valor_desconto, historico, obs) " +
                "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,?, ?,?,?,?, ?, " +
                "0.000, NULL, 0.000, 0.000, 0.000, 0.000, 0.000, NULL, ?)");

            while (rs.next()) {
                int idEntidade = rs.getInt("id_entidade");
                Integer idCli = mapaCli.get(idEntidade);
                if (idCli == null) { ign++; continue; }

                String numeroDoc = s(rs.getString("numero_documento"));
                Date emissao = safeGetDate(rs, "data_emissao");
                Date vencto  = safeGetDate(rs, "data_vencimento_original");
                double valor = clamp(numBR(rs, "valor"));

                String emiStr = emissao != null ? emissao.toString() : new Date(System.currentTimeMillis()).toString();
                String emiDatetime = emiStr + " 23:59:59";

                try {
                    pst.setInt(1, idCli);
                    pst.setInt(2, ID_OPERADOR);
                    pst.setInt(3, ID_EMPRESA);
                    pst.setInt(4, ID_USUARIO);
                    pst.setInt(5, ID_COBRADOR);
                    pst.setInt(6, ID_VENDEDOR);
                    pst.setInt(7, ID_PAGAMENTO_REC);        // 6
                    pst.setInt(8, ID_PLANOCONTAS_REC);      // 29
                    pst.setInt(9, ID_CONTAMOV_REC);         // 1
                    pst.setInt(10, ID_CONVENIO);            // 1
                    pst.setString(11, "FD");
                    pst.setString(12, "CA");
                    pst.setString(13, "00");
                    pst.setString(14, fit(numeroDoc, 15));
                    pst.setString(15, emiStr);              // lancamento (date)
                    pst.setString(16, emiDatetime);         // emissao (datetime)
                    if (vencto != null) pst.setDate(17, vencto); else pst.setNull(17, Types.DATE);
                    pst.setString(18, "1/1");
                    pst.setDouble(19, valor);               // valor_original
                    pst.setString(20, "MIGRACAO MODERNIZA");
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ModernizaReceberStep] id_entidade=" + idEntidade + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber id_entidade=" + idEntidade + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.documento_receber: " + e.getMessage(), e);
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
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback ModernizaReceberStep");
    }
}

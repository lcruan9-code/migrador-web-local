package br.com.lcsistemas.syspdv.lcweb.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * LC WEB (Postgres public.receber where status='CA') → lc_sistemas.receber
 * id_pessoa → cliente.id via mapaCliente; não mapeado é ignorado (SCRIPT: id_cliente is not null).
 *
 * <p><b>O valor migrado é o que está EM ABERTO, não o original.</b> Até 18/09/2026 esta consulta
 * levava {@code valor_original}, e título parcialmente pago era cobrado de novo pelo valor cheio.
 * Medido na base Griff: o cliente 5e6748c4-ada7-46cf-a881-ad2317531fad tinha um título de
 * R$ 184,90 com R$ 150,00 já abatidos — ia para o LC como R$ 184,90.
 *
 * <p><b>Por que a coluna e não a conta.</b> Seria tentador calcular
 * {@code valor_original - valor_abatido}, mas na mesma base quatro títulos divergem: têm
 * {@code valor_devolvido = 80,00} e abatido zero. O {@code valor_em_aberto} já desconta
 * abatimento, desconto, devolução e excedente — é o número que a origem considera devido, e
 * reproduzir essa conta aqui seria reimplementar (mal) a regra do sistema de origem.
 *
 * <p>Na base medida: 14.426 títulos CA, 28 com abatimento, diferença total de R$ 5.095,71.
 */
public class LcWebReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        @SuppressWarnings("unchecked")
        Map<String, Integer> mapaCli = (Map<String, Integer>) ctx.get("mapaClienteLcWeb");
        if (mapaCli == null) { LOG.warning("[LcWebReceberStep] mapaCliente ausente — receber vazio."); contarInseridos(ctx, 0); return; }

        exec(my, "DELETE FROM lc_sistemas.receber");

        int ins = 0, ign = 0, err = 0, abatidos = 0, quitados = 0;
        boolean temEmAberto = probeColumns(pg, "public.receber").contains("VALOR_EM_ABERTO");
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            // A coluna e' sondada, nao assumida: versoes antigas do LC WEB podem nao te-la, e
            // ai' o certo e' migrar pelo original (cobrar demais e' visivel e corrigivel; nao
            // migrar o titulo, nao).
            if (!temEmAberto) {
                LOG.warning("[LcWebReceberStep] public.receber nao tem 'valor_em_aberto' nesta base — "
                    + "migrando pelo valor_original; titulo parcialmente pago vai sair cheio.");
            }
            String colValor = temEmAberto ? "valor_em_aberto" : "valor_original";

            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT id_pessoa, cod_interno, data_lancamento, data_vencimento, parcela, " +
                "valor_original, " + colValor + " AS valor_devido " +
                "FROM public.receber WHERE status = 'CA'");
            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
                "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, valor_arec, valor_desconto, " +
                "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, obs) " +
                "VALUES (?, 1, 1, 1, 1, 1, 6, 29, 1, 1, 'FD', 'CA', '00', ?, ?, ?, ?, ?, " +
                "?, 0.000, null, 0.000, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', '', ?)");

            String stamp   = new Timestamp(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String idPessoa = rs.getString("id_pessoa");
                Integer idCli = mapaCli.get(idPessoa);
                if (idCli == null) { ign++; continue; }

                String doc   = s(rs.getString("cod_interno"));
                Date   dLanc = safeGetDate(rs, "data_lancamento");
                Date   dVen  = safeGetDate(rs, "data_vencimento");
                String parc  = s(rs.getString("parcela"));
                double valor   = clamp(rs.getDouble("valor_devido"));
                double original = clamp(rs.getDouble("valor_original"));
                if (valor > 0 && valor < original) abatidos++;
                // Titulo aberto sem saldo devedor nao e' conta a receber: entraria no LC como
                // cobranca de R$ 0,00. Na base medida nao havia nenhum, mas o caso existe.
                if (valor <= 0) { quitados++; ign++; continue; }
                String lancStr = (dLanc != null ? dLanc.toString() : new Date(System.currentTimeMillis()).toString());

                try {
                    pst.setInt(1, idCli);
                    pst.setString(2, fit(doc, 20));               // n_documento
                    pst.setString(3, lancStr);                    // lancamento
                    pst.setString(4, lancStr + " " + horaNow);    // emissao
                    if (dVen != null) pst.setDate(5, dVen); else pst.setNull(5, Types.DATE);
                    pst.setString(6, parc.isEmpty() ? "1/1" : fit(parc, 10));
                    pst.setDouble(7, valor);                      // valor_original
                    pst.setString(8, "MIGRACAO LC WEB: " + stamp);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[LcWebReceberStep] id_pessoa=" + idPessoa + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber id_pessoa=" + idPessoa + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo public.receber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[LcWebReceberStep] receber=" + ins
            + " (valor migrado: " + (temEmAberto ? "EM ABERTO" : "original — coluna ausente") + ")"
            + " parcialmente pagos=" + abatidos
            + " sem saldo devedor ignorados=" + quitados);
        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    private static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback LcWebReceberStep");
    }
}

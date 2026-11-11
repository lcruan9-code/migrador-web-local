package br.com.lcsistemas.syspdv.suportewere.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.util.Map;

/**
 * SUPORTEWERE → {@code lc_sistemas.receber} (só o que está em aberto).
 *
 * <p><b>Em aberto é {@code dup00_status = 0}</b>, e isto foi provado, não suposto: na base
 * do cliente o status 0 coincide com {@code dup00_datpag IS NULL} em <b>27.771 títulos nos
 * dois sentidos, com zero divergência</b>. O filtro usa os dois — se um cliente futuro
 * quebrar a coincidência, o título já pago não entra.
 *
 * <p><b>O balcão fica de fora, e com ele 86,5% do valor.</b> O cliente 99999 ("VENDA DIRETA
 * AO CONSUMIDOR") sozinho tem 25.783 títulos e R$ 1.619.397,12 em aberto. Não é fiado: o
 * histórico diz "PDV: 15 TURNO: 1 NFC-e: 6670" e o documento termina em {@code PIX1}
 * (51.904 títulos) ou {@code CT1} (29.007) — é acerto de caixa com cartão e pix, que no LC
 * viraria dívida de um cliente que nem existe. Sobram <b>1.988 títulos e R$ 252.316,86</b>
 * de fiado de verdade.
 *
 * <p><b>Aviso ao operador:</b> quem comparar com o relatório do sistema antigo vai ver
 * R$ 1,8 milhão virar R$ 252 mil. A diferença é essa, e é de propósito.
 */
public class SwReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<String, Integer> mCli = SwUtil.mapa(ctx, SwUtil.MAPA_CLIENTE);
        if (mCli.isEmpty()) {
            LOG.warning("[SwReceberStep] mapa de cliente vazio — nenhum título vai casar.");
        }

        int ins = 0, err = 0, ign = 0, semCliente = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT d.dup00_codcli, "
              + "       CAST(d.dup00_numfat AS VARCHAR(30))  AS documento, "
              + "       CAST(d.dup00_codigo AS VARCHAR(40))  AS codigo, "
              + "       d.dup00_datemi, d.dup00_datven, "
              + "       ISNULL(d.dup00_valor, 0)  AS valor, "
              + "       ISNULL(d.dup00_valpag, 0) AS valpag, "
              + "       ISNULL(d.dup00_valdev, 0) AS saldo, "
              + "       CAST(d.dup00_observ AS VARCHAR(200)) AS observ "
              + "FROM " + SwUtil.DB_FINANCEIRO + "finrecdup00 d "
              + "WHERE d.dup00_status = 0 AND d.dup00_datpag IS NULL "
              + "  AND d.dup00_codcli <> " + SwUtil.CODIGO_BALCAO + " "
              + "ORDER BY d.dup00_codcli, d.dup00_datven");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber("
              + "id_cliente, id_operador, id_empresa, id_usuario, id_cobrador, id_vendedor, "
              + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
              + "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, "
              + "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, "
              + "valor_arec, valor_desconto, historico, obs) "
              + "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,?, ?,?,?,?, ?, "
              + "0.000, NULL, 0.000, 0.000, 0.000, 0.000, 0.000, ?, ?)");

            while (rs.next()) {
                Integer idCli = mCli.get(String.valueOf(rs.getInt("dup00_codcli")));
                if (idCli == null) { semCliente++; ign++; continue; }

                // O LC cobra o SALDO, não o valor de face. A origem guarda o já pago em
                // dup00_valpag e o saldo pronto em dup00_valdev (= valor - valpag nos
                // abertos). Quando valdev vier zerado, a subtração dá o mesmo número.
                double saldo = SwUtil.clamp(rs.getDouble("saldo"));
                if (saldo <= 0) {
                    saldo = SwUtil.clamp(rs.getDouble("valor") - rs.getDouble("valpag"));
                }
                if (saldo <= 0) { ign++; continue; }

                Date emissao = rs.getDate("dup00_datemi");
                Date venc    = rs.getDate("dup00_datven");
                // lancamento é DATE e emissao é DATETIME no destino — trocar os dois faz o
                // H2 recusar a linha inteira com "Cannot parse DATE constant", e o título
                // some. Aconteceu na primeira prova real: 1.988 títulos perdidos.
                String emiStr = (emissao != null ? emissao.toString()
                    : new Date(System.currentTimeMillis()).toString());
                String emiDatetime = emiStr + " " + new Time(System.currentTimeMillis()).toString();
                String historico = SwUtil.s(rs.getString("observ"));

                try {
                    pst.setInt(1, idCli.intValue());
                    pst.setInt(2, ID_OPERADOR);
                    pst.setInt(3, ID_EMPRESA);
                    pst.setInt(4, ID_USUARIO);
                    pst.setInt(5, ID_COBRADOR);
                    pst.setInt(6, ID_VENDEDOR);
                    pst.setInt(7, ID_PAGAMENTO_REC);
                    pst.setInt(8, ID_PLANOCONTAS_REC);
                    pst.setInt(9, ID_CONTAMOV_REC);
                    pst.setInt(10, ID_CONVENIO);
                    pst.setString(11, "FD");
                    pst.setString(12, "CA");
                    // 'documento' guarda o id da venda no LC, e venda não é migrada.
                    pst.setString(13, "00");
                    pst.setString(14, fit(SwUtil.s(rs.getString("documento")), 15));
                    pst.setString(15, emiStr);        // lancamento → DATE
                    pst.setString(16, emiDatetime);   // emissao    → DATETIME
                    pst.setDate(17, venc);
                    pst.setString(18, fit(parcela(rs.getString("codigo")), 10));
                    pst.setDouble(19, saldo);
                    pst.setString(20, fit(historico, 100));
                    pst.setString(21, fit(historico, 200));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "receber doc=" + SwUtil.s(rs.getString("documento"))
                        + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo finrecdup00: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[SwReceberStep] " + ins + " títulos em aberto (balcão 99999 fora); "
               + semCliente + " sem cliente no destino.");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * A parcela, quando o documento a carrega.
     *
     * <p>No receber o sufixo de {@code dup00_codigo} quase nunca é parcela: é a forma de
     * recebimento ({@code PIX1} em 51.904 títulos, {@code CT1} em 29.007, {@code DN},
     * {@code DF}). Só vale quando é número — nos outros casos o título é parcela única.
     * No <b>pagar</b> é o contrário, e por isso o mesmo método serve aos dois
     * ({@code 12627615/1}, {@code /2}, {@code /3}).
     */
    static String parcela(String codigo) {
        String v = SwUtil.s(codigo);
        int barra = v.lastIndexOf('/');
        if (barra < 0 || barra == v.length() - 1) return "1";
        String sufixo = v.substring(barra + 1).trim();
        return (!sufixo.isEmpty() && sufixo.equals(SwUtil.soDigitos(sufixo))) ? sufixo : "1";
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback SwReceberStep");
    }
}

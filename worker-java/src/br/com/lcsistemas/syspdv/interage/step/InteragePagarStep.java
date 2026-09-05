package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * INTERAGE (Firebird TITULOP) → lc_sistemas.pagar
 *
 * <p>"2 - SCRIPT MAIS COMPLETO.txt" (linhas 369-392): parcelas com {@code STTIT='E'} (em
 * aberto) viram um {@code pagar} cada, ligadas por {@code TITULOP.CODFOR = TABFOR.CODFOR}.
 * Fornecedor não encontrado → {@code id_fornecedor = 1} (padrão do schema — mesma regra da
 * armadilha nº4: {@code UPDATE ... SET id_fornecedor = 1 WHERE id_fornecedor IS NULL},
 * nunca descarta a linha). Defaults fixos: id_pagamento=1, id_contamovimento=1, tipo='FP',
 * status='CA', documento='00', parcela='1/1'.
 *
 * <p><b>Divergências do .txt (linhas 388-389), seguindo o gabarito:</b>
 * <ul>
 *   <li>{@code id_planocontas}: o .txt usa o literal 38, mas o gabarito real mostra 108 —
 *       mesmo valor da constante de plataforma {@code ID_PLANOCONTAS_PAGAR}. Usamos 108.</li>
 *   <li>{@code numero_nf}: o .txt trunca para 10 caracteres
 *       ({@code IF(length(codtit)>10, substr(codtit,1,10), codtit)}), mas a coluna de
 *       destino é {@code varchar(12)} e o gabarito mostra valores de até 12 caracteres
 *       (ex. '000458576/01') sem corte. Usamos {@code fit(codtit, 12)} sem truncar a 10.</li>
 * </ul>
 */
public class InteragePagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaForn = ctx.getMapaFornecedor();
        if (mapaForn == null || mapaForn.isEmpty()) {
            LOG.warning("[InteragePagarStep] mapaFornecedor ausente/vazio — pagar vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODTIT, DTEMITIT, DTVENTIT, VLABATIT, CODFOR " +
                "FROM TITULOP WHERE UPPER(TRIM(STTIT)) = 'E'");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(" +
                "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, " +
                "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, " +
                "vencimento, parcela, valor_original, valor, valor_desc, valor_pag, data_pag, " +
                "juros_pag, multa_pag, multa, juros, agencia, conta, conciliado, " +
                "numero_cheque, numero_boleto, historico, valor_arec, obs) " +
                "VALUES (?,1,1,1," + ID_PLANOCONTAS_PAGAR + ",1,'FP','CA','00', " +
                "        ?,?,?,?,'1/1', " +
                "        ?,?,0.000,0.000,NULL,0.000,0.000,0.000,0.000,'','','','', '',?,0.000,'')");

            while (rs.next()) {
                String codtit   = s(rs.getString("CODTIT"));
                Date   dtemitit = safeGetDate(rs, "DTEMITIT");
                Date   dtventit = safeGetDate(rs, "DTVENTIT");
                double vlabatit = numBR(rs, "VLABATIT");
                int    codfor   = rs.getInt("CODFOR");

                Integer idFornecedor = mapaForn.get(codfor);
                if (idFornecedor == null) idFornecedor = 1; // fornecedor padrão (.txt linha 385)

                String lancStr = dtemitit != null ? dtemitit.toString() : nowDate();
                String emissao = lancStr + " " + nowTime();
                String historico = "MIGRACAO INTERAGE";

                try {
                    int i = 1;
                    pst.setInt(i++, idFornecedor);
                    pst.setString(i++, fit(codtit, 12));       // numero_nf
                    pst.setString(i++, lancStr);                // lancamento
                    pst.setString(i++, emissao);                // emissao
                    if (dtventit != null) pst.setDate(i++, dtventit); else pst.setNull(i++, Types.DATE);
                    pst.setDouble(i++, vlabatit);                // valor_original
                    pst.setDouble(i++, vlabatit);                // valor
                    pst.setString(i, historico);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[InteragePagarStep] codtit=" + codtit + " codfor=" + codfor + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar codtit=" + codtit + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TITULOP: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarErros(ctx, err);
    }

    private static String nowDate() { return new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date()); }
    private static String nowTime() { return new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date()); }
    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback InteragePagarStep");
    }
}

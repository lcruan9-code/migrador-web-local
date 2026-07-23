package br.com.lcsistemas.syspdv.athenas.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * ATHENAS C000046 (PAGAR) → lc_sistemas.pagar. DOIS conjuntos (espelha o script):
 * <ul>
 *   <li>ABERTAS (valorpago&lt;valor AND situacao=1): tipo='FP', status='CA', id_pagamento=46,
 *       id_planocontas=108, valor_original=valor, valor=(valor-valorpago).</li>
 *   <li>PAGAS (valorpago&gt;0 AND situacao=2): id_pagamento=1, status='CP', valor_original=valor,
 *       valor=valor, valor_desc=0, valor_pag=valorpago, data_pag=data_pagamento.</li>
 * </ul>
 * id_contamovimento=1. codfornecedor → mapaFornAthenas; não mapeado é ignorado.
 * historico='MIGRACAO INFORTEC: &lt;data&gt;'.
 */
@SuppressWarnings("unchecked")
public class AthenasPagarStep extends AthenasStepBase {

    private static final int ID_PAGAMENTO_ABERTA = 46;
    private static final int ID_PAGAMENTO_PAGA   = 1;
    private static final int ID_PLANOCONTAS      = 108;
    private static final int ID_CONTAMOV         = 1;

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaForn = (Map<Integer, Integer>) ctx.get("mapaFornAthenas");
        if (mapaForn == null) {
            LOG.warning("[AthenasPagarStep] mapaFornAthenas ausente — pagar vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            // data_pagamento é ADAPTATIVO: o nome da coluna varia por cliente. Sonda o C000046
            // e usa o nome encontrado; se ausente, projeta CAST(NULL AS DATE) com o mesmo alias
            // para manter o índice/leitura por nome estáveis (fallback p/ vencimento no ramo PAGAS).
            java.util.Set<String> colsPagar = probeColumns(fb, "C000046");
            String colDataPag = pick(colsPagar, "data_pagamento", "datapagamento", "dt_pagamento");
            String selDataPag = (colDataPag != null ? colDataPag : "CAST(NULL AS DATE)") + " AS data_pagamento";
            rs = st.executeQuery(
                "SELECT codfornecedor, valor, valorpago, liquido, situacao, notafiscal, data_emissao, " +
                "data_vencimento, codconta, documento, especie, historico, " + selDataPag + " FROM C000046");
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, " +
                "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, vencimento, competencia, " +
                "parcela, valor_original, valor, valor_desc, valor_pag, data_pag, historico, obs) " +
                "VALUES (?, 1, 1, ?, 108, 1, 'FP', ?, ?, ?, ?, ?, ?, null, '1/1', ?, ?, ?, ?, ?, ?, ?)");

            String hoje = new Date(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();
            String historico = "MIGRACAO INFORTEC: " + hoje;

            while (rs.next()) {
                int situacao = iCol(rs, "situacao");
                double valor    = clampD(rs.getDouble("valor"));
                double valorPago = clampD(rs.getDouble("valorpago"));
                boolean aberta = valorPago < valor && situacao == 1;
                boolean paga   = valorPago > 0 && situacao == 2;
                if (!aberta && !paga) { ign++; continue; }

                int fornCod = iCol(rs, "codfornecedor");
                Integer idForn = mapaForn.get(fornCod);
                if (idForn == null) { ign++; continue; }

                Date dEmis = safeGetDate(rs, "data_emissao");
                Date dVen  = safeGetDate(rs, "data_vencimento");
                String lancamento = dEmis != null ? dEmis.toString() : hoje;

                String obs = "DOC: " + sCol(rs, "documento") + "\nESPECIE: " + sCol(rs, "especie")
                           + "\nHISTORICO: " + sCol(rs, "historico");

                try {
                    pst.setInt(1, idForn);                                          // id_fornecedor
                    pst.setInt(2, aberta ? ID_PAGAMENTO_ABERTA : ID_PAGAMENTO_PAGA);// id_pagamento
                    pst.setString(3, aberta ? "CA" : "CP");                         // status
                    pst.setString(4, fit(sCol(rs, "documento"), 20));               // documento
                    pst.setString(5, fit(sCol(rs, "notafiscal"), 12));              // numero_nf
                    pst.setString(6, lancamento);                                   // lancamento
                    pst.setString(7, lancamento + " " + horaNow);                   // emissao
                    if (dVen != null) pst.setDate(8, dVen); else pst.setNull(8, Types.DATE); // vencimento
                    pst.setDouble(9, valor);                                        // valor_original
                    pst.setDouble(10, aberta ? (valor - valorPago) : valor);        // valor
                    pst.setDouble(11, 0);                                           // valor_desc
                    if (aberta) {
                        pst.setDouble(12, 0);                                       // valor_pag
                        pst.setNull(13, Types.DATE);                               // data_pag
                    } else {
                        pst.setDouble(12, valorPago);                              // valor_pag
                        // data_pag = data_pagamento (lido ADAPTATIVAMENTE do C000046, alias data_pagamento;
                        // pode ser CAST(NULL) se a coluna não existir no cliente). Espelha o
                        // IF(data_pagamento is null, ...) do script: se nula → vencimento → hoje.
                        Date dPag = safeGetDate(rs, "data_pagamento");
                        if (dPag != null) pst.setDate(13, dPag);                    // data_pag (pagamento)
                        else if (dVen != null) pst.setDate(13, dVen);              // fallback: vencimento
                        else pst.setDate(13, Date.valueOf(hoje));                  // fallback final: hoje
                    }
                    pst.setString(14, historico);                                   // historico
                    pst.setString(15, obs);                                         // obs
                    pst.executeUpdate(); ins++;
                } catch (SQLException e) {
                    err++; guardarAmostraErro(ctx, "pagar forn=" + fornCod + " → " + e.getMessage());
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo C000046 (PAGAR): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins); contarIgnorados(ctx, ign); contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback PagarStep");
    }
}

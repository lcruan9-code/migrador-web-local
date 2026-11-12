package br.com.lcsistemas.syspdv.whitelabel.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.whitelabel.EsquemaWhitelabel;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.util.Map;

/**
 * C000046 (PAGAR) → lc_sistemas.pagar, em dois conjuntos, como o script:
 * <ul>
 *   <li><b>abertas</b> ({@code valorpago < valor AND situacao = 1}): status 'CA', valor = o que
 *       falta pagar, valor_original = o valor cheio;</li>
 *   <li><b>pagas</b> ({@code valorpago > 0 AND situacao = 2}): status 'CP', com data de pagamento.</li>
 * </ul>
 *
 * <p>Título de fornecedor não encontrado é descartado — ao contrário do contas a receber, aqui
 * não há "fornecedor padrão" que faça sentido: uma dívida atribuída ao fornecedor errado é pior
 * que uma dívida ausente, porque vira pagamento indevido.
 *
 * <p>A data de pagamento é o campo que mais muda de nome entre as marcas; quando não existe em
 * nenhuma grafia, o título pago cai no vencimento e, sem ele, em hoje — nunca fica sem data,
 * que o destino não aceita.
 */
@SuppressWarnings("unchecked")
public class WlPagarStep extends WlStepBase {

    private static final int ID_PAGAMENTO_ABERTA = 46;
    private static final int ID_PAGAMENTO_PAGA   = 1;

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();
        EsquemaWhitelabel esq = esquema(ctx);

        if (!esq.temTabela(EsquemaWhitelabel.T_PAGAR)) {
            LOG.warning("[Whitelabel] C000046 (PAGAR) não existe nesta base — contas a pagar não migradas.");
            contarInseridos(ctx, 0);
            return;
        }

        Map<Integer, Integer> mapaForn = (Map<Integer, Integer>) ctx.get(WlFornecedorStep.CHAVE_MAPA);
        if (mapaForn == null || mapaForn.isEmpty()) {
            LOG.warning("[Whitelabel] nenhum fornecedor migrado — contas a pagar ficariam sem dono; step pulado.");
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        final String T = EsquemaWhitelabel.T_PAGAR;
        String sel = EsquemaWhitelabel.lista(
            esq.texto (T, "g_forn",      "codfornecedor", "cod_fornecedor", "fornecedor"),
            esq.numero(T, "g_valor",     "valor", "valor_original"),
            esq.numero(T, "g_pago",      "valorpago", "valor_pago"),
            esq.texto (T, "g_situacao",  "situacao", "status"),
            esq.texto (T, "g_nf",        "notafiscal", "nota_fiscal", "nf"),
            esq.data  (T, "g_emissao",   "data_emissao", "dataemissao", "emissao"),
            esq.data  (T, "g_venc",      "data_vencimento", "datavencimento", "vencimento"),
            esq.data  (T, "g_pagto",     "data_pagamento", "datapagamento", "dt_pagamento"),
            esq.texto (T, "g_conta",     "codconta", "cod_conta"),
            esq.texto (T, "g_documento", "documento", "numero_documento"),
            esq.texto (T, "g_especie",   "especie"),
            esq.texto (T, "g_historico", "historico", "descricao", "obs"));

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT " + sel + " FROM " + esq.tabela(T));
            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, " +
                "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, vencimento, competencia, " +
                "parcela, valor_original, valor, valor_desc, valor_pag, data_pag, historico, obs) " +
                "VALUES (?, 1, 1, ?, 108, 1, 'FP', ?, ?, ?, ?, ?, ?, null, '1/1', ?, ?, ?, ?, ?, ?, ?)");

            String hoje = new Date(System.currentTimeMillis()).toString();
            String horaNow = new Time(System.currentTimeMillis()).toString();
            String historico = "MIGRACAO " + esq.marca().toUpperCase() + ": " + hoje;

            while (rs.next()) {
                int situacao = iCol(rs, "g_situacao");
                double valor = dCol(rs, "g_valor");
                double valorPago = dCol(rs, "g_pago");
                boolean aberta = valorPago < valor && situacao == 1;
                boolean paga   = valorPago > 0 && situacao == 2;
                if (!aberta && !paga) { ign++; continue; }

                int fornCod = iCol(rs, "g_forn");
                Integer idForn = mapaForn.get(fornCod);
                if (idForn == null) { ign++; continue; }

                Date dEmis = safeGetDate(rs, "g_emissao");
                Date dVen  = safeGetDate(rs, "g_venc");
                String lancamento = dEmis != null ? dEmis.toString() : hoje;

                String obs = "COD CONTA: " + sCol(rs, "g_conta") + "\nDOCUMENTO: " + sCol(rs, "g_documento")
                           + "\nNOTA FISCAL: " + sCol(rs, "g_nf") + "\nESPECIE: " + sCol(rs, "g_especie")
                           + "\nHISTORICO: " + sCol(rs, "g_historico");

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setInt(2, aberta ? ID_PAGAMENTO_ABERTA : ID_PAGAMENTO_PAGA);
                    pst.setString(3, aberta ? "CA" : "CP");
                    pst.setString(4, fit(sCol(rs, "g_documento"), 20));
                    pst.setString(5, fit(sCol(rs, "g_nf"), 12));
                    pst.setString(6, lancamento);
                    pst.setString(7, lancamento + " " + horaNow);
                    if (dVen != null) pst.setDate(8, dVen); else pst.setNull(8, Types.DATE);
                    pst.setDouble(9, valor);
                    pst.setDouble(10, aberta ? (valor - valorPago) : valor);
                    pst.setDouble(11, 0);
                    if (aberta) {
                        pst.setDouble(12, 0);
                        pst.setNull(13, Types.DATE);
                    } else {
                        pst.setDouble(12, valorPago);
                        Date dPag = safeGetDate(rs, "g_pagto");
                        if (dPag != null) pst.setDate(13, dPag);
                        else if (dVen != null) pst.setDate(13, dVen);
                        else pst.setDate(13, Date.valueOf(hoje));
                    }
                    pst.setString(14, historico);
                    pst.setString(15, obs);
                    pst.executeUpdate();
                    ins++;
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

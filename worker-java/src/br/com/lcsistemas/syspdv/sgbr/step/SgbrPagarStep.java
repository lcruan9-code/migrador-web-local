package br.com.lcsistemas.syspdv.sgbr.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;
import java.util.Set;

/**
 * SGBR (Firebird TPAGAR) → lc_sistemas.pagar
 *
 * Filtra registros não pagos e não cancelados.
 * Usa mapaFornecedorSgbr para resolução de FK.
 *
 * O SELECT é construído de forma adaptativa via probeColumns() para suportar
 * variações de schema entre diferentes instalações do SGBR.
 *
 * Colunas candidatas mapeadas:
 *   fornecedor   → fornecedor | codfornecedor | idfornecedor
 *   dataemissao  → dataemissao | datalancamento | datalan | datalanc | dtlanc
 *   datavencimento → datavencimento | datavencto | datavenc | dtvenc
 *   datapagamento  → datapagamento | datapag | dtpagamento | dtpag
 *   valor        → valor | valororiginal | vlroriginal | vlr
 *   numeroparcela → numeroparcela | nparcela | parcela | nrparcela | numparcela
 *   totalparcelas → totalparcelas | tparcelas | qtdparcelas | totparcelas
 *   obs          → obs | observacao | observacoes | descricao
 *   cancelada    → cancelada | cancelado
 */
@SuppressWarnings("unchecked")
public class SgbrPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");

        Map<String, Integer> mapaForn = (Map<String, Integer>) ctx.get("mapaFornecedorSgbr");
        if (mapaForn == null) {
            LOG.warning("[SgbrPagarStep] mapaFornecedorSgbr não encontrado — pagar será vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        // ── Introspecção: descobre colunas disponíveis em TPAGAR ──────────────
        Set<String> cols = probeColumns(fb, "TPAGAR");
        LOG.info("[SgbrPagarStep] Colunas TPAGAR: " + cols);

        String cForn       = pick(cols, "fornecedor",     "codfornecedor",   "idfornecedor");
        String cEmissao    = pick(cols, "dataemissao",    "datalancamento",  "datalan", "datalanc", "dtlanc", "dtlancamento");
        String cVencimento = pick(cols, "datavencimento", "datavencto",      "datavenc", "dtvenc",  "dtvencimento");
        String cPagamento  = pick(cols, "datapagamento",  "datapag",         "dtpagamento", "dtpag");
        String cValor      = pick(cols, "valor",          "valororiginal",   "vlroriginal", "vlr");
        String cParcela    = pick(cols, "numeroparcela",  "nparcela",        "parcela",  "nrparcela", "numparcela");
        String cTotal      = pick(cols, "totalparcelas",  "tparcelas",       "qtdparcelas", "totparcelas");
        String cObs        = pick(cols, "obs",            "observacao",      "observacoes", "descricao");
        String cCancelada  = pick(cols, "cancelada",      "cancelado");

        // ── Monta SELECT com fallbacks CAST NULL para colunas ausentes ─────────
        // Posições fixas: 1=controle, 2=fornecedor, 3=emissao, 4=vencimento,
        //                 5=valor,    6=parcela,     7=total,   8=obs
        String sqlForn       = cForn       != null ? cForn       : "CAST(NULL AS VARCHAR(50))";
        String sqlEmissao    = cEmissao    != null ? cEmissao    : "CAST(NULL AS TIMESTAMP)";
        String sqlVencimento = cVencimento != null ? cVencimento : "CAST(NULL AS TIMESTAMP)";
        String sqlValor      = cValor      != null ? cValor      : "0";
        String sqlParcela    = cParcela    != null ? cParcela    : "1";
        String sqlTotal      = cTotal      != null ? cTotal      : "1";
        String sqlObs        = cObs        != null ? cObs        : "CAST(NULL AS VARCHAR(1))";

        // Filtro datapagamento: só se a coluna existir
        String filtroPag = cPagamento != null
            ? cPagamento + " IS NULL" : "1=1";

        // Filtro cancelada: só se a coluna existir
        String filtroCan = cCancelada != null
            ? " AND (" + cCancelada + " IS NULL OR UPPER(TRIM(" + cCancelada + ")) <> 'SIM')" : "";

        String sql =
            "SELECT controle, " + sqlForn + ", " + sqlEmissao + ", " + sqlVencimento + ", " +
            sqlValor + ", " + sqlParcela + ", " + sqlTotal + ", " + sqlObs +
            " FROM TPAGAR WHERE " + filtroPag + filtroCan;

        LOG.info("[SgbrPagarStep] Query: " + sql);

        int ins = 0, ign = 0, err = 0;
        Statement stFb = null; ResultSet rs = null;
        PreparedStatement pst = null;

        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(sql);

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.pagar(" +
                "id_usuario, id_empresa, id_pagamento, id_planocontas, id_fornecedor, " +
                "id_contamovimento, tipo, status, documento, numero_nf, " +
                "lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor, valor_desc, valor_pag, data_pag, " +
                "juros_pag, multa_pag, multa, juros, agencia, conta, conciliado, " +
                "numero_cheque, numero_boleto, historico, valor_arec, obs) " +
                "VALUES (1,1," +
                ID_PAGAMENTO_PAGAR + "," + ID_PLANOCONTAS_PAGAR + ",?," +
                ID_CONTAMOV_PAGAR + ",'FP','CA',?,NULL," +
                "?,?,?,?," +
                "?,?,0,0,NULL,0,0,0,0,'','',NULL,'','',?,0,?)");

            while (rs.next()) {
                // Leitura por posição fixa (definida no SELECT construído acima)
                String controle = s(rs.getString(1));
                String codForn  = s(rs.getString(2));
                Timestamp emissao = null;
                try { emissao = rs.getTimestamp(3); } catch (Exception ignored2) {}
                Timestamp venc = null;
                try { venc = rs.getTimestamp(4); } catch (Exception ignored2) {}
                double valor   = rs.getDouble(5);
                int    parcela = rs.getInt(6);
                int    total   = rs.getInt(7);
                String obs     = s(rs.getString(8));

                Integer idForn = mapaForn.get(codForn);
                if (idForn == null) { ign++; continue; }

                Timestamp lancamento = (emissao != null) ? emissao
                                       : new Timestamp(System.currentTimeMillis());
                Date vencimento = (venc != null)
                                  ? new Date(venc.getTime())
                                  : new Date(lancamento.getTime());

                String parcelaStr = parcela + "/" + (total > 0 ? total : 1);
                String docStr     = controle.isEmpty() ? String.valueOf(ins + 100000) : controle;
                String histStr    = "MIGRACAO SGBR\nDATA REALIZACAO: " + new java.util.Date();
                String obsStr     = obs.isEmpty() ? "MIGRACAO SGBR" : obs + "\nMIGRACAO SGBR";

                try {
                    pst.setInt(1, idForn);
                    pst.setString(2, docStr);
                    pst.setTimestamp(3, lancamento);
                    pst.setTimestamp(4, lancamento);
                    pst.setDate(5, vencimento);
                    pst.setString(6, parcelaStr);
                    pst.setDouble(7, valor);
                    pst.setDouble(8, valor);
                    pst.setString(9, histStr);
                    pst.setString(10, obsStr);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgbrPagarStep] controle=" + controle + ": " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TPAGAR: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback SgbrPagarStep");
    }
}

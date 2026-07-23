package br.com.lcsistemas.syspdv.sgbr.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;
import java.util.Set;

/**
 * SGBR (Firebird TRECEBER) → lc_sistemas.receber
 *
 * Filtra registros não quitados e não cancelados.
 * Usa mapaClienteSgbr para resolução de FK.
 *
 * O SELECT é construído de forma adaptativa via probeColumns() para suportar
 * variações de schema entre diferentes instalações do SGBR (nomes de colunas
 * podem diferir: dataemissao/datalancamento, datavencimento/datavencto, etc.).
 *
 * Colunas candidatas mapeadas:
 *   cliente      → cliente | codcliente | idcliente
 *   dataemissao  → dataemissao | datalancamento | datalan | datalanc | dtlanc
 *   datavencimento → datavencimento | datavencto | datavenc | dtvenc
 *   valor        → valor | valororiginal | vlroriginal | vlr
 *   numeroparcela → numeroparcela | nparcela | parcela | nrparcela | numparcela
 *   totalparcelas → totalparcelas | tparcelas | qtdparcelas | totparcelas
 *   obs          → obs | observacao | observacoes | descricao
 *   quitada      → quitada | pago | recebido
 *   cancelada    → cancelada | cancelado
 */
@SuppressWarnings("unchecked")
public class SgbrReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");

        Map<String, Integer> mapaCliente = (Map<String, Integer>) ctx.get("mapaClienteSgbr");
        if (mapaCliente == null) {
            LOG.warning("[SgbrReceberStep] mapaClienteSgbr não encontrado — receber será vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        // ── Introspecção: descobre colunas disponíveis em TRECEBER ────────────
        Set<String> cols = probeColumns(fb, "TRECEBER");
        LOG.info("[SgbrReceberStep] Colunas TRECEBER: " + cols);

        String cCliente    = pick(cols, "cliente",        "codcliente",      "idcliente");
        String cEmissao    = pick(cols, "dataemissao",    "datalancamento",  "datalan", "datalanc", "dtlanc", "dtlancamento");
        String cVencimento = pick(cols, "datavencimento", "datavencto",      "datavenc", "dtvenc",  "dtvencimento");
        String cValor      = pick(cols, "valor",          "valororiginal",   "vlroriginal", "vlr");
        String cParcela    = pick(cols, "numeroparcela",  "nparcela",        "parcela",  "nrparcela", "numparcela");
        String cTotal      = pick(cols, "totalparcelas",  "tparcelas",       "qtdparcelas", "totparcelas");
        String cObs        = pick(cols, "obs",            "observacao",      "observacoes", "descricao");
        String cQuitada    = pick(cols, "quitada",        "pago",            "recebido");
        String cCancelada  = pick(cols, "cancelada",      "cancelado");

        // ── Monta SELECT com fallbacks CAST NULL para colunas ausentes ─────────
        // Posições fixas: 1=controle, 2=cliente, 3=emissao, 4=vencimento,
        //                 5=valor,    6=parcela,  7=total,   8=obs
        String sqlCliente    = cCliente    != null ? cCliente    : "CAST(NULL AS VARCHAR(50))";
        String sqlEmissao    = cEmissao    != null ? cEmissao    : "CAST(NULL AS TIMESTAMP)";
        String sqlVencimento = cVencimento != null ? cVencimento : "CAST(NULL AS TIMESTAMP)";
        String sqlValor      = cValor      != null ? cValor      : "0";
        String sqlParcela    = cParcela    != null ? cParcela    : "1";
        String sqlTotal      = cTotal      != null ? cTotal      : "1";
        String sqlObs        = cObs        != null ? cObs        : "CAST(NULL AS VARCHAR(1))";

        // Filtros apenas para colunas que existem
        String filtroQuit = cQuitada   != null
            ? " AND (" + cQuitada   + " IS NULL OR UPPER(TRIM(" + cQuitada   + ")) <> 'SIM')" : "";
        String filtroCan  = cCancelada != null
            ? " AND (" + cCancelada + " IS NULL OR UPPER(TRIM(" + cCancelada + ")) <> 'SIM')" : "";

        String sql =
            "SELECT controle, " + sqlCliente + ", " + sqlEmissao + ", " + sqlVencimento + ", " +
            sqlValor + ", " + sqlParcela + ", " + sqlTotal + ", " + sqlObs +
            " FROM TRECEBER WHERE 1=1" + filtroQuit + filtroCan;

        LOG.info("[SgbrReceberStep] Query: " + sql);

        int ins = 0, ign = 0, err = 0;
        Statement stFb = null; ResultSet rs = null;
        PreparedStatement pst = null;

        try {
            stFb = fb.createStatement();
            rs = stFb.executeQuery(sql);

            pst = my.prepareStatement(
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_operador, id_cobrador, id_vendedor, id_usuario, id_empresa, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
                "tipo, status, documento, n_documento, " +
                "lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, data_rec, juros_rec, multa_rec, " +
                "valor_arec, valor_desconto, agencia, conta, conciliado, " +
                "numero_cheque, numero_boleto, historico, obs) " +
                "VALUES (?,0,0,0,1,1," +
                ID_PAGAMENTO_REC + "," + ID_PLANOCONTAS_REC + "," + ID_CONTAMOV_REC + "," + ID_CONVENIO + "," +
                "'FD','CA',?,?," +
                "?,?,?," +
                "?,?,0,NULL,0,0,0,0,'','','','','','',?)");

            while (rs.next()) {
                // Leitura por posição fixa (definida no SELECT construído acima)
                String controle = s(rs.getString(1));
                String codCli   = s(rs.getString(2));
                Timestamp emissao = null;
                try { emissao = rs.getTimestamp(3); } catch (Exception ignored2) {}
                Timestamp venc = null;
                try { venc = rs.getTimestamp(4); } catch (Exception ignored2) {}
                double valor   = rs.getDouble(5);
                int    parcela = rs.getInt(6);
                int    total   = rs.getInt(7);
                String obs     = s(rs.getString(8));

                Integer idCliente = mapaCliente.get(codCli);
                if (idCliente == null) { ign++; continue; }

                Timestamp lancamento = (emissao != null) ? emissao
                                       : new Timestamp(System.currentTimeMillis());
                Date vencimento = (venc != null)
                                  ? new Date(venc.getTime())
                                  : new Date(lancamento.getTime());

                String parcelaStr = parcela + "/" + (total > 0 ? total : 1);
                String docStr     = controle.isEmpty() ? String.valueOf(ins + 100000) : controle;
                String obsStr     = obs.isEmpty() ? "MIGRACAO SGBR" : obs + "\nMIGRACAO SGBR";

                try {
                    pst.setInt(1, idCliente);
                    pst.setString(2, docStr);
                    pst.setString(3, docStr);
                    pst.setTimestamp(4, lancamento);
                    pst.setTimestamp(5, lancamento);
                    pst.setDate(6, vencimento);
                    pst.setString(7, parcelaStr);
                    pst.setDouble(8, valor);
                    pst.setString(9, obsStr);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgbrReceberStep] controle=" + controle + ": " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 200 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TRECEBER: " + e.getMessage(), e);
        } finally { close(rs); close(stFb); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback SgbrReceberStep");
    }
}

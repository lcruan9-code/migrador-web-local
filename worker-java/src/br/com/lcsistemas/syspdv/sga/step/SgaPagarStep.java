package br.com.lcsistemas.syspdv.sga.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * SGA SISTEMAS (Firebird APAGAR + COMPRAS + FORNECEDORES) → lc_sistemas.pagar
 *
 * <p>SCRIPT: source onde {@code PAGAMENTO='' AND DATACANCELAMENTO IS NULL}.
 * APAGAR.IDCOMPRA → COMPRAS.IDCOMPRA dá IDFORNECEDOR/DATALANC; COMPRAS.IDFORNECEDOR
 * → FORNECEDORES dá NOMEFORNECEDOR, casado com {@code lc_sistemas.fornecedor.nome}
 * (por NOME, não por código — diferente do caminho do produto). numero_nf=NULL
 * fixo (não vem de nenhuma coluna). <b>historico='' e obs=carimbo de migração</b>
 * (o SCRIPT inverte o que é comum nos outros sistemas: aqui é obs que leva o
 * carimbo, historico fica vazio). valor_original=valor=APAGAR.VLRDOCUMENTO direto
 * (sem subtrair pago — o filtro já restringe a título em aberto).
 */
public class SgaPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaForn = (Map<String, Integer>) ctx.get("mapaFornecedorSgaNome");
        if (mapaForn == null) {
            LOG.warning("[SgaPagarStep] mapaFornecedorSgaNome ausente — pagar vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT a.DOCUMENTO, f.NOMEFORNECEDOR, c.DATALANC, a.VENCIMENTO, a.PARCELA, a.VLRDOCUMENTO " +
                "FROM APAGAR a " +
                "INNER JOIN COMPRAS c ON c.IDCOMPRA = a.IDCOMPRA " +
                "INNER JOIN FORNECEDORES f ON f.IDFORNECEDOR = c.IDFORNECEDOR " +
                "WHERE a.PAGAMENTO = '' AND a.DATACANCELAMENTO IS NULL");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(" +
                "id_usuario, id_empresa, id_pagamento, id_planocontas, id_fornecedor, id_contamovimento, " +
                "tipo, status, documento, numero_nf, lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor, historico, obs) " +
                "VALUES (?,?,?,?,?,?, ?,?,?,NULL,?,?,?,?, ?,?,?,?)");

            String stamp = new Timestamp(System.currentTimeMillis()).toString();

            while (rs.next()) {
                String documento = s(rs.getString("DOCUMENTO"));
                String nomeFornecedor = s(rs.getString("NOMEFORNECEDOR"));
                Integer idForn = nomeFornecedor.isEmpty() ? null : mapaForn.get(nomeFornecedor.toUpperCase());
                if (idForn == null) { ign++; continue; }

                Date datalanc = safeGetDate(rs, "DATALANC");
                Date vencimento = safeGetDate(rs, "VENCIMENTO");
                String parcelaRaw = s(rs.getString("PARCELA"));
                double valor = numBR(rs, "VLRDOCUMENTO");

                String lancStr = (datalanc != null ? datalanc.toString() : new Date(System.currentTimeMillis()).toString());
                String emiDatetime = lancStr + " 00:00:00";
                String parcela = parcelaRaw.isEmpty() ? "1/1" : (parcelaRaw + "/" + parcelaRaw);

                try {
                    int i = 1;
                    pst.setInt(i++, ID_USUARIO);
                    pst.setInt(i++, ID_EMPRESA);
                    pst.setInt(i++, ID_PAGAMENTO_PAGAR);
                    pst.setInt(i++, ID_PLANOCONTAS_PAGAR);
                    pst.setInt(i++, idForn);
                    pst.setInt(i++, ID_CONTAMOV_PAGAR);
                    pst.setString(i++, "FP");
                    pst.setString(i++, "CA");
                    pst.setString(i++, fit(documento, 30));
                    pst.setString(i++, lancStr);
                    pst.setString(i++, emiDatetime);
                    if (vencimento != null) pst.setDate(i++, vencimento); else pst.setNull(i++, Types.DATE);
                    pst.setString(i++, fit(parcela, 10));
                    pst.setDouble(i++, valor);
                    pst.setDouble(i++, valor);
                    pst.setString(i++, "");
                    pst.setString(i++, "MIGRACAO SGA: " + stamp);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgaPagarStep] documento=" + documento + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar documento=" + documento + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ex) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo APAGAR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback SgaPagarStep");
    }
}

package br.com.lcsistemas.syspdv.plana.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.Map;

/**
 * PLANA ({@code PAGAR}) &rarr; {@code lc_sistemas.pagar} (títulos EM ABERTO).
 *
 * <p><b>O script do setor não migra o contas a pagar</b>: ele cria a coluna de ligação e para
 * aí. A tabela existe e tem o mesmo formato do receber, então ela entra — no banco de referência
 * são 2 títulos em aberto (R$ 41,96) contra 3.237 quitados.
 *
 * <p>Em aberto é {@code SITUACAO IN ('A','P')} e saldo ({@code VALOR - VALORPAG}) maior que
 * zero. Ligação pelo {@code FORNECEDOR}, que é o código que o {@link PlanaFornecedorStep}
 * mapeou; título de fornecedor que não está no cadastro é ignorado com amostra de erro.
 */
public class PlanaPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Object o = ctx.get(PlanaUtil.MAPA_FORNECEDOR);
        Map<String, Integer> mapaForn = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaForn == null || mapaForn.isEmpty()) {
            LOG.warning("[PlanaPagarStep] mapa de fornecedores vazio — pagar fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        String stamp = new Timestamp(System.currentTimeMillis()).toString();
        String hoje = new java.sql.Date(System.currentTimeMillis()).toString();
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT LANC, DOC, TIPO, DATAE, DATAV, VALOR, VALORPAG, FORNECEDOR, DESCRICAO, "
                + "PAG_OBSERVACAO, LOJA FROM PAGAR WHERE SITUACAO IN ('A','P')");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, competencia, parcela, "
                + "valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, "
                + "multa, juros, agencia, conta, conciliado, numero_cheque, numero_boleto, "
                + "historico, valor_arec, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', ?, ?, "
                + "?,?,?,?,'1/1', ?,?,0.000,0.000,NULL,0.000,0.000, 0.000,0.000, "
                + "'','','','','', ?,0.000,?)");

            while (rs.next()) {
                String codForn = PlanaUtil.txt(rs, "FORNECEDOR");
                Integer idForn = mapaForn.get(codForn);
                if (idForn == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor (FORNECEDOR=" + codForn + ")");
                    ign++; continue;
                }
                double saldo = PlanaUtil.clamp(rs.getDouble("VALOR"))
                             - PlanaUtil.clamp(rs.getDouble("VALORPAG"));
                if (saldo <= 0) { ign++; continue; }

                String doc = PlanaUtil.txt(rs, "DOC");
                String emissao = PlanaUtil.data(rs, "DATAE");
                String vencimento = PlanaUtil.data(rs, "DATAV");
                if (emissao == null) emissao = vencimento != null ? vencimento : hoje;
                if (vencimento == null) vencimento = emissao;
                String obs = "TIPO: " + PlanaUtil.txt(rs, "TIPO")
                    + "\nFORNECEDOR: " + codForn
                    + "\nLOJA: " + PlanaUtil.txt(rs, "LOJA")
                    + "\nDESC: " + PlanaUtil.txt(rs, "DESCRICAO")
                    + "\nOBS: " + PlanaUtil.txt(rs, "PAG_OBSERVACAO");

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, doc.isEmpty() ? "00" : fit(doc, 15));      // documento
                    pst.setString(3, fit(PlanaUtil.txt(rs, "LANC"), 15));       // numero_nf
                    pst.setString(4, emissao);                                  // lancamento
                    pst.setString(5, emissao + " 00:00:00");                    // emissao
                    pst.setString(6, vencimento);
                    pst.setString(7, emissao);                                  // competencia
                    pst.setDouble(8, saldo);                                    // valor_original
                    pst.setDouble(9, saldo);                                    // valor
                    pst.setString(10, "Migracao PLANA: " + stamp);
                    pst.setString(11, obs);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[PlanaPagarStep] doc=" + doc + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar doc=" + doc + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PAGAR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

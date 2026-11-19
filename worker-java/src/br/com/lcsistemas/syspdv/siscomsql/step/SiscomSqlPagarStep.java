package br.com.lcsistemas.syspdv.siscomsql.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.siscomsql.SiscomSqlUtil;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Map;

/**
 * SISCOM SQL Server ({@code PAG002}) &rarr; {@code lc_sistemas.pagar}.
 *
 * <p><b>LIMITAÇÃO REGISTRADA:</b> igual ao {@link SiscomSqlReceberStep}, a tabela
 * {@code PAG002} veio <b>VAZIA</b> (0 linhas) na base medida em 19/11/2026 — este step
 * <b>nunca rodou contra dado real</b>. Conferir contra o relatório do sistema na primeira base
 * que trouxer título, e só então tirar este aviso.
 *
 * <p>Em aberto é {@code VALOR - VALOR_PAGO}: esta tabela não tem coluna de saldo (diferente da
 * {@code REC003}, que tem). Título já quitado não entra.
 */
public class SiscomSqlPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaForn =
            (Map<Integer, Integer>) ctx.get(SiscomSqlUtil.MAPA_FORNECEDOR);
        if (mapaForn == null) {
            throw new MigracaoException(getNome(),
                "O mapa de fornecedores não chegou — rode o FornecedorStep antes do PagarStep.");
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        int ins = 0, ign = 0, err = 0;
        double soma = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_usuario, id_empresa, id_pagamento, "
                + "id_planocontas, id_fornecedor, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, parcela, valor_original, valor, "
                + "valor_desc, valor_pag, data_pag, juros_pag, multa_pag, multa, juros, agencia, "
                + "conta, conciliado, numero_cheque, numero_boleto, historico, valor_arec, obs) "
                + "VALUES (1,1,46,108,?,1,'FP','CA',?,?,?,?,?,'1/1',?,?,0.000,0.000,"
                + "        NULL,0.000,0.000,0.000,0.000,'','','','','',?,0.000,'')");

            String hoje = new Date(System.currentTimeMillis()).toString();

            for (Map<String, Object> r : SiscomSqlUtil.banco(ctx).ler(SiscomSqlUtil.T_PAGAR)) {
                int codForn = SiscomSqlUtil.inteiro(r, "FORNECEDOR");
                Integer idForn = mapaForn.get(Integer.valueOf(codForn));
                if (idForn == null) { ign++; continue; }

                double aberto = SiscomSqlUtil.num(r, "VALOR") - SiscomSqlUtil.num(r, "VALOR_PAGO");
                if (aberto <= 0) { ign++; continue; }

                String emissao = SiscomSqlUtil.data(r, "DATA");
                if (emissao.isEmpty()) emissao = hoje;
                String vencto = SiscomSqlUtil.data(r, "VENCIMENTO");

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(SiscomSqlUtil.txt(r, "DP"), 20));
                    pst.setString(3, fit(SiscomSqlUtil.txt(r, "NF"), 12));
                    pst.setString(4, emissao);
                    pst.setString(5, emissao + " 00:00:00");
                    if (vencto.isEmpty()) pst.setNull(6, Types.DATE);
                    else pst.setDate(6, Date.valueOf(vencto));
                    pst.setDouble(7, aberto);
                    pst.setDouble(8, aberto);
                    pst.setString(9, "MIGRACAO SISCOM SQL: " + hoje);
                    pst.executeUpdate();
                    ins++; soma += aberto;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] fornecedor=" + codForn + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar fornecedor=" + codForn + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando pagar: " + e.getMessage(), e);
        } finally { close(pst); }

        if (ins == 0) {
            LOG.info("[" + getNome() + "] nenhum titulo a pagar em aberto na origem"
                + " (na base de 19/11/2026 a tabela PAG002 veio vazia).");
        } else {
            LOG.info(String.format("[%s] %d titulo(s), somando R$ %.2f.", getNome(), ins, soma));
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar",
            "rollback SiscomSqlPagarStep");
    }
}

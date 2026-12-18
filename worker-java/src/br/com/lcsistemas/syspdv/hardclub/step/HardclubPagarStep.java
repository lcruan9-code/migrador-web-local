package br.com.lcsistemas.syspdv.hardclub.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * HARDCLUB {@code duplicatas} em aberto → {@code lc_sistemas.pagar}.
 *
 * <p>Aberto = {@code PAGO <> 'S'} e {@code DATA_PAGAMENTO} nula (os dois critérios dão o
 * mesmo conjunto): 1.873 títulos, R$ 9.042.581,06, sem pagamento parcial
 * ({@code VALORPAGO > 0} em 0 deles). Todos os {@code FORNEC} casam com fornecedores.
 *
 * <p><b>Aviso que vai para o operador:</b> a loja parou de dar baixa em 03/12/2022. De 2023
 * em diante <b>nenhuma</b> duplicata foi marcada como paga (0 de 1.676, R$ 8,09 mi), contra
 * ~400 pagas por ano até 2022. Quase certamente já foram pagas. Por decisão do Ruan em
 * 14/12/2026 migram <b>todas</b> como estão no banco — o lojista baixa no LC o que já pagou.
 *
 * <p>{@code TIPO} é {@code T} em 100% e {@code DESPESA} vazia em 100% (e a tabela
 * {@code despesas} nem veio no dump): plano de contas fica o padrão.
 */
public class HardclubPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<String, Integer> mapaForn =
            (Map<String, Integer>) ctx.get(HardclubFornecedorStep.CHAVE_MAPA);
        if (mapaForn == null || mapaForn.isEmpty()) {
            throw new MigracaoException(getNome(),
                "O mapa de fornecedores esta vazio — o FornecedorStep tem de rodar antes.");
        }
        String hoje = new java.text.SimpleDateFormat("dd/MM/yyyy").format(new java.util.Date());

        int ins = 0, ign = 0, err = 0, semBaixaPosCorte = 0;
        double total = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT TRIM(NF) AS NF, TRIM(NDUPLI) AS NDUPLI, "
                + "TRIM(FORNEC) AS FORNEC, DATA_EMISSAO, DATA_VENCIMENTO, VALOR, VALORPAGO, OBS "
                + "FROM " + HcUtil.schema(ctx, or) + ".duplicatas "
                + "WHERE COALESCE(PAGO, 'N') <> 'S' AND DATA_PAGAMENTO IS NULL "
                + "ORDER BY DATA_VENCIMENTO, NF, NDUPLI");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_usuario, id_empresa, id_pagamento, "
                + "id_planocontas, id_fornecedor, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, parcela, valor_original, valor, "
                + "valor_desc, valor_pag, data_pag, juros_pag, multa_pag, multa, juros, "
                + "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, "
                + "valor_arec, obs) "
                + "VALUES (" + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", ?, " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', "
                + "?, ?, ?,?,?, ?, ?,?, 0.000, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, "
                + "'', '', NULL, '', '', ?, 0.000, ?)");

            while (rs.next()) {
                String nf = HcUtil.txt(rs.getString("NF"));
                String dupli = HcUtil.txt(rs.getString("NDUPLI"));
                String fornec = HcUtil.txt(rs.getString("FORNEC"));
                Integer idForn = mapaForn.get(fornec);
                if (idForn == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor (FORNEC=" + fornec
                        + ", NF=" + nf + ")");
                    ign++; continue;
                }
                String emissao = HcUtil.data(rs.getString("DATA_EMISSAO"));
                String venc = HcUtil.data(rs.getString("DATA_VENCIMENTO"));
                if (venc == null) venc = emissao;
                if (emissao == null) emissao = venc;
                if (venc != null && venc.compareTo("2023-01-01") >= 0) semBaixaPosCorte++;
                // Saldo, por segurança: VALORPAGO é 0 em todo aberto medido.
                double saldo = numBR(rs, "VALOR") - numBR(rs, "VALORPAGO");
                if (saldo <= 0) { ign++; continue; }
                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(dupli.isEmpty() ? nf : nf + "-" + dupli, 20));
                    pst.setString(3, fit(nf, 12));
                    pst.setString(4, emissao);
                    pst.setString(5, emissao == null ? null : emissao + " 00:00:00");
                    pst.setString(6, venc);
                    pst.setString(7, fit(dupli.isEmpty() ? "1/1" : dupli, 6));
                    pst.setDouble(8, saldo);
                    pst.setDouble(9, saldo);
                    pst.setString(10, "Migracao HARDCLUB: " + hoje);
                    pst.setString(11, obs(nf, dupli, fornec, rs.getString("OBS")));
                    pst.executeUpdate();
                    ins++;
                    total += saldo;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "pagar NF=" + nf + "/" + dupli + " -> "
                        + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo duplicatas: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[HardclubPagarStep] " + ins + " titulos em aberto, total "
            + String.format("%.2f", total) + " (" + ign + " ignorados).");
        if (semBaixaPosCorte > 0) {
            guardarAmostraErro(ctx, "AVISO: a origem nao baixa duplicata desde 12/2022 — "
                + semBaixaPosCorte + " titulo(s) com vencimento de 2023 em diante foram migrados em "
                + "aberto e provavelmente ja estao pagos. Conferir com o lojista.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String obs(String nf, String dupli, String fornec, String livre) {
        String l = HcUtil.txt(livre);
        return "NF " + nf + (dupli.isEmpty() ? "" : " DUPL " + dupli) + " | FORNEC " + fornec
            + (l.isEmpty() ? "" : " | " + l);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

package br.com.lcsistemas.syspdv.acmil.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * ACMIL ({@code TB_DOCTOS_PAGAR}) &rarr; {@code lc_sistemas.pagar} (documentos PENDENTES).
 *
 * <p>Pendente é o que o próprio ACMIL chama de pendente, na view {@code
 * VI_DOCTOS_PAGAR_PENDENTES}: <b>{@code EXCLUIDO IS NULL AND DTBAIXA IS NULL AND VLRBAIXA
 * &gt;= 0}</b> — ou seja, sem baixa. No banco de referência (out/2026) são 158 documentos,
 * <b>R$ 403.648,81</b>, que é exatamente o "Total Geral" do relatório de Documentos Pendentes
 * que o cliente imprimiu do próprio sistema.
 *
 * <p><b>Não filtre por NUMLOTE.</b> O script manual traz {@code and numlote is not null}, que
 * derruba 28 documentos e R$ 147.067,21 de dívida real — o relatório do cliente não conhece
 * esse filtro. O lote é o agrupamento de pagamento, não a condição de o título existir.
 *
 * <p>O fornecedor vem do mapa que o {@link AcmilFornecedorStep} deixa (COD &rarr;
 * fornecedor.id). No banco de referência nenhum documento pendente ficou órfão.
 *
 * <p>Sem baixa, o LC recebe {@code valor_original = valor = VALOR} e nada de pagamento —
 * o mesmo que o script faz.
 */
public class AcmilPagarStep extends StepBase {

    /** A regra da VI_DOCTOS_PAGAR_PENDENTES, sem o NUMLOTE do script — ver javadoc. */
    static final String SQL_PENDENTE =
        "COALESCE(EXCLUIDO,'') <> '*' AND DTBAIXA IS NULL AND COALESCE(VLRBAIXA,0) >= 0";

    @Override public String getNome() { return "PagarStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Object o = ctx.get("mapaFornecedorAcmil");
        Map<Integer, Integer> mapaForn = o instanceof Map ? (Map<Integer, Integer>) o : null;
        if (mapaForn == null || mapaForn.isEmpty()) {
            LOG.warning("[AcmilPagarStep] mapa de fornecedores vazio — pagar fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            // OCTETS no texto: dado legado do ACMIL estoura a transliteração (ISC 335544565).
            rs = st.executeQuery(
                "SELECT COD, CODFOR, VALOR, DTEMI, DTLAN, DTVENC, "
                + "CAST(NRDOC AS VARCHAR(10) CHARACTER SET OCTETS) AS NRDOC, "
                + "CAST(OBS AS VARCHAR(60) CHARACTER SET OCTETS) AS OBS "
                + "FROM TB_DOCTOS_PAGAR WHERE " + SQL_PENDENTE);

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_usuario, id_empresa, id_pagamento, "
                + "id_planocontas, id_fornecedor, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, parcela, valor_original, valor, "
                + "valor_desc, valor_pag, data_pag, juros_pag, multa_pag, multa, juros, "
                + "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, "
                + "valor_arec, obs) "
                + "VALUES (" + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", ?, " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', "
                + "?, NULL, ?,?,?, '1/1', ?,?, 0.000, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, "
                + "'', '', NULL, '', '', ?, 0.000, ?)");

            while (rs.next()) {
                int cod = rs.getInt("COD");
                int codFor = rs.getInt("CODFOR");
                Integer idForn = mapaForn.get(Integer.valueOf(codFor));
                if (idForn == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor no cadastro (CODFOR=" + codFor
                        + ", documento COD=" + cod + ")");
                    ign++; continue;
                }

                String emissao = dataDe(rs, "DTEMI", null);
                String lancamento = dataDe(rs, "DTLAN", emissao != null ? emissao : hoje);
                if (emissao == null) emissao = lancamento;
                String vencimento = dataDe(rs, "DTVENC", emissao);
                double valor = numBR(rs, "VALOR");

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(octets(rs, "NRDOC"), 20));
                    pst.setString(3, lancamento);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setDouble(6, valor);
                    pst.setDouble(7, valor);
                    pst.setString(8, octets(rs, "OBS"));
                    pst.setString(9, "MIGRACAO ACMIL: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[AcmilPagarStep] COD=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar COD=" + cod + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TB_DOCTOS_PAGAR: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Data da origem como {@code yyyy-MM-dd}; {@code padrao} quando vier nula. */
    private static String dataDe(ResultSet rs, String col, String padrao) {
        try {
            Date d = rs.getDate(col);
            return d != null ? d.toString() : padrao;
        } catch (SQLException e) {
            return padrao;
        }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

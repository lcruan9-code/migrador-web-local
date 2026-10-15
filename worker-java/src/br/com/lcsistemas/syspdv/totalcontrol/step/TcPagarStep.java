package br.com.lcsistemas.syspdv.totalcontrol.step;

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
 * TOTAL CONTROL ({@code PAGAR}) &rarr; {@code lc_sistemas.pagar} (títulos EM ABERTO).
 *
 * <p><b>Estar na {@code PAGAR} já é estar em aberto.</b> O sistema move o título pago para a
 * {@code BAIXAPAGAR} — mesma estrutura, mais a {@code DTBAIXA} —, e é por isso que a
 * {@code PAGAR} nem tem coluna de baixa. Não há status a filtrar.
 *
 * <p><b>Na base de referência a tabela está VAZIA</b> — 0 registros. O mapeamento sai da
 * estrutura e ainda não foi conferido contra dado de cliente.
 */
public class TcPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Object o = ctx.get(TcUtil.MAPA_FORNECEDOR);
        Map<String, Integer> mapaFor = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaFor == null || mapaFor.isEmpty()) {
            LOG.info("[TcPagarStep] nenhum fornecedor no cadastro — pagar fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_empresa, id_usuario, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, competencia, parcela, "
                + "valor_original, valor, historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', '00', "
                + "?,?,?,?, NULL, ?,?,?,?,?)");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery("SELECT DOCUMENTO, FORNECEDOR, DTLANCA, VENCI, VALOR, TOTAL, "
                               + "NUMPARC, TOTPARC, DESCRICAO, DUPLICATA FROM PAGAR");
            while (rs.next()) {
                double valor = TcUtil.num(rs, "TOTAL");
                if (valor <= 0) valor = TcUtil.num(rs, "VALOR");
                if (valor <= 0) { ign++; continue; }

                String codFor = TcUtil.txt(rs, "FORNECEDOR");
                Integer idFornecedor = codFor.isEmpty() ? null : mapaFor.get(codFor);
                if (idFornecedor == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor no cadastro (FORNECEDOR="
                        + codFor + ", doc=" + TcUtil.txt(rs, "DOCUMENTO") + ")");
                    ign++; continue;
                }

                String emissao = TcUtil.data(rs, "DTLANCA");
                if (emissao == null) emissao = hoje;
                String vencimento = TcUtil.data(rs, "VENCI");
                if (vencimento == null) vencimento = emissao;

                try {
                    pst.setInt(1, idFornecedor.intValue());
                    pst.setString(2, fit(TcUtil.txt(rs, "DUPLICATA"), 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(TcReceberStep.parcela(
                        TcUtil.txt(rs, "NUMPARC"), TcUtil.txt(rs, "TOTPARC")), 6));
                    pst.setDouble(7, valor);
                    pst.setDouble(8, valor);
                    pst.setString(9, fit(TcUtil.txt(rs, "DESCRICAO"), 100));
                    pst.setString(10, "MIGRACAO TOTAL CONTROL: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "pagar " + TcUtil.txt(rs, "DOCUMENTO")
                        + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando pagar: " + e.getMessage(), e);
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

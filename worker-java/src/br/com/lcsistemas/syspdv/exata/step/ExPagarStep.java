package br.com.lcsistemas.syspdv.exata.step;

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
 * EXATA ({@code CPAGAR}) &rarr; {@code lc_sistemas.pagar} (títulos EM ABERTO).
 *
 * <p>Em aberto é o que não tem {@code DATA_PAGAMENTO} — o filtro do script. Na base de
 * referência são <b>383 títulos de 1.327, R$ 788.352,55</b>.
 *
 * <p>Sem fornecedor no cadastro o título fica de fora ({@code where id_fornecedor is not null}
 * no script). A ligação é {@code FKFORNECE} &rarr; o código que o {@link ExFornecedorStep}
 * guardou no mapa.
 */
public class ExPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Object o = ctx.get(ExUtil.MAPA_FORNECEDOR);
        Map<String, Integer> mapaForn = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaForn == null || mapaForn.isEmpty()) {
            LOG.info("[ExPagarStep] nenhum fornecedor no cadastro — pagar fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0, semDono = 0;
        PreparedStatement pst = null;
        Statement st = null; ResultSet rs = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, competencia, parcela, "
                + "valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, "
                + "multa_pag, multa, juros, agencia, conta, conciliado, numero_cheque, "
                + "numero_boleto, historico, valor_arec, obs) "
                // 11 interrogacoes: id_fornecedor, numero_nf, lancamento, emissao, vencimento,
                // competencia, valor_original, valor, valor_desc, historico e obs.
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', '00', ?, "
                + "?,?,?,?,'1/1', ?,?,?,0.000,NULL,0.000,0.000, 0.000,0.000, "
                + "'','','','','', ?,0.000,?)");

            st = ctx.getOrigemConn().createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, FKFORNECE, DOC, DATA, DTVENCIMENTO, VALOR, DESCONTO, HISTORICO "
              + "FROM CPAGAR WHERE DATA_PAGAMENTO IS NULL ORDER BY DTVENCIMENTO");

            while (rs.next()) {
                double valor = ExUtil.num(rs, "VALOR");
                if (valor <= 0) { ign++; continue; }

                String codigo = ExUtil.txt(rs, "FKFORNECE");
                Integer idForn = codigo.isEmpty() ? null : mapaForn.get(codigo);
                if (idForn == null) { semDono++; ign++; continue; }

                String emissao = ExUtil.data(rs, "DATA");
                if (emissao == null) emissao = hoje;
                String vencimento = ExUtil.data(rs, "DTVENCIMENTO");
                if (vencimento == null) vencimento = emissao;
                String doc = ExUtil.txt(rs, "DOC");
                if (doc.isEmpty()) doc = ExUtil.txt(rs, "CODIGO");

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(doc, 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao);
                    pst.setString(5, vencimento);
                    pst.setString(6, vencimento);
                    pst.setDouble(7, valor);
                    pst.setDouble(8, valor);
                    pst.setDouble(9, ExUtil.num(rs, "DESCONTO"));
                    pst.setString(10, fit(ExUtil.txt(rs, "HISTORICO"), 100));
                    pst.setString(11, "MIGRADO DO SISTEMA EXATA: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "pagar doc=" + doc + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando receber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semDono > 0) {
            LOG.info("[ExPagarStep] " + semDono + " titulo(s) sem fornecedor no cadastro do LC.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

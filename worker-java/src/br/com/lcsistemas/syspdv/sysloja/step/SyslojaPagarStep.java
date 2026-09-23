package br.com.lcsistemas.syspdv.sysloja.step;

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
 * SYS LOJA / TK2000 ({@code duplpaga}) → {@code lc_sistemas.pagar}.
 *
 * <p>SCRIPT: só o que está em aberto ({@code where datpag is null}) e só quando o fornecedor
 * foi encontrado ({@code and id_fornecedor is not null}). O de-para do fornecedor, que o
 * script fazia com a coluna temporária {@code codigo} no destino, vem do mapa que o
 * FornecedorStep deixou no contexto.
 *
 * <p>O script grava {@code valor_original} e {@code valor} com o mesmo {@code valdup}, e leva
 * o número da duplicata na {@code obs} ({@code concat('Doc: ', nrodup)}).
 */
public class SyslojaPagarStep extends StepBase {

    /** SCRIPT: {@code id_pagamento, id_planocontas, id_contamovimento} = 6, 28, 1. */
    private static final int ID_PAGAMENTO_SYSLOJA   = 6;
    private static final int ID_PLANOCONTAS_SYSLOJA = 28;
    private static final int ID_CONTAMOV_SYSLOJA    = 1;

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<Integer, Integer> mapaFornecedor = ctx.getMapaFornecedor();
        String historico = "Migracao: " + SyslojaData.hoje();

        int ins = 0, ign = 0, err = 0, semFornecedor = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT NroDup, CodFor, DatDup, DatVen, ValDup FROM "
                + SyslojaEsquema.tabela(ctx, origem, "duplpaga") + " WHERE DatPag IS NULL");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar("
                + "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, "
                + "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, "
                + "vencimento, competencia, parcela, valor_original, valor, valor_desc, valor_pag, "
                + "data_pag, juros_pag, multa_pag, multa, juros, agencia, conta, conciliado, "
                + "numero_cheque, numero_boleto, historico, valor_arec, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_SYSLOJA + ", "
                + ID_PLANOCONTAS_SYSLOJA + ", " + ID_CONTAMOV_SYSLOJA + ", "
                + "'FD', 'CA', '00', '', ?, ?, ?, NULL, '1/1', ?, ?, 0.000, 0.000, NULL, "
                + "0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, 0.000, ?)");

            while (rs.next()) {
                Integer codFor = toIntOrNull(rs.getString("CodFor"));
                Integer idFornecedor = codFor == null ? null : mapaFornecedor.get(codFor);
                if (idFornecedor == null) { semFornecedor++; ign++; continue; }

                String lancamento = SyslojaData.data(rs, "DatDup");
                String vencimento = SyslojaData.data(rs, "DatVen");
                String nroDup = txt(rs.getString("NroDup"));
                double valor = numBR(rs, "ValDup");

                try {
                    pst.setInt(1, idFornecedor.intValue());
                    pst.setString(2, lancamento);
                    // SCRIPT: emissao = concat(datdup,' ',time(now()))
                    pst.setString(3, lancamento == null ? SyslojaData.agora()
                                                        : lancamento + " " + SyslojaData.horaAgora());
                    pst.setString(4, vencimento);
                    pst.setDouble(5, valor);
                    pst.setDouble(6, valor);
                    pst.setString(7, historico);
                    pst.setString(8, "Doc: " + nroDup);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SyslojaPagarStep] NroDup=" + nroDup + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar NroDup=" + nroDup + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo duplpaga: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semFornecedor > 0) {
            LOG.warning("[SyslojaPagarStep] " + semFornecedor
                + " titulo(s) em aberto sem fornecedor correspondente — nao migrados (regra do script).");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    static String txt(String v) { return v == null ? "" : v.trim(); }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

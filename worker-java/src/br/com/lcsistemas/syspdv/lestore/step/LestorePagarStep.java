package br.com.lcsistemas.syspdv.lestore.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.Map;

/**
 * LE STORE ({@code public.cpagar} em aberto) &rarr; {@code lc_sistemas.pagar}.
 *
 * <p>Mesmo desenho do receber — a consulta e o critério de "em aberto" estão em
 * {@link LestoreFinanceiro}; o que muda é a contraparte, que aqui é o fornecedor.
 *
 * <p>O script do setor <b>não</b> migra contas a pagar: ele só faz um {@code SELECT} em
 * {@code cpagar} para o analista olhar. A tabela existe no backup, com FK para
 * {@code fornecedor} e a mesma estrutura do {@code creceber}, então o step existe — mas ver o
 * limite registrado em {@link LestoreFinanceiro}: no backup de referência ela está vazia.
 */
public class LestorePagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<Integer, Integer> mapaFornecedor = LeUtil.mapa(ctx, LestoreFornecedorStep.CHAVE_MAPA);
        String hoje = new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        String historico = "MIGRACAO LE STORE: " + hoje;

        int ins = 0, ign = 0, err = 0, semFornecedor = 0, naoMigrado = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(LestoreFinanceiro.pagar());

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, parcela, valor_original, valor, "
                + "historico, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", "
                + "'FP', 'CA', '00', ?, ?, ?, ?, '1/1', ?, ?, ?, ?)");

            while (rs.next()) {
                Integer idOrigem = toIntOrNull(rs.getString("id_contraparte"));
                if (idOrigem == null) { semFornecedor++; ign++; continue; }

                Integer idFornecedor = mapaFornecedor.get(idOrigem);
                if (idFornecedor == null) { naoMigrado++; ign++; continue; }

                String lancamento = LestoreReceberStep.soData(rs.getString("data"));
                if (lancamento == null) lancamento = hoje;
                String vencimento = LestoreReceberStep.soData(rs.getString("data_vencimento"));
                if (vencimento == null) vencimento = lancamento;

                String documento = LeUtil.primeiroPreenchido(
                    rs.getString("nota"), rs.getString("documento"));
                String descricao = LeUtil.s(rs.getString("descricao"));
                double saldo = LeUtil.clamp(numBR(rs, "saldo"));

                try {
                    pst.setInt(1, idFornecedor.intValue());
                    pst.setString(2, fit(documento, 20));
                    pst.setString(3, lancamento);                 // lancamento é DATE
                    pst.setString(4, lancamento + " 00:00:00");   // emissao é DATETIME
                    pst.setString(5, vencimento);
                    pst.setDouble(6, saldo);
                    pst.setDouble(7, saldo);
                    pst.setString(8, historico);
                    pst.setString(9, fit((descricao.isEmpty() ? "" : descricao + " | ")
                        + "DOC " + documento + " | " + historico, 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[LestorePagarStep] doc=" + documento + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar doc=" + documento + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo cpagar: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semFornecedor > 0) {
            LOG.warning("[LestorePagarStep] " + semFornecedor
                + " titulo(s) sem fornecedor na origem.");
        }
        if (naoMigrado > 0) {
            LOG.warning("[LestorePagarStep] " + naoMigrado
                + " titulo(s) de fornecedor que nao veio na migracao.");
        }
        LOG.info("[LestorePagarStep] inseridos=" + ins + " ignorados=" + ign + " erros=" + err);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar",
            "rollback LestorePagarStep");
    }
}

package br.com.lcsistemas.syspdv.jc.step;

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
 * JC Sistemas ({@code CADCONTAS} com {@code D5 = 'PAGAR'}) &rarr; {@code lc_sistemas.pagar}.
 *
 * <p>Mesma tabela do receber: o que separa os dois é o texto do {@code D5}. O fornecedor é
 * encontrado pelo nome ({@code D7}), porque a conta não guarda código.
 *
 * <p><b>Título sem fornecedor não entra.</b> O script deixaria o {@code id_fornecedor} nulo;
 * aqui a linha é contada como ignorada, porque conta a pagar sem fornecedor não abre no LC.
 *
 * <p>Na base de referência o {@code D5} só tem RECEBER e RECEBIDA — este cliente não usava
 * contas a pagar, e o step deve terminar com zero. Isso é dado, não defeito.
 */
public class JcPagarStep extends StepBase {

    private static final int ID_PAGAMENTO_JC   = 46;
    private static final int ID_PLANOCONTAS_JC = 108;
    private static final int ID_CONTAMOV_JC    = 1;

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<String, Integer> mapaFornecedor =
            JcProdutoStep.mapaTexto(ctx, JcFornecedorStep.CHAVE_MAPA_NOME);
        String obsBase = "MIGRACAO JC SISTEMAS: " + JcUtil.hoje();

        int ins = 0, ign = 0, err = 0, semFornecedor = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT D2, D3, D4, D6, D7 FROM dbo.CadContas WHERE D5 = 'PAGAR'");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, parcela, valor_original, valor, "
                + "historico, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_JC + ", "
                + ID_PLANOCONTAS_JC + ", " + ID_CONTAMOV_JC + ", "
                + "'FP', 'CA', '00', '', ?, ?, ?, '1/1', ?, ?, ?, ?)");

            while (rs.next()) {
                double valor = numBR(rs, "D4");
                if (valor <= 0) { ign++; continue; }          // SCRIPT: D4 > 0

                String nome = JcUtil.txt(rs.getString("D7"));
                Integer idFornecedor = mapaFornecedor.get(nome.toUpperCase());
                if (idFornecedor == null) { semFornecedor++; ign++; continue; }

                String emissao = JcUtil.data(rs, "D2");
                if (emissao == null) emissao = JcUtil.hoje();
                String obs = "FORNECEDOR: " + nome + " | " + obsBase;

                try {
                    pst.setInt(1, idFornecedor.intValue());
                    pst.setString(2, emissao);
                    pst.setString(3, emissao + " " + JcUtil.horaAgora());
                    pst.setString(4, JcUtil.data(rs, "D3"));
                    pst.setDouble(5, valor);
                    pst.setDouble(6, valor);
                    pst.setString(7, fit(JcUtil.txt(rs.getString("D6")), 100));
                    pst.setString(8, fit(obs, 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[JcPagarStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CadContas (pagar): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semFornecedor > 0) {
            LOG.warning("[JcPagarStep] " + semFornecedor
                + " titulo(s) sem fornecedor correspondente — nao migrados.");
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

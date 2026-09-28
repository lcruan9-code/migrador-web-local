package br.com.lcsistemas.syspdv.sigecomplus.step;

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
 * SIGECOM PLUS ({@code contapag}) &rarr; {@code lc_sistemas.pagar}.
 *
 * <p>SCRIPT: {@code where baixado = 0 and descricao <> ''} — só o que ainda não foi pago.
 * Atenção ao tipo: na origem PostgreSQL {@code baixado} é <b>boolean</b> (o script usa
 * {@code = 0} porque lá o banco já tinha virado MySQL).
 *
 * <p>A conta não guarda o fornecedor: o vínculo é pelo <b>texto</b> da {@code descricao}
 * batendo com o nome do fornecedor. Quem não casa vai para o fornecedor 1, como manda o
 * script — no banco de referência o cadastro de fornecedor está vazio, então os 5 títulos em
 * aberto caem todos ali.
 */
public class SgPagarStep extends StepBase {

    private static final int ID_PAGAMENTO_SG   = 46;
    private static final int ID_PLANOCONTAS_SG = 108;
    private static final int ID_CONTAMOV_SG    = 1;

    /** SCRIPT: título sem fornecedor casado fica no fornecedor 1. */
    private static final int FORNECEDOR_PADRAO = 1;

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        if (!SgEsquema.tem(ctx, pg, "contapag")) {
            LOG.info("[SgPagarStep] banco sem a tabela contapag (PDV) — nada a migrar.");
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<String, Integer> mapaFornecedor =
            SgProdutoStep.mapaTexto(ctx, SgFornecedorStep.CHAVE_MAPA_NOME);
        String historico = "Migracao: " + SgUtil.hoje();

        int ins = 0, ign = 0, err = 0, semFornecedor = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT descricao, numdoc, valor, entrada, vencimento, parcela, obs "
                + "FROM contapag WHERE NOT baixado AND descricao <> ''");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, parcela, valor_original, valor, "
                + "historico, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_SG + ", "
                + ID_PLANOCONTAS_SG + ", " + ID_CONTAMOV_SG + ", "
                + "'FP', 'CA', '00', '', ?, ?, ?, '1/1', ?, ?, ?, ?)");

            while (rs.next()) {
                String descricao = SgUtil.txt(rs.getString("descricao"));
                Integer idForn = mapaFornecedor.get(descricao.toUpperCase());
                if (idForn == null) { semFornecedor++; idForn = Integer.valueOf(FORNECEDOR_PADRAO); }

                double valor = numBR(rs, "valor");
                String entrada = SgUtil.data(rs, "entrada");
                if (entrada == null) entrada = SgUtil.hoje();
                String obs = "DESC: " + descricao + " | DOC: " + SgUtil.txt(rs.getString("numdoc"));

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, entrada);
                    pst.setString(3, entrada + " " + SgUtil.horaAgora());
                    pst.setString(4, SgUtil.data(rs, "vencimento"));
                    pst.setDouble(5, valor);
                    pst.setDouble(6, valor);
                    pst.setString(7, historico);
                    pst.setString(8, fit(obs, 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SgPagarStep] " + descricao + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar " + descricao + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo contapag: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semFornecedor > 0) {
            LOG.warning("[SgPagarStep] " + semFornecedor
                + " titulo(s) sem fornecedor casado pelo nome — foram para o fornecedor 1.");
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

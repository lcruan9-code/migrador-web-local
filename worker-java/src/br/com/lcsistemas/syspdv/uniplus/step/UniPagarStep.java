package br.com.lcsistemas.syspdv.uniplus.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Map;

/**
 * UNIPLUS ({@code financeiro} com {@code tipo = 'P'}) &rarr; {@code lc_sistemas.pagar}.
 *
 * <p>É a <b>mesma tabela</b> do contas a receber — o que separa os dois lados é a coluna
 * {@code tipo}, que o próprio banco documenta como <b>"P=Pagar; R=Receber"</b>. A regra completa e
 * as evidências estão em {@link UniFinanceiroSql}.
 *
 * <p>A contraparte ({@code financeiro.identidade}) é o <b>fornecedor</b>, e o título só entra se
 * o {@code tipodocumentofinanceiro.acao} for <b>3</b> — o que o UNIPLUS chama de "Pagar"
 * (Duplicata, Duplicata 3º, Carteira digital pagar).
 *
 * <p><b>LIMITAÇÃO REGISTRADA — este step nunca processou uma linha.</b> A base de referência não
 * tem <b>nenhum</b> título de pagar: {@code tipo = 'R'} nas 9.963 linhas de {@code financeiro}.
 * Também não tem compra: {@code notafiscal}, {@code pedidocompra},
 * {@code documentofiscalfornecedor} e {@code notafiscaldocumentofinanceiro} estão todas vazias, e
 * não há uma única operação de entrada. O mapeamento está escrito a partir da estrutura e dos
 * comentários que o próprio banco guarda, mas <b>não foi exercitado por dado</b>. Na primeira base
 * com compra, conferir a linha que este step loga contra o relatório do cliente antes de entregar.
 */
public class UniPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        logarDistribuicao(pg);

        Object o = ctx.get(UniUtil.MAPA_FORNECEDOR);
        Map<String, Integer> mapaForn = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaForn == null || mapaForn.isEmpty()) {
            LOG.warning("[UniPagarStep] mapa de fornecedores vazio — pagar fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        int ins = 0, ign = 0, err = 0;
        double soma = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        String stamp = new Timestamp(System.currentTimeMillis()).toString();
        String hoje = new java.sql.Date(System.currentTimeMillis()).toString();
        try {
            st = pg.createStatement();
            rs = st.executeQuery(UniFinanceiroSql.emAberto('P', UniFinanceiroSql.ACAO_PAGAR));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, competencia, parcela, "
                + "valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, "
                + "multa, juros, agencia, conta, conciliado, numero_cheque, numero_boleto, "
                + "historico, valor_arec, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', '00', ?, "
                + "?,?,?,?,?, ?,?,0.000,0.000,NULL,0.000,0.000, 0.000,0.000, "
                + "'','','','','', ?,0.000,?)");

            while (rs.next()) {
                String codForn = UniUtil.txt(rs, "identidade");
                Integer idForn = mapaForn.get(codForn);
                if (idForn == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor no cadastro (identidade="
                        + codForn + ", titulo " + UniUtil.txt(rs, "id") + ")");
                    ign++; continue;
                }

                double saldo = UniUtil.clamp(rs.getDouble("saldo"));
                if (saldo <= 0) { ign++; continue; }

                String titulo = UniUtil.txt(rs, "id");
                String emissao = UniUtil.data(rs, "emissao");
                String vencimento = UniUtil.data(rs, "vencimento");
                if (emissao == null) emissao = vencimento != null ? vencimento : hoje;
                if (vencimento == null) vencimento = emissao;
                String parcela = UniUtil.txt(rs, "parcela");

                String obs = "UNIPLUS titulo " + titulo
                    + " | DOC " + UniUtil.txt(rs, "documento")
                    + " | " + UniUtil.txt(rs, "tipodoc")
                    + " | " + UniUtil.txt(rs, "historico");

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(UniUtil.txt(rs, "documento"), 12)); // numero_nf
                    pst.setString(3, emissao);                               // lancamento
                    pst.setString(4, emissao + " 00:00:00");                 // emissao
                    pst.setString(5, vencimento);
                    pst.setString(6, emissao);                               // competencia
                    pst.setString(7, fit(parcela.isEmpty() ? "1/1" : parcela + "/1", 6));
                    pst.setDouble(8, saldo);                                 // valor_original
                    pst.setDouble(9, saldo);                                 // valor
                    pst.setString(10, "Migracao UNIPLUS: " + stamp);
                    pst.setString(11, obs);
                    pst.executeUpdate();
                    ins++;
                    soma += saldo;
                } catch (SQLException e) {
                    LOG.warning("[UniPagarStep] titulo=" + titulo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar titulo=" + titulo + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo financeiro: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[UniPagarStep] " + ins + " titulo(s) a pagar em aberto, soma R$ "
            + Math.round(soma * 100) / 100.0 + " (ignorados " + ign + ", erros " + err + ").");

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O que havia em aberto do lado do pagar, por ação do tipo de documento. */
    private void logarDistribuicao(Connection pg) {
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(UniFinanceiroSql.sqlDistribuicaoAcao('P'));
            boolean algum = false;
            while (rs.next()) {
                algum = true;
                LOG.info("[UniPagarStep] acao=" + UniUtil.txt(rs, "acao") + " ("
                    + UniUtil.txt(rs, "descricao") + "): " + rs.getInt("titulos")
                    + " titulo(s), R$ " + rs.getDouble("saldo"));
            }
            if (!algum) LOG.info("[UniPagarStep] a origem nao tem nenhum titulo com tipo = 'P'.");
        } catch (SQLException e) {
            LOG.warning("[UniPagarStep] lendo distribuicao por acao: " + e.getMessage());
        } finally { close(rs); close(st); }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

package br.com.lcsistemas.syspdv.ourofarma.step;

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
 * VSM ({@code pagar}) &rarr; {@code lc_sistemas.pagar}.
 *
 * <h3>O step que o script do setor não tem</h3>
 *
 * <p>O script do OURO FARMA para no contas a receber, e o próprio catálogo do portal já
 * registrava {@code faltando: ["pagar"]}. Mas a origem tem a tabela, com dinheiro dentro:
 * dos 12.231 títulos, <b>65 estão em aberto, somando R$ 26.150,75</b>.
 *
 * <h3>O que é "em aberto" aqui</h3>
 *
 * <p>Medido nas três colunas que falam de baixa:
 * <ul>
 *   <li>{@code STATUS='9'}: 12.137 títulos, <b>todos</b> com {@code DATABAIXA} preenchida e
 *       saldo zero — são os pagos;</li>
 *   <li>{@code STATUS='3'}: 29 títulos, {@code DATABAIXA} nula mas <b>saldo zero</b> — não
 *       há o que cobrar;</li>
 *   <li>{@code STATUS='0'}: 65 títulos, {@code DATABAIXA} nula e saldo positivo. <b>São
 *       esses.</b></li>
 * </ul>
 *
 * <p>O filtro usa as três condições juntas ({@code SALDO > 0 AND DATABAIXA IS NULL}) em vez
 * de confiar só no {@code STATUS}: o contrato §5 avisa que o significado de uma coluna
 * chamada STATUS já enganou antes (no TEK, {@code 'C'} era venda cancelada, não "em aberto").
 *
 * <h3>A ponte com o fornecedor é o IDFAVORECIDO</h3>
 *
 * <p>{@code pagar.IDFAVORECIDO} casa com {@code fornecedores.IDFAVORECIDO} em <b>65 de 65</b>
 * títulos, e com {@code fornecedores.CODFORN} em apenas <b>55</b>. Ligar pelo código do
 * fornecedor — o reflexo natural — perderia 10 títulos em silêncio.
 *
 * <h3>A data do fim do mundo</h3>
 *
 * <p>{@code DATAVENC} vai de 2007-05-18 a <b>8070-01-23</b> nesta base. O ano de quatro
 * dígitos passa em qualquer coluna {@code date}, então não quebra nada — mas aparece no
 * relatório de vencidos do lojista como um título que nunca vence. Fica como está: é o dado
 * do cliente, e corrigir exigiria adivinhar o ano certo.
 */
public class OurofarmaPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<Integer, Integer> mapaFav =
            (Map<Integer, Integer>) ctx.get(OurofarmaFornecedorStep.CHAVE_MAPA_FAVORECIDO);
        if (mapaFav == null || mapaFav.isEmpty()) {
            throw new MigracaoException(getNome(),
                "O mapa de favorecidos esta vazio — o FornecedorStep tem de rodar antes.");
        }
        String hoje = new java.text.SimpleDateFormat("dd/MM/yyyy")
            .format(new java.util.Date());

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT IDPAGAR, IDFAVORECIDO, NUMDOCTO, SALDO, "
                + OfUtil.txtSql("OBS") + " AS OBS, "
                + OfUtil.dataSql("DATALANC") + " AS LANCAMENTO, "
                + OfUtil.dataSql("DATAEMISSAO") + " AS EMISSAO, "
                + OfUtil.dataSql("DATAVENC") + " AS VENCIMENTO "
                + "FROM " + OfUtil.SCHEMA + ".pagar "
                + "WHERE SALDO > 0 AND DATABAIXA IS NULL "
                + "ORDER BY IDPAGAR");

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
                int idTitulo = rs.getInt("IDPAGAR");
                int favorecido = rs.getInt("IDFAVORECIDO");
                Integer idForn = mapaFav.get(Integer.valueOf(favorecido));
                if (idForn == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor no cadastro (IDFAVORECIDO="
                        + favorecido + ", titulo=" + idTitulo + ")");
                    ign++; continue;
                }

                String lancamento = rs.getString("LANCAMENTO");
                String emissao    = rs.getString("EMISSAO");
                String vencimento = rs.getString("VENCIMENTO");
                if (emissao == null) emissao = lancamento;
                if (lancamento == null) lancamento = emissao;
                if (vencimento == null) vencimento = emissao;

                double saldo = numBR(rs, "SALDO");
                try {
                    pst.setInt(1, idForn.intValue());
                    // documento: o número do documento do fornecedor (ex.: "1197579-13/4").
                    pst.setString(2, fit(OfUtil.txt(rs.getString("NUMDOCTO")), 15));
                    pst.setString(3, lancamento);
                    pst.setString(4, emissao == null ? null : emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setDouble(6, saldo);     // valor_original
                    pst.setDouble(7, saldo);     // valor
                    pst.setString(8, "Migracao VSM: " + hoje);
                    pst.setString(9, fit(OfUtil.txt(rs.getString("OBS")), 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[OurofarmaPagarStep] titulo=" + idTitulo + ": "
                        + e.getMessage());
                    guardarAmostraErro(ctx, "pagar titulo=" + idTitulo + " -> "
                        + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo pagar: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[OurofarmaPagarStep] " + ins + " titulos em aberto migrados ("
            + ign + " sem fornecedor, " + err + " com erro).");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

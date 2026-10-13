package br.com.lcsistemas.syspdv.neopdv.step;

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
 * NEOPDV ({@code FLUXOCAIXA} com fornecedor) &rarr; {@code lc_sistemas.pagar} (EM ABERTO).
 *
 * <p>O outro lado do livro-caixa: mesma tabela do {@link NeoReceberStep}, só que apontando
 * para {@code CODFORNECEDOR} em vez de {@code CODCLIENTE}. Em aberto é o que não tem baixa
 * ({@code DATAPAGTO IS NULL}).
 *
 * <p><b>Sem gabarito de dados.</b> O script do setor não cobre o contas a pagar, e o banco de
 * referência (mar/2023) tem <b>zero</b> linhas com fornecedor — as 393 da FLUXOCAIXA são todas
 * de venda no PDV. As tabelas que poderiam guardar compra a prazo ({@code ESCRIMOV},
 * {@code ESCRIMOV_PARCELA}, {@code RECEBIMENTO}, {@code NOTAFISCAL}) chegaram vazias também.
 * O mapeamento aqui é o simétrico do a receber, na mesma tabela e com as mesmas colunas, mas
 * <b>ainda não foi conferido contra um banco que tenha títulos a pagar</b> — ao migrar o
 * primeiro cliente que use, confira o total contra um relatório do próprio NEOPDV.
 */
public class NeoPagarStep extends StepBase {

    /** Em aberto é o que não tem baixa. */
    static final String SQL_EM_ABERTO = "DATAPAGTO IS NULL AND COALESCE(CODFORNECEDOR,0) > 0";

    @Override public String getNome() { return "PagarStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Object o = ctx.get(NeoFornecedorStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaForn = o instanceof Map ? (Map<Integer, Integer>) o : null;
        if (mapaForn == null || mapaForn.isEmpty()) {
            LOG.warning("[NeoPagarStep] mapa de fornecedores vazio — pagar fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, CODFORNECEDOR, NUMEROPARCELA, QTDEPARCELAS, VALORLIQUIDO, "
                + "DATAVENC, DATAEMISSAO, "
                + "CAST(NUMERODOCUMENTO AS VARCHAR(20) CHARACTER SET OCTETS) AS NUMERODOCUMENTO, "
                + "CAST(NUMERONF AS VARCHAR(20) CHARACTER SET OCTETS) AS NUMERONF, "
                + "CAST(DESCRICAO AS VARCHAR(100) CHARACTER SET OCTETS) AS DESCRICAO "
                + "FROM FLUXOCAIXA WHERE " + SQL_EM_ABERTO);

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_usuario, id_empresa, id_pagamento, "
                + "id_planocontas, id_fornecedor, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, parcela, valor_original, valor, "
                + "valor_desc, valor_pag, data_pag, juros_pag, multa_pag, multa, juros, "
                + "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, "
                + "valor_arec, obs) "
                + "VALUES (" + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", ?, " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', "
                + "?,?,?,?,?,?, ?,?, 0.000, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, "
                + "'', '', NULL, '', '', ?, 0.000, ?)");

            while (rs.next()) {
                int cod = rs.getInt("CODIGO");
                int codForn = rs.getInt("CODFORNECEDOR");
                Integer idForn = mapaForn.get(Integer.valueOf(codForn));
                if (idForn == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor no cadastro (CODFORNECEDOR="
                        + codForn + ", titulo CODIGO=" + cod + ")");
                    ign++; continue;
                }

                String emissao = NeoUtil.data(rs, "DATAEMISSAO", hoje);
                String vencimento = NeoUtil.data(rs, "DATAVENC", emissao);
                double valor = numBR(rs, "VALORLIQUIDO");

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(octets(rs, "NUMERODOCUMENTO"), 20));
                    pst.setString(3, fit(octets(rs, "NUMERONF"), 12));
                    pst.setString(4, emissao);
                    pst.setString(5, emissao + " 00:00:00");
                    pst.setString(6, vencimento);
                    pst.setString(7, fit(NeoReceberStep.parcela(rs.getInt("NUMEROPARCELA"),
                                                                rs.getInt("QTDEPARCELAS")), 6));
                    pst.setDouble(8, valor);
                    pst.setDouble(9, valor);
                    pst.setString(10, octets(rs, "DESCRICAO"));
                    pst.setString(11, "MIGRACAO NEOPDV: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NeoPagarStep] CODIGO=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar CODIGO=" + cod + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo FLUXOCAIXA: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (ins == 0) {
            LOG.info("[NeoPagarStep] Nenhum titulo a pagar na FLUXOCAIXA — o NEOPDV so' guarda "
                   + "aqui o que tem fornecedor, e este banco nao tem nenhum.");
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

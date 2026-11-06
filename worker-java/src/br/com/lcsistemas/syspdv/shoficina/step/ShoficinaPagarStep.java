package br.com.lcsistemas.syspdv.shoficina.step;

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
 * SHOFICINA ({@code CONTAS} com {@code TIPO='P'}) &rarr; {@code lc_sistemas.pagar}.
 *
 * <h3>O defeito que este step existe para não repetir</h3>
 *
 * <p>O script do setor zera os {@code ECF_*} nulos e filtra {@code saldo > 0}. Só que as
 * cinco colunas {@code ECF_*} são <b>nulas em todos</b> os 4.931 títulos a pagar — elas são
 * a forma de pagamento do caixa, que só faz sentido no contas a <i>receber</i>. Zeradas, o
 * saldo vira igual ao valor e a condição passa a ser verdadeira para a tabela inteira.
 *
 * <p>Medido: o script migraria <b>4.931 títulos, R$ 1.913.775,61</b>, de 2008 em diante.
 * O que está realmente em aberto é <b>106 títulos, R$ 46.581,42</b> — <b>97,6% do valor são
 * contas já pagas</b>, que o lojista veria como dívida no LC no primeiro dia de uso.
 *
 * <p>Quem marca a baixa é {@code PAGO}, preenchido em 100% das 26.708 linhas de
 * {@code CONTAS} e ignorado pelo script. Ver {@link ShUtil#emAberto}.
 *
 * <h3>A ponte com o fornecedor é o COD_CLIENTE</h3>
 *
 * <p>Parece erro de digitação, mas não é: {@code CONTAS.COD_FORNECEDOR} é <b>zero nas
 * 26.708 linhas</b>, e quem guarda o código do fornecedor no título a pagar é o campo
 * {@code COD_CLIENTE}. O script do setor já faz assim, e está certo. Medido: dos 106 em
 * aberto, <b>106 casam</b> com {@code FORNECEDORES.CODIGO}.
 *
 * <p><b>O código é ambíguo entre as duas tabelas</b> — 4.563 títulos têm um
 * {@code COD_CLIENTE} que existe tanto em {@code CLIENTES} quanto em {@code FORNECEDORES}.
 * Quem decide onde procurar é o {@code TIPO} do título, não o código: aqui, por ser
 * {@code 'P'}, é sempre no cadastro de fornecedores.
 *
 * <h3>O tipo F fica de fora</h3>
 *
 * <p>{@code CONTAS.TIPO} tem um terceiro valor, {@code 'F'} (614 títulos, 36 em aberto
 * somando R$ 63.020,99). Pelas observações — "SALARIO OUT/26", "SALARIO SET/26" — é folha de
 * pagamento, e o código de favorecido deles (10, em 135 títulos) nem existe no cadastro.
 * Decisão do Ruan em 06/11/2026: <b>não migrar</b>, como o script já fazia. Folha não é
 * conta de fornecedor.
 */
public class ShoficinaPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<Integer, Integer> mapaForn =
            (Map<Integer, Integer>) ctx.get(ShoficinaFornecedorStep.CHAVE_MAPA);
        if (mapaForn == null || mapaForn.isEmpty()) {
            throw new MigracaoException(getNome(),
                "O mapa de fornecedores esta vazio — o FornecedorStep tem de rodar antes.");
        }
        String hoje = new java.text.SimpleDateFormat("dd/MM/yyyy")
            .format(new java.util.Date());

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            // UPPER no TIPO porque o próprio script do setor escreve ora 'P', ora 'p'.
            rs = st.executeQuery(
                "SELECT codigo, cod_cliente, referencia, parcela, valor, "
                + "data_docto, vencimento, observacao, obs_cob "
                + "FROM " + ShUtil.ORIGEM + ".contas "
                + "WHERE UPPER(TRIM(tipo)) = 'P' AND UPPER(TRIM(pago)) <> 'S' "
                + "ORDER BY codigo");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, parcela, valor_original, "
                + "valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, multa, "
                + "juros, agencia, conta, conciliado, numero_cheque, numero_boleto, "
                + "historico, valor_arec, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR
                + ", " + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', "
                + "'00', ?,?,?,?,?,?,?, 0.000, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, "
                + "'', '', NULL, '', '', ?, 0.000, ?)");

            while (rs.next()) {
                int idTitulo = rs.getInt("codigo");
                int codForn = rs.getInt("cod_cliente");   // sim, COD_CLIENTE — ver javadoc
                Integer idForn = mapaForn.get(Integer.valueOf(codForn));
                if (idForn == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor no cadastro (COD_CLIENTE="
                        + codForn + ", titulo=" + idTitulo + ")");
                    ign++; continue;
                }

                String lancamento = ShUtil.data(rs, "data_docto");
                String vencimento = ShUtil.data(rs, "vencimento");
                if (lancamento == null) lancamento = vencimento;
                if (vencimento == null) vencimento = lancamento;
                double valor = numBR(rs, "valor");

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(ShUtil.txt(rs.getString("referencia")), 15));
                    pst.setString(3, lancamento);
                    pst.setString(4, lancamento == null ? null : lancamento + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(ShoficinaReceberStep.parcela(rs), 6));
                    pst.setDouble(7, valor);     // valor_original
                    pst.setDouble(8, valor);     // valor
                    pst.setString(9, "Migracao SHOFICINA: " + hoje);
                    pst.setString(10, fit(observacao(rs, idTitulo), 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ShoficinaPagarStep] titulo=" + idTitulo + ": "
                        + e.getMessage());
                    guardarAmostraErro(ctx, "pagar titulo=" + idTitulo + " -> "
                        + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo contas (pagar): "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[ShoficinaPagarStep] " + ins + " titulos em aberto (PAGO='N') migrados; "
            + ign + " sem fornecedor, " + err + " com erro. O tipo 'F' (folha) fica fora.");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A obs do título é varchar(100): o código de origem e o que o balcão escreveu. */
    private static String observacao(ResultSet rs, int codigo) {
        StringBuilder sb = new StringBuilder("CODIGO: ").append(codigo);
        String obs = ShUtil.txt(rs, "observacao");
        String cob = ShUtil.txt(rs, "obs_cob");
        if (!obs.isEmpty()) sb.append(" | ").append(obs);
        if (!cob.isEmpty()) sb.append(" | COB: ").append(cob);
        return sb.toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

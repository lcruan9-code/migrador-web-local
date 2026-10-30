package br.com.lcsistemas.syspdv.i9amazon.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Map;

/**
 * I9 ({@code fin_pagar}) → {@code lc_sistemas.pagar}.
 *
 * <p><b>Aqui o valor vai cheio.</b> O operador confirmou em 29/10/2026 que no I9 a conta a
 * pagar não tem pagamento parcial — ou está paga por inteiro, ou está em aberto —, então o
 * título leva o {@code v_principal} e a situação basta como critério. É diferente do
 * receber, que admite parcial e desconta o {@code v_pago}, e a diferença é de propósito.
 *
 * <p>{@code VINCENDO} entra junto com {@code ABERTO} e {@code VENCIDO}, pelo mesmo motivo
 * explicado em {@link I9ReceberStep}.
 *
 * <p>Este step apaga e repovoa <b>só a tabela {@code pagar}</b> — conferir isso é regra da
 * casa desde o EXATA, onde o PagarStep copiado apagava o {@code receber}.
 *
 * <p>Na base medida {@code fin_pagar} está <b>vazia</b>: não foi exercitado contra dado
 * real ainda.
 */
public class I9PagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<Integer, Integer> mapaFornecedor =
            I9SubcategoriaStep.mapaInt(ctx, I9FornecedorStep.MAPA);
        if (mapaFornecedor.isEmpty()) {
            LOG.warning("[" + getNome() + "] mapa de fornecedor vazio - nenhum titulo vai entrar");
        }
        LOG.info("[" + getNome() + "] situacao na origem: "
               + I9ReceberStep.distribuicao(origem, I9Produtos.TABELA_PAGAR));

        int ins = 0, ign = 0, err = 0, semValor = 0, semFornecedor = 0;
        double soma = 0.0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT id, fornecedor_id, origem, parcela, dt_inclusao, dt_vencimento, "
              + "v_principal FROM " + I9Produtos.TABELA_PAGAR
              + " WHERE UPPER(situacao) IN (" + I9Produtos.situacoesEmAberto() + ")"
              + " ORDER BY id");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar("
              + "id_fornecedor, id_empresa, id_usuario, "
              + "id_pagamento, id_planocontas, id_contamovimento, "
              + "tipo, status, documento, numero_nf, "
              + "lancamento, emissao, vencimento, parcela, "
              + "valor_original, valor, valor_desc, valor_pag, data_pag, "
              + "juros_pag, multa_pag, multa, juros, "
              + "agencia, conta, conciliado, numero_cheque, numero_boleto, "
              + "historico, obs) "
              + "VALUES (?," + ID_EMPRESA + "," + ID_USUARIO + ","
              + ID_PAGAMENTO_PAGAR + "," + ID_PLANOCONTAS_PAGAR + "," + ID_CONTAMOV_PAGAR + ","
              + "'FP','CA','00',?,"
              + "?,?,?,?,"
              + "?,?,0,0,NULL,"
              + "0,0,0,0,"
              + "'','','','','',"
              + "?,?)");

            while (rs.next()) {
                Integer forn = toIntOrNull(rs.getString("fornecedor_id"));
                Integer idFornecedor = forn == null ? null : mapaFornecedor.get(forn);
                if (idFornecedor == null) { semFornecedor++; ign++; continue; }

                double valor = I9Util.clamp(numBR(rs, "v_principal"));
                if (valor <= 0.0) { semValor++; ign++; continue; }

                Integer id = toIntOrNull(rs.getString("id"));
                Timestamp lancamento = rs.getTimestamp("dt_inclusao");

                try {
                    int i = 1;
                    pst.setInt(i++, idFornecedor.intValue());
                    pst.setString(i++, fit(I9Util.s(rs.getString("origem")), 12));
                    I9ReceberStep.setData(pst, i++,
                        lancamento == null ? null : new Date(lancamento.getTime()));
                    I9ReceberStep.setHora(pst, i++, lancamento);
                    I9ReceberStep.setData(pst, i++, rs.getDate("dt_vencimento"));
                    pst.setString(i++, fit(I9Util.s(rs.getString("parcela")), 6));
                    pst.setDouble(i++, valor);
                    pst.setDouble(i++, valor);
                    pst.setString(i++, "MIGRACAO I9");
                    pst.setString(i++, fit("TITULO " + id, 100));
                    pst.executeUpdate();
                    ins++;
                    soma += valor;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] titulo=" + id + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar titulo=" + id + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo contas a pagar: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] em aberto=" + ins
               + " soma=" + String.format(java.util.Locale.US, "%.2f", Double.valueOf(soma))
               + " | descartados: sem valor=" + semValor
               + " sem fornecedor no destino=" + semFornecedor);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback I9PagarStep");
    }
}

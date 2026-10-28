package br.com.lcsistemas.syspdv.lsinsgestor.step;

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
 * LSI NS GESTOR ({@code CONTAS_DETALHE} ⋈ {@code CONTAS_PARCELAS}, tipo {@code P}) →
 * {@code lc_sistemas.pagar}.
 *
 * <p><b>O script do setor não migra o pagar</b> — o catálogo do portal registrava isso
 * como a lacuna deste sistema. É a mesma estrutura do receber, com {@code TIPO = 'P'}.
 *
 * <p>Na base de referência são <b>80 parcelas, R$ 422.435,92</b>, vencendo de 2022-08-10 a
 * 2025-03-10. A maior parte não é de fornecedor: 29 dos 38 títulos (R$ 306.351,67) são de
 * pessoas que a ponte diz serem clientes, e por isso o {@link NsGestorFornecedorStep} dá
 * ficha de fornecedor a elas. Sem isso, três quartos do contas a pagar seriam descartados.
 *
 * <p>Este step apaga e repovoa <b>só a tabela {@code pagar}</b> — conferir isso é regra da
 * casa desde o EXATA, onde o PagarStep copiado apagava o {@code receber}.
 */
public class NsGestorPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<String, Integer> mapaFornecedor =
            NsGestorReceberStep.mapaTexto(ctx, NsGestorFornecedorStep.MAPA);
        if (mapaFornecedor.isEmpty()) {
            LOG.warning("[" + getNome() + "] mapa de fornecedor vazio - nenhum titulo vai entrar");
        }

        Map<Integer, String>  ponte;
        Map<Integer, Integer> totalParcelas;
        try {
            ponte = NsGestorPessoas.ponte(fb);
            totalParcelas = NsGestorPessoas.totalDeParcelas(fb);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo a ponte de pessoa: " + e.getMessage(), e);
        }

        int ins = 0, ign = 0, err = 0;
        int baixados = 0, semPessoa = 0, semCadastro = 0;
        double soma = 0.0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(NsGestorPessoas.sqlContasAbertas(NsGestorPessoas.TIPO_PAGAR));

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
              + "'FD','CA','00',?,"
              + "?,?,?,?,"
              + "?,?,0,0,NULL,"
              + "0,0,0,0,"
              + "'','','','','',"
              + "?,?)");

            while (rs.next()) {
                Integer idPessoa = toIntOrNull(rs.getString("ID_PESSOA"));
                String  chave = idPessoa == null ? null : ponte.get(idPessoa);
                if (chave == null) { semPessoa++; ign++; continue; }

                Integer idFornecedor = mapaFornecedor.get(chave);
                if (idFornecedor == null) { semCadastro++; ign++; continue; }

                double valor = numBR(rs, "VALOR");
                double saldo = NsGestorUtil.clamp(valor - numBR(rs, "VALOR_PAGO"));
                if (saldo <= 0.0) { baixados++; ign++; continue; }

                Integer titulo = toIntOrNull(rs.getString("ID_CONTAS_PARCELAS"));
                String documento = NsGestorUtil.txt(rs, "NUMERO_DOCUMENTO");
                String parcela = NsGestorReceberStep.parcela(
                    NsGestorUtil.txt(rs, "NUMERO_PARCELA"), totalParcelas.get(titulo));
                Timestamp lancamento = rs.getTimestamp("DATA_LANCAMENTO");
                Date vencimento = rs.getDate("DATA_VENCIMENTO");

                try {
                    int i = 1;
                    pst.setInt(i++, idFornecedor.intValue());
                    pst.setString(i++, fit(documento, 12));
                    NsGestorReceberStep.setData(pst, i++,
                        lancamento == null ? null : new Date(lancamento.getTime()));
                    NsGestorReceberStep.setHora(pst, i++, lancamento);
                    NsGestorReceberStep.setData(pst, i++, vencimento);
                    pst.setString(i++, fit(parcela, 6));
                    pst.setDouble(i++, saldo);
                    pst.setDouble(i++, saldo);
                    pst.setString(i++, "MIGRACAO LSI NS GESTOR");
                    pst.setString(i++, fit("TITULO " + titulo, 100));
                    pst.executeUpdate();
                    ins++;
                    soma += saldo;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] titulo=" + titulo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar titulo=" + titulo + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo contas a pagar: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] em aberto=" + ins
               + " soma=" + String.format(java.util.Locale.US, "%.2f", Double.valueOf(soma))
               + " | descartados: ja baixados por valor=" + baixados
               + " sem linha na ponte=" + semPessoa
               + " sem cadastro no destino=" + semCadastro);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar",
                   "rollback NsGestorPagarStep");
    }
}

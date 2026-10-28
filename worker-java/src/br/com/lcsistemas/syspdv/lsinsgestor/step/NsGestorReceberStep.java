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
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/**
 * LSI NS GESTOR ({@code CONTAS_DETALHE} ⋈ {@code CONTAS_PARCELAS}, tipo {@code R}) →
 * {@code lc_sistemas.receber}.
 *
 * <p>Cada linha de {@code CONTAS_DETALHE} é uma parcela; o título fica em
 * {@code CONTAS_PARCELAS}. Em aberto é {@code DATA_PAGAMENTO} nula <b>e</b> situação 1 ou 4
 * (ver {@link NsGestorPessoas#filtroAberto}), com a conferência do valor por cima:
 * {@code VALOR − VALOR_PAGO} tem de sobrar positivo.
 *
 * <p>Na base Firebird de referência são <b>369 parcelas, R$ 226.165,84</b>, vencendo de
 * 2023-02-27 a 2025-08-06, e nenhuma delas tem valor pago lançado. Na base SQL Server não
 * há <b>nenhum</b> título a receber em aberto: as 11.341 parcelas estão todas pagas.
 *
 * <p><b>O cliente é o próprio {@code ID_PESSOA}</b> — ver a prova em
 * {@link NsGestorPessoas}, incluindo por que a tabela {@code IDCLIENTEFORNECEDOR} não entra
 * nessa conta.
 */
public class NsGestorReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<Integer, Integer> mapaCliente = mapaDeInteiros(ctx, NsGestorClienteStep.MAPA);
        if (mapaCliente.isEmpty()) {
            LOG.warning("[" + getNome() + "] mapa de cliente vazio - nenhum titulo vai entrar");
        }

        Map<Integer, Integer> totalParcelas;
        try {
            totalParcelas = NsGestorPessoas.totalDeParcelas(fb);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro contando parcelas: " + e.getMessage(), e);
        }

        int ins = 0, ign = 0, err = 0;
        int baixados = 0, semPessoa = 0, semCadastro = 0;
        double soma = 0.0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(NsGestorPessoas.sqlContasAbertas(NsGestorPessoas.TIPO_RECEBER));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber("
              + "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, "
              + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
              + "tipo, status, documento, n_documento, "
              + "lancamento, emissao, vencimento, parcela, "
              + "valor_original, valor_rec, data_rec, juros_rec, multa_rec, retencao_rec, "
              + "valor_arec, valor_desconto, agencia, conta, conciliado, "
              + "numero_cheque, numero_boleto, historico, obs) "
              + "VALUES (?," + ID_EMPRESA + "," + ID_USUARIO + "," + ID_COBRADOR + ","
              + ID_VENDEDOR + "," + ID_OPERADOR + ","
              + ID_PAGAMENTO_REC + "," + ID_PLANOCONTAS_REC + "," + ID_CONTAMOV_REC + ","
              + ID_CONVENIO + ","
              + "'FD','CA','00',?,"
              + "?,?,?,?,"
              + "?,0,NULL,0,0,0,"
              + "?,0,'','','',"
              + "'','',?,?)");

            while (rs.next()) {
                Integer idPessoa = toIntOrNull(rs.getString("ID_PESSOA"));
                if (idPessoa == null) { semPessoa++; ign++; continue; }

                // O balcao nao e' migrado, entao o titulo dele some junto (contrato, secao 5)
                // — e e' por aqui que ele some, por nao achar cadastro no destino.
                Integer idCliente = mapaCliente.get(idPessoa);
                if (idCliente == null) { semCadastro++; ign++; continue; }

                double valor = numBR(rs, "VALOR");
                double saldo = NsGestorUtil.clamp(valor - numBR(rs, "VALOR_PAGO"));
                if (saldo <= 0.0) { baixados++; ign++; continue; }

                Integer titulo  = toIntOrNull(rs.getString("ID_CONTAS_PARCELAS"));
                String documento = NsGestorUtil.txt(rs, "NUMERO_DOCUMENTO");
                String parcela   = parcela(NsGestorUtil.txt(rs, "NUMERO_PARCELA"),
                                           totalParcelas.get(titulo));
                Timestamp lancamento = rs.getTimestamp("DATA_LANCAMENTO");
                Date vencimento = rs.getDate("DATA_VENCIMENTO");

                try {
                    int i = 1;
                    pst.setInt(i++, idCliente.intValue());
                    pst.setString(i++, fit(documento, 15));
                    setData(pst, i++, lancamento == null ? null : new Date(lancamento.getTime()));
                    setHora(pst, i++, lancamento);
                    setData(pst, i++, vencimento);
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
                    guardarAmostraErro(ctx, "receber titulo=" + titulo + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo contas a receber: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] em aberto=" + ins
               + " soma=" + String.format(java.util.Locale.US, "%.2f", Double.valueOf(soma))
               + " | descartados: ja baixados por valor=" + baixados
               + " sem ID_PESSOA=" + semPessoa
               + " sem cliente no destino (balcao e inativos)=" + semCadastro);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** "3/10" quando dá para montar; "1/1" quando a origem não diz. */
    static String parcela(String numero, Integer total) {
        Integer n = toIntOrNull(numero);
        if (n == null || n.intValue() <= 0) return "1/1";
        int t = (total == null || total.intValue() < n.intValue()) ? n.intValue() : total.intValue();
        return n + "/" + t;
    }

    static void setData(PreparedStatement pst, int i, Date d) throws SQLException {
        if (d == null) pst.setNull(i, Types.DATE); else pst.setDate(i, d);
    }

    static void setHora(PreparedStatement pst, int i, Timestamp t) throws SQLException {
        if (t == null) pst.setNull(i, Types.TIMESTAMP); else pst.setTimestamp(i, t);
    }

    @SuppressWarnings("unchecked")
    static Map<Integer, Integer> mapaDeInteiros(MigracaoContext ctx, String chave) {
        Object o = ctx.get(chave);
        return o instanceof Map ? (Map<Integer, Integer>) o : new HashMap<Integer, Integer>();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber",
                   "rollback NsGestorReceberStep");
    }
}

package br.com.lcsistemas.syspdv.gigatron.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

/**
 * GIGATRON ({@code FATURAS_RECEBER_PARCELAS} ⋈ {@code FATURAS_RECEBER}) →
 * {@code lc_sistemas.receber}.
 *
 * <h3>O que esta origem chama de "em aberto"</h3>
 *
 * <p>Não há coluna de status nem de saldo: nem a fatura nem a parcela têm. O que marca a
 * baixa é a {@code DATA_RECEBIMENTO} da parcela, e as baixas ficam detalhadas em
 * {@code FATURAS_RECEBER_PARCELAS_BX} (20.307 linhas). Na base de referência são
 * <b>136 parcelas</b> com data nula, somando <b>R$ 131.321,40</b>, vencendo entre
 * 2020-10-11 e 2024-10-05.
 *
 * <p>Mesmo assim o step <b>confere o valor</b>, e não só a data: {@code VR_BAIXA} e
 * {@code VR_BAIXA_OUTRAS} são descontados do {@code VR_PARCELA} e só entra o que sobra
 * positivo. Nesta base isso não corta nada (nenhuma das 136 tem baixa lançada), mas é a
 * armadilha que já apareceu em outros sistemas — título pago sem a data registrada — e o
 * contrato é expresso: título já baixado vira cobrança inventada.
 *
 * <p><b>Não há contas a pagar.</b> As sete tabelas {@code FATURAS_PAGAR*} existem e estão
 * todas vazias, então este sistema não tem {@code PagarStep}.
 */
public class GigatronReceberStep extends StepBase {

    static final String TABELA      = "FATURAS_RECEBER_PARCELAS";
    static final String TABELA_FAT  = "FATURAS_RECEBER";

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<Integer, Integer> mapaCliente = mapaCliente(ctx);
        if (mapaCliente.isEmpty()) {
            LOG.warning("[" + getNome() + "] mapa de cliente vazio — nenhum titulo vai entrar");
        }
        Map<String, Integer> totalParcelas = carregarTotalDeParcelas(fb);

        int ins = 0, ign = 0, err = 0;
        int baixados = 0, semCliente = 0;
        double soma = 0.0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT r.COD_EMPRESA, r.TIPO_FATURA, r.COD_FATURA, r.COD_PARC, "
              + "r.VR_PARCELA, r.VR_BAIXA, r.VR_BAIXA_OUTRAS, r.DATA_VENCIMENTO, "
              + "f.DATA_EMISSAO, f.COD_CLIENTE, "
              + "CAST(r.OBS AS VARCHAR(80) CHARACTER SET OCTETS) AS OBS "
              + "FROM " + TABELA + " r "
              + "INNER JOIN " + TABELA_FAT + " f "
              + "ON f.COD_EMPRESA = r.COD_EMPRESA AND f.TIPO_FATURA = r.TIPO_FATURA "
              + "AND f.COD_FATURA = r.COD_FATURA "
              + "WHERE r.DATA_RECEBIMENTO IS NULL "
              + "ORDER BY r.COD_FATURA, r.COD_PARC");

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
              + "CURRENT_TIMESTAMP,?,?,?,"
              + "?,0,NULL,0,0,0,"
              + "?,0,'','','',"
              + "'','',?,?)");

            while (rs.next()) {
                Integer codCliente = toIntOrNull(rs.getString("COD_CLIENTE"));
                Integer idCliente  = codCliente == null ? null : mapaCliente.get(codCliente);
                if (idCliente == null) { semCliente++; ign++; continue; }

                double valor = numBR(rs, "VR_PARCELA");
                double saldo = GigatronUtil.clamp(
                    valor - numBR(rs, "VR_BAIXA") - numBR(rs, "VR_BAIXA_OUTRAS"));
                if (saldo <= 0.0) { baixados++; ign++; continue; }

                String fatura = GigatronUtil.txt(rs, "COD_FATURA");
                String parcela = parcela(
                    GigatronUtil.txt(rs, "COD_PARC"),
                    totalParcelas.get(chaveFatura(rs)));

                Date emissao    = rs.getDate("DATA_EMISSAO");
                Date vencimento = rs.getDate("DATA_VENCIMENTO");

                try {
                    int i = 1;
                    pst.setInt(i++, idCliente.intValue());
                    pst.setString(i++, fit(fatura, 20));
                    setData(pst, i++, emissao);
                    setData(pst, i++, vencimento);
                    pst.setString(i++, fit(parcela, 10));
                    pst.setDouble(i++, saldo);
                    pst.setDouble(i++, saldo);
                    pst.setString(i++, fit("MIGRACAO GIGATRON", 100));
                    pst.setString(i++, fit(octets(rs, "OBS"), 100));
                    pst.executeUpdate();
                    ins++;
                    soma += saldo;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] fatura=" + fatura + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber fatura=" + fatura + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo " + TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] em aberto=" + ins
               + " soma=" + String.format(java.util.Locale.US, "%.2f", Double.valueOf(soma))
               + " | descartados: ja baixados por valor=" + baixados
               + " sem cliente no destino=" + semCliente);

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** {@code (empresa, tipo, fatura)} → quantas parcelas a fatura tem. */
    private Map<String, Integer> carregarTotalDeParcelas(Connection fb) throws MigracaoException {
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT COD_EMPRESA, TIPO_FATURA, COD_FATURA, COUNT(*) AS QTD FROM " + TABELA
              + " GROUP BY COD_EMPRESA, TIPO_FATURA, COD_FATURA");
            while (rs.next()) {
                mapa.put(chaveFatura(rs), Integer.valueOf(rs.getInt("QTD")));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro contando parcelas de " + TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return mapa;
    }

    private static String chaveFatura(ResultSet rs) throws SQLException {
        return GigatronUtil.s(rs.getString("COD_EMPRESA")) + "\u0001"
             + GigatronUtil.s(rs.getString("TIPO_FATURA")) + "\u0001"
             + GigatronUtil.s(rs.getString("COD_FATURA"));
    }

    /** "2/3" quando dá para montar; "1/1" quando a origem não diz. */
    static String parcela(String codParc, Integer total) {
        Integer n = toIntOrNull(codParc);
        if (n == null || n.intValue() <= 0) return "1/1";
        int t = (total == null || total.intValue() < n.intValue()) ? n.intValue() : total.intValue();
        return n + "/" + t;
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> mapaCliente(MigracaoContext ctx) {
        Object o = ctx.get(GigatronClienteStep.MAPA);
        return o instanceof Map ? (Map<Integer, Integer>) o : new HashMap<Integer, Integer>();
    }

    private static void setData(PreparedStatement pst, int i, Date d) throws SQLException {
        if (d == null) pst.setNull(i, Types.DATE); else pst.setDate(i, d);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber",
                   "rollback GigatronReceberStep");
    }
}

package br.com.lcsistemas.syspdv.hardclub.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * HARDCLUB {@code pdvconv} em aberto → {@code lc_sistemas.receber}.
 *
 * <p><b>O {@code pdvconv} é por ITEM de venda, não por título.</b> Cada linha é um produto
 * vendido no convênio; o título é o documento ({@code NUMDOC}). Medido em 14/12/2026:
 * <ul>
 *   <li>{@code SITUACAO='A'} (aberto) em 397 linhas, 144 documentos; {@code 'B'} (baixado)
 *       em 70.881. {@code PER_PAGO} é 0 em toda A e 100 em toda B;</li>
 *   <li>o valor do título é a <b>soma do {@code VLR_LIQUIDO}</b> dos itens abertos
 *       (= QTD × PMC_VENDA em 397 de 397). Total: <b>R$ 7.386,72</b>;</li>
 *   <li>o {@code VLR_RECEBIDO} <b>não</b> serve: repete o total do documento em cada linha
 *       (doc 108192 tem 89,85 nas 5) e não é zero no aberto. Somá-lo infla o valor;</li>
 *   <li>6 documentos têm itens A e B juntos (pagamento parcial por item). Só os A entram,
 *       e nenhuma linha A tem baixa em {@code baixaconv} (0 parciais).</li>
 * </ul>
 *
 * <p>O devedor é o par {@code (COD_EMPRESA, COD_FUNC)}, que casa com o cliente em 49 de 49
 * pares. O {@code id_convenio} recebe o convênio da empresa, porque é dela que o fiado é
 * cobrado — o mesmo motivo que fez o HOS gravar 0 (lá o fiado era de balcão) faz este
 * gravar o convênio de verdade. Sem convênio cadastrado, 0.
 */
public class HardclubReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<String, Integer> mapaCliente =
            (Map<String, Integer>) ctx.get(HardclubClienteStep.CHAVE_MAPA);
        if (mapaCliente == null || mapaCliente.isEmpty()) {
            throw new MigracaoException(getNome(),
                "O mapa de clientes esta vazio — o ClienteStep tem de rodar antes.");
        }
        Map<String, Integer> mapaConvenio =
            (Map<String, Integer>) ctx.get(HardclubConvenioStep.CHAVE_MAPA);
        if (mapaConvenio == null) mapaConvenio = new HashMap<String, Integer>();
        String hoje = new java.text.SimpleDateFormat("dd/MM/yyyy").format(new java.util.Date());

        int ins = 0, semCliente = 0, err = 0;
        double total = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery("SELECT TRIM(NUMDOC) AS NUMDOC, TRIM(COD_EMPRESA) AS EMP, "
                + "TRIM(COD_FUNC) AS FUNC, TRIM(DATA_VENCIMENTO) AS VENC, "
                + "MIN(DATA_EMISSAO) AS EMISSAO, SUM(VLR_LIQUIDO) AS VALOR, COUNT(*) AS ITENS "
                + "FROM " + HcUtil.schema(ctx, or) + ".pdvconv WHERE SITUACAO = 'A' "
                + "GROUP BY TRIM(NUMDOC), TRIM(COD_EMPRESA), TRIM(COD_FUNC), TRIM(DATA_VENCIMENTO) "
                + "ORDER BY EMISSAO, NUMDOC");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, "
                + "id_cobrador, id_vendedor, id_operador, id_pagamento, id_planocontas, "
                + "id_contamovimento, id_convenio, tipo, status, documento, n_documento, "
                + "lancamento, emissao, vencimento, parcela, valor_original, valor_rec, "
                + "data_rec, juros_rec, multa_rec, retencao_rec, valor_arec, valor_desconto, "
                + "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_COBRADOR + ", "
                + ID_VENDEDOR + ", " + ID_OPERADOR + ", " + ID_PAGAMENTO_REC + ", "
                + ID_PLANOCONTAS_REC + ", " + ID_CONTAMOV_REC + ", ?, "
                + "'FD', 'CA', '00', ?,?,?,?, '1/1', ?, 0.000, NULL, 0.000, 0.000, 0.000, "
                + "0.000, 0.000, '', '', '', '', '', ?, ?)");

            while (rs.next()) {
                String numdoc = HcUtil.txt(rs.getString("NUMDOC"));
                String emp = HcUtil.txt(rs.getString("EMP"));
                String func = HcUtil.txt(rs.getString("FUNC"));
                Integer idCliente = mapaCliente.get(HardclubClienteStep.chave(emp, func));
                if (idCliente == null) {
                    guardarAmostraErro(ctx, "receber sem cliente (empresa=" + emp + ", func="
                        + func + ", doc=" + numdoc + ")");
                    semCliente++; continue;
                }
                String emissao = HcUtil.data(rs.getString("EMISSAO"));
                String venc = HcUtil.data(rs.getString("VENC"));
                if (venc == null) venc = emissao;
                double valor = numBR(rs, "VALOR");
                Integer idConvenio = mapaConvenio.get(emp);
                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setInt(2, idConvenio == null ? 0 : idConvenio.intValue());
                    pst.setString(3, fit(numdoc, 15));
                    pst.setString(4, emissao);
                    pst.setString(5, emissao == null ? null : emissao + " 00:00:00");
                    pst.setString(6, venc);
                    pst.setDouble(7, valor);
                    pst.setString(8, "Migracao HARDCLUB: " + hoje);
                    pst.setString(9, "NUMDOC: " + numdoc + " | CONV " + emp + " MAT " + func
                        + " | ITENS: " + rs.getInt("ITENS"));
                    pst.executeUpdate();
                    ins++;
                    total += valor;
                } catch (SQLException e) {
                    guardarAmostraErro(ctx, "receber doc=" + numdoc + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo pdvconv: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[HardclubReceberStep] " + ins + " titulos em aberto, total "
            + String.format("%.2f", total) + " (" + semCliente + " sem cliente).");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, semCliente);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

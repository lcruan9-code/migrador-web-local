package br.com.lcsistemas.syspdv.acmil.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * ACMIL ({@code TB_MOVRECEBER}) &rarr; {@code lc_sistemas.receber} (títulos EM ABERTO).
 *
 * <p><b>A TB_MOVRECEBER é um extrato, não uma tabela de títulos.</b> Cada linha é um movimento:
 * {@code DEBCRE='D'} é o que o cliente deve, {@code DEBCRE='C'} é o que ele pagou, e o
 * {@code SALDO} é o que sobrou daquele débito. Em aberto, portanto, é
 * <b>{@code DEBCRE='D' AND SALDO > 0}</b>, fora os cancelados ({@code CANCELADO='N'}) e os
 * apagados ({@code COALESCE(EXCLUIDO,'') &lt;&gt; '*'}, o soft-delete do ACMIL). No banco de
 * referência (out/2026) são 54 linhas, R$ 53.515,00 — todas com {@code DEBCRE='D'} e
 * {@code MOVIMENT='S'}, e nenhuma com pagamento parcial ({@code VALOR = SALDO} nas 54).
 *
 * <p><b>Não use ESPECIE como filtro.</b> O script manual traz
 * {@code where especie = 'PD'}, que aqui pega 4 das 54 linhas (R$ 1.535,00 de R$ 53.515,00). A
 * coluna é texto livre digitado pelo operador — neste banco vem '1' (28x), 'NF' (17x), 'PD'
 * (4x), '12', '16', '08' e 'LM' para linhas que são todas da mesma natureza
 * ({@code CODORIG='2'}, com vencimento e parcela). O 'PD' é sobra de script de outro cliente.
 *
 * <p>O cliente vem do mapa que o {@link AcmilClienteStep} deixa (COD &rarr; cliente.id). Como
 * aquele step <b>pula o CONSUMIDOR FINAL</b> (padrão do LC), os títulos do balcão não têm para
 * onde ir e são ignorados — no banco de referência, 2 títulos de R$ 95,00.
 *
 * <p>{@code DTLANCA} vem nula nas 54 linhas; o lançamento sai do {@code DATA} (timestamp),
 * como no script.
 */
public class AcmilReceberStep extends StepBase {

    /** SCRIPT: {@code where especie = 'PD'} — ver o javadoc da classe. */
    static final String SQL_EM_ABERTO =
        "COALESCE(EXCLUIDO,'') <> '*' AND CANCELADO = 'N' AND DEBCRE = 'D' AND SALDO > 0";

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(AcmilClienteStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaCli = o instanceof Map ? (Map<Integer, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.warning("[AcmilReceberStep] mapa de clientes vazio — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        Map<Integer, Integer> parcelas = carregarParcelas(fb);
        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            // OCTETS no texto: dado legado do ACMIL estoura a transliteração (ISC 335544565).
            rs = st.executeQuery(
                "SELECT COD, CODCLI, NUMPARC, NUMAGRUP, SALDO, DATA, DTVENC, "
                + "CAST(NUMDOC AS VARCHAR(10) CHARACTER SET OCTETS) AS NUMDOC, "
                + "CAST(DESCRICAO AS VARCHAR(40) CHARACTER SET OCTETS) AS DESCRICAO "
                + "FROM TB_MOVRECEBER WHERE " + SQL_EM_ABERTO);

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, "
                + "id_vendedor, id_operador, id_pagamento, id_planocontas, id_contamovimento, "
                + "id_convenio, tipo, status, documento, n_documento, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor_rec, data_rec, juros_rec, "
                + "multa_rec, retencao_rec, valor_arec, valor_desconto, agencia, conta, "
                + "conciliado, numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_COBRADOR + ", "
                + ID_VENDEDOR + ", " + ID_OPERADOR + ", " + ID_PAGAMENTO_REC + ", "
                + ID_PLANOCONTAS_REC + ", " + ID_CONTAMOV_REC + ", 1, 'FD', 'CA', '00', "
                + "?,?,?,?,?,?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, 0.000, "
                + "'', '', '', '', '', ?, ?)");

            while (rs.next()) {
                int cod = rs.getInt("COD");
                int codCli = rs.getInt("CODCLI");
                Integer idCliente = mapaCli.get(Integer.valueOf(codCli));
                if (idCliente == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (CODCLI=" + codCli
                        + ", titulo COD=" + cod + ") — provavelmente CONSUMIDOR FINAL");
                    ign++; continue;
                }

                String numdoc = octets(rs, "NUMDOC");
                String lancamento = dataDe(rs, "DATA", hoje);
                String vencimento = dataDe(rs, "DTVENC", lancamento);

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(numdoc, 15));
                    pst.setString(3, lancamento);
                    pst.setString(4, lancamento + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(parcela(parcelas, getIntObj(rs, "NUMAGRUP"),
                                                 rs.getInt("NUMPARC")), 6));
                    pst.setDouble(7, numBR(rs, "SALDO"));
                    pst.setString(8, octets(rs, "DESCRICAO"));
                    pst.setString(9, "MIGRACAO ACMIL: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[AcmilReceberStep] COD=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber COD=" + cod + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TB_MOVRECEBER: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Quantas parcelas tem cada venda — contando também as já quitadas, senão a última parcela
     * em aberto de uma venda em 3x apareceria como "3/1".
     *
     * <p>A chave é o {@code NUMAGRUP}, não o {@code NUMDOC}: o número do documento se repete
     * para o mesmo cliente (o CODCLI 60 deste banco tem duas vendas com NUMDOC '0000000001',
     * uma em 2x já quitada e uma à vista em aberto) e agrupar por ele faria a venda à vista
     * sair como "1/2". As 54 linhas em aberto têm NUMAGRUP preenchido.
     *
     * @return NUMAGRUP &rarr; maior NUMPARC da venda
     */
    private Map<Integer, Integer> carregarParcelas(Connection fb) throws MigracaoException {
        Map<Integer, Integer> m = new HashMap<>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT NUMAGRUP, MAX(NUMPARC) AS PARCELAS FROM TB_MOVRECEBER "
                + "WHERE COALESCE(EXCLUIDO,'') <> '*' AND CANCELADO = 'N' AND DEBCRE = 'D' "
                + "AND NUMAGRUP IS NOT NULL GROUP BY NUMAGRUP");
            while (rs.next()) {
                m.put(Integer.valueOf(rs.getInt("NUMAGRUP")), Integer.valueOf(rs.getInt("PARCELAS")));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro contando parcelas: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
        return m;
    }

    /** {@code n/total}; cai para {@code n/n} quando a venda não está no mapa. */
    static String parcela(Map<Integer, Integer> parcelas, Integer numAgrup, int numParc) {
        int n = numParc > 0 ? numParc : 1;
        Integer total = (parcelas == null || numAgrup == null) ? null : parcelas.get(numAgrup);
        int t = total != null && total.intValue() >= n ? total.intValue() : n;
        return n + "/" + t;
    }

    private static Integer getIntObj(ResultSet rs, String col) {
        try { int v = rs.getInt(col); return rs.wasNull() ? null : Integer.valueOf(v); }
        catch (SQLException e) { return null; }
    }

    /** Data da origem como {@code yyyy-MM-dd}; {@code padrao} quando vier nula. */
    private static String dataDe(ResultSet rs, String col, String padrao) {
        try {
            Date d = rs.getDate(col);
            return d != null ? d.toString() : padrao;
        } catch (SQLException e) {
            return padrao;
        }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

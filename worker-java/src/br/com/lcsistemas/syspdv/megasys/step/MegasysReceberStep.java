package br.com.lcsistemas.syspdv.megasys.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.Map;

/**
 * MEGASYS ({@code CONTAS_RECEBER} &#8904; {@code CONTAS_RECEBER_DADOS}) &rarr;
 * {@code lc_sistemas.receber} — <b>só os títulos em aberto</b>.
 *
 * <p>O título mora na {@code CONTAS_RECEBER} (cliente, emissão, forma de pagamento) e cada
 * parcela na {@code CONTAS_RECEBER_DADOS}, ligadas por {@code CRD_CODIGO = REC_CODIGO}. No LC
 * cada <b>parcela</b> vira uma linha de {@code receber}.
 *
 * <p><b>Em aberto é {@code CRD_SALDO &gt; 0} — não é o status.</b> Medido em 24/11/2026 na base
 * DROGA MELO (28.901 parcelas): {@code CRD_STATUS} é 'V' em 17.433, 'A' em 10.630 e NULL em 838,
 * <b>sem relação com o saldo</b> (entre as 710 com saldo positivo há 651 'V', 48 'A' e 4 NULL), e
 * {@code CRD_S} é 'A' nas 28.901, então também não é marca de exclusão. A data de pagamento
 * também não serve: <b>60</b> parcelas têm {@code CRD_DATA_PGTO} preenchida E saldo maior que
 * zero — são os pagamentos parciais.
 *
 * <p><b>Migra o SALDO, não o valor original.</b> Nessas 60 o cliente já pagou parte; cobrar o
 * {@code CRD_VALOR} de novo seria cobrar o que já entrou. Na base de referência a diferença é
 * exatamente o "Total Pago" do relatório do cliente: 17.228,29 &minus; 15.835,44 = 1.392,85.
 *
 * <p><b>Juros não migram.</b> O {@code CRD_JUROS} gravado soma R$ 541,40 nas 703 parcelas,
 * enquanto o relatório do MEGASYS mostra R$ 125.507,21 — ou seja, o juro é <b>calculado pela
 * tela</b> sobre títulos de 2011 a 2026, não está no banco. Quem recalcula no destino é o LC.
 *
 * <p><b>Só crediário.</b> O filtro {@code REC_FORMA_PGTO IN (2, 3)} ("0+1 CREDIARIO" e
 * "1+1 CREDIARIO") é o que reproduz o relatório oficial do cliente: 703 parcelas, 177 clientes e
 * R$ 15.835,44. Sem ele são 710 parcelas e R$ 16.013,24 — as 7 a mais são CARTAO CREDITO (4,
 * R$ 141,07) e CARTAO DEBITO (3, R$ 36,73). Essas ficam de fora <b>por mérito, não só para bater
 * o relatório</b>: o cliente pagou no cartão, quem deve o dinheiro é a operadora, e o
 * {@code receber} do LC é dívida de cliente — migrá-las criaria cobrança contra quem já pagou.
 * As contagens 693 e 10 do rodapé do relatório batem uma a uma com as formas 2 e 3.
 *
 * <p>O {@code documento} vai '00' porque no LC esse campo guarda o {@code venda.id} e <b>só</b>
 * quando {@code tipo = 'FV'}; aqui o título entra como 'FD' (lançamento manual) e o número de
 * origem fica no {@code n_documento}, que é por onde o operador reencontra o título no MEGASYS.
 */
public class MegasysReceberStep extends StepBase {

    /** As formas de pagamento do crediário no MEGASYS — ver o javadoc da classe. */
    private static final String FORMAS_CREDIARIO = "2, 3";

    @Override public String getNome() { return "ReceberStep"; }

    /**
     * As parcelas que o LC vai cobrar. Fica em método próprio para o teste travar o filtro — é o
     * SQL que decide quanto dinheiro o cliente vai ver na tela, e ele já foi conferido contra o
     * relatório oficial do MEGASYS (703 parcelas, 177 clientes, R$ 15.835,44).
     */
    static String sqlParcelasEmAberto() {
        return "SELECT c.REC_CODIGO, c.REC_CLIENTE, c.REC_EMISSAO, c.REC_OBS, "
             + "c.REC_QTDE_PARCELAS, c.REC_FORMA_PGTO, d.CRD_PARCELA, d.CRD_VALOR, "
             + "d.CRD_SALDO, d.CRD_VENCIMENTO, d.CRD_DATA_PGTO "
             + "FROM CONTAS_RECEBER_DADOS d "
             + "INNER JOIN CONTAS_RECEBER c ON c.REC_CODIGO = d.CRD_CODIGO "
             + "WHERE d.CRD_SALDO > 0 AND c.REC_FORMA_PGTO IN (" + FORMAS_CREDIARIO + ")";
    }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(MegasysUtil.MAPA_CLIENTE);
        Map<String, Integer> mapaCli = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.warning("[MegasysReceberStep] mapa de clientes vazio — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        int ins = 0, ign = 0, err = 0, parciais = 0;
        double soma = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        String stamp = new Timestamp(System.currentTimeMillis()).toString();
        String hoje = new java.sql.Date(System.currentTimeMillis()).toString();
        try {
            st = fb.createStatement();
            rs = st.executeQuery(sqlParcelasEmAberto());

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, "
                + "id_vendedor, id_operador, id_pagamento, id_planocontas, id_contamovimento, "
                + "id_convenio, tipo, status, documento, n_documento, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor_rec, data_rec, juros_rec, "
                + "multa_rec, retencao_rec, valor_arec, valor_desconto, agencia, conta, "
                + "conciliado, numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?," + ID_EMPRESA + "," + ID_USUARIO + "," + ID_COBRADOR + ","
                + ID_VENDEDOR + "," + ID_OPERADOR + ", " + ID_PAGAMENTO_REC + ","
                + ID_PLANOCONTAS_REC + "," + ID_CONTAMOV_REC + "," + ID_CONVENIO
                + ", 'FD','CA','00',?, ?,?,?,?, ?,0.000,NULL,0.000,0.000,0.000, 0.000,0.000,"
                + "'','','','', '',?,?)");

            while (rs.next()) {
                String codCliente = MegasysUtil.txt(rs, "REC_CLIENTE");
                Integer idCli = mapaCli.get(codCliente);
                if (idCli == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (REC_CLIENTE="
                        + codCliente + ", titulo " + MegasysUtil.txt(rs, "REC_CODIGO") + ")");
                    ign++; continue;
                }

                double saldo = MegasysUtil.clamp(rs.getDouble("CRD_SALDO"));
                if (saldo <= 0) { ign++; continue; }   // cinto de seguranca: o WHERE ja' filtra
                double valor = MegasysUtil.clamp(rs.getDouble("CRD_VALOR"));
                if (saldo < valor) parciais++;

                String titulo = MegasysUtil.txt(rs, "REC_CODIGO");
                String parcela = MegasysUtil.txt(rs, "CRD_PARCELA");
                String qtde = MegasysUtil.txt(rs, "REC_QTDE_PARCELAS");
                String emissao = MegasysUtil.data(rs, "REC_EMISSAO");
                String vencimento = MegasysUtil.data(rs, "CRD_VENCIMENTO");
                if (emissao == null) emissao = vencimento != null ? vencimento : hoje;

                String obs = "MEGASYS titulo " + titulo + " parc " + parcela
                    + (saldo < valor ? " | PAGO PARCIAL: valor " + valor + " saldo " + saldo : "")
                    + " | " + MegasysUtil.txt(rs, "REC_OBS");

                try {
                    pst.setInt(1, idCli.intValue());
                    pst.setString(2, fit(titulo, 15));                      // n_documento
                    pst.setString(3, emissao);                              // lancamento
                    pst.setString(4, emissao + " 00:00:00");                // emissao
                    if (vencimento != null) pst.setString(5, vencimento);
                    else pst.setNull(5, Types.DATE);
                    pst.setString(6, fit((parcela.isEmpty() ? "1" : parcela)
                                         + (qtde.isEmpty() ? "" : "/" + qtde), 6));
                    pst.setDouble(7, saldo);                                // valor_original
                    pst.setString(8, "Migracao MEGASYS: " + stamp);         // historico
                    pst.setString(9, obs);
                    pst.executeUpdate();
                    ins++;
                    soma += saldo;
                } catch (SQLException e) {
                    LOG.warning("[MegasysReceberStep] titulo=" + titulo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber titulo=" + titulo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CONTAS_RECEBER: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // O numero que o operador confere contra o relatorio do proprio MEGASYS. Na base de
        // referencia: 703 parcelas, 60 parciais, R$ 15.835,44.
        LOG.info("[MegasysReceberStep] " + ins + " parcela(s) em aberto, " + parciais
            + " paga(s) em parte, soma R$ " + Math.round(soma * 100) / 100.0
            + " (ignoradas " + ign + ", erros " + err + ").");

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

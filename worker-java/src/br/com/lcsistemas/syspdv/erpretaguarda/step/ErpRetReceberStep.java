package br.com.lcsistemas.syspdv.erpretaguarda.step;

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
 * ERP RETAGUARDA ({@code CRECEBER}) &rarr; {@code lc_sistemas.receber} — só os títulos em aberto.
 *
 * <p><b>Nenhum dos dois scripts do setor cobre o financeiro</b>, e o catálogo marcava receber como
 * "faltando". Mas a tabela existe e tem dado: 3.374 títulos na base de referência, medidos em
 * 24/11/2026.
 *
 * <p><b>Em aberto é {@code VL_RESTANTE &gt; 0}</b> — a origem tem uma coluna de saldo de verdade,
 * separada do valor. Três medições independentes concordam com ela e é por isso que o filtro é
 * esse:
 *
 * <ul>
 *   <li>{@code SITUACAO = 'T'} (2.803 títulos) tem {@code VL_RESTANTE} zerado em todos;</li>
 *   <li>{@code SITUACAO} 'A' (306) + 'P' (265) somam exatamente os R$ 57.637,11 de
 *       {@code VL_RESTANTE} — e os 'A' são justamente os que não têm nenhuma linha em
 *       {@code CRRECEBIMENTO};</li>
 *   <li>a soma de {@code CRRECEBIMENTO.VALOR_RECEBIDO} (R$ 498.577,72) bate <b>exatamente</b> com
 *       a de {@code CRECEBER.VRECEBIDO}, e nenhum título diverge.</li>
 * </ul>
 *
 * <p>Pelo saldo são <b>570</b> títulos e <b>R$ 57.637,11</b>; por {@code SITUACAO IN ('A','P')}
 * seriam 571, porque um título está marcado como aberto com saldo zero. Fica o saldo: é ele que
 * diz quanto o cliente deve.
 *
 * <p><b>Não migra o {@code VALOR}</b>, que é o valor cheio do título: 265 títulos 'P' estão pagos
 * em parte, e cobrar o valor original neles seria cobrar de novo o que já entrou.
 *
 * <p><b>Juros e desconto não migram.</b> As colunas existem ({@code JUROS}, {@code DESCONTO}), mas
 * são do histórico de recebimento; no título que vai para o LC nada foi recebido ainda — o bloco
 * da baixa vai zerado e só {@code data_rec} fica NULL (contrato §5).
 *
 * <p><b>LIMITAÇÃO REGISTRADA:</b> esta entrega <b>não veio com relatório do cliente</b>. O filtro
 * está sustentado pelas três medições acima, que são do próprio banco, mas <b>não foi conferido
 * contra um relatório que o ERP RETAGUARDA tenha gerado</b>. Antes de entregar a migração de um
 * cliente, confira os números que o step loga contra o relatório de crediário dele.
 *
 * <p>O {@code documento} vai '00' porque no LC esse campo guarda o {@code venda.id} e só quando
 * {@code tipo = 'FV'}; aqui entra como 'FD' e o número de origem fica no {@code n_documento}.
 */
public class ErpRetReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    /** Fica em método próprio para o teste travar o filtro — é ele que decide o dinheiro. */
    static String sqlTitulosEmAberto() {
        return "SELECT CODIGO, DATA, FKCLIENTE, DOC, VALOR, DTVENCIMENTO, HISTORICO, "
             + "VRECEBIDO, VL_RESTANTE, SITUACAO, TIPO, FK_VENDA, OBS "
             + "FROM CRECEBER WHERE VL_RESTANTE > 0";
    }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(ErpRetUtil.MAPA_CLIENTE);
        Map<String, Integer> mapaCli = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.warning("[ErpRetReceberStep] mapa de clientes vazio — receber fica vazio.");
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
            rs = st.executeQuery(sqlTitulosEmAberto());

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
                + ", 'FD','CA','00',?, ?,?,?,'1/1', ?,0.000,NULL,0.000,0.000,0.000, 0.000,0.000,"
                + "'','','','', '',?,?)");

            while (rs.next()) {
                String codCliente = ErpRetUtil.txt(rs, "FKCLIENTE");
                Integer idCli = mapaCli.get(codCliente);
                if (idCli == null) {
                    // o CONSUMIDOR FINAL (codigo 1) nao e' migrado e cai aqui de proposito;
                    // na base de referencia os 55 titulos dele estao todos quitados
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (FKCLIENTE="
                        + codCliente + ", titulo " + ErpRetUtil.txt(rs, "CODIGO") + ")");
                    ign++; continue;
                }

                double saldo = ErpRetUtil.clamp(rs.getDouble("VL_RESTANTE"));
                if (saldo <= 0) { ign++; continue; }   // cinto de seguranca: o WHERE ja' filtra
                double valor = ErpRetUtil.clamp(rs.getDouble("VALOR"));
                if (saldo < valor) parciais++;

                String titulo = ErpRetUtil.txt(rs, "CODIGO");
                String emissao = ErpRetUtil.data(rs, "DATA");
                String vencimento = ErpRetUtil.data(rs, "DTVENCIMENTO");
                if (emissao == null) emissao = vencimento != null ? vencimento : hoje;

                String obs = "ERP RETAGUARDA titulo " + titulo
                    + " | DOC " + ErpRetUtil.txt(rs, "DOC")
                    + " | SIT " + ErpRetUtil.txt(rs, "SITUACAO")
                    + "/" + ErpRetUtil.txt(rs, "TIPO")
                    + " | VENDA " + ErpRetUtil.txt(rs, "FK_VENDA")
                    + (saldo < valor ? " | PAGO PARCIAL: valor " + valor + " saldo " + saldo : "")
                    + " | " + ErpRetUtil.txt(rs, "HISTORICO")
                    + " " + ErpRetUtil.txt(rs, "OBS");

                try {
                    pst.setInt(1, idCli.intValue());
                    pst.setString(2, fit(titulo, 15));                      // n_documento
                    pst.setString(3, emissao);                              // lancamento
                    pst.setString(4, emissao + " 00:00:00");                // emissao
                    if (vencimento != null) pst.setString(5, vencimento);
                    else pst.setNull(5, Types.DATE);
                    pst.setDouble(6, saldo);                                // valor_original
                    pst.setString(7, "Migracao ERP RETAGUARDA: " + stamp);  // historico
                    pst.setString(8, obs);
                    pst.executeUpdate();
                    ins++;
                    soma += saldo;
                } catch (SQLException e) {
                    LOG.warning("[ErpRetReceberStep] titulo=" + titulo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber titulo=" + titulo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CRECEBER: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // Os numeros para conferir contra o relatorio de crediario do cliente — ver a LIMITACAO no
        // javadoc. Na base de referencia: 570 titulos, 265 parciais, R$ 57.637,11.
        LOG.info("[ErpRetReceberStep] " + ins + " titulo(s) em aberto, " + parciais
            + " pago(s) em parte, soma R$ " + Math.round(soma * 100) / 100.0
            + " (ignorados " + ign + ", erros " + err + ").");

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

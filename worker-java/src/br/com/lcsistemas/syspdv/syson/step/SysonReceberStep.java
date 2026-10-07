package br.com.lcsistemas.syspdv.syson.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;
import java.util.Map;

/**
 * SYSON ({@code venda} ⋈ {@code aprazo}) &rarr; {@code lc_sistemas.receber}.
 *
 * <p>Não existe tabela de títulos: o fiado do SYSON é a <b>venda a prazo que ainda tem saldo</b>.
 * O filtro é o do script — {@code FormaPagamento = 'A PRAZO'}, {@code status} ABERTA ou VENCIDA,
 * venda sem vencimento preenchido, e do lado do {@code aprazo} {@code restante > 0}, sem cartão
 * (cartão não é fiado) e {@code TipoPagamento = 'APRAZO'}. Na primeira base de referência isso
 * deu <b>646 títulos, R$ 83.972,51, de 327 clientes</b>.
 *
 * <p><b>Vazio não é nulo.</b> O script escreve {@code TipoCartao IS NULL} e {@code vencimento
 * IS NULL}, mas o SYSON grava essas colunas ora como {@code NULL}, ora como <b>string vazia</b>,
 * conforme a versão que gravou a venda. Num segundo cliente (out/2026) o {@code TipoCartao} veio
 * {@code ''} em 1.373 das 1.385 linhas do {@code aprazo}: o {@code IS NULL} puro derrubava
 * <b>326 dos 331</b> títulos em aberto — R$ 11.403,84 sumiam sem erro nenhum, e a migração
 * voltava "concluída" com 5 títulos. Por isso as duas comparações passam por
 * {@code TRIM(IFNULL(x,'')) = ''}. Cartão de verdade não é afetado: os valores reais
 * ({@code CREDITO}, {@code DEBITO}, {@code OUTROS}) só aparecem com {@code TipoPagamento}
 * {@code CARTÃO} ou {@code PIX}, nunca {@code APRAZO}.
 *
 * <p>O {@code ForaDeUso} é conferido em Java, não no SQL: o valor gravado é {@code 'NÃO'} e o
 * dump chega ora em latin1 ora em utf8 — comparar o acento dentro do banco já deixou registro
 * de fora em outros sistemas.
 *
 * <p><b>Vencimento = data da venda + {@code PrazoDias}.</b> O script copiava a data da venda
 * para o vencimento, o que faz todo o fiado nascer vencido; o prazo está gravado na origem
 * (30, 31, 8, 5 dias… na base de referência) e é ele que diz quando a parcela cai.
 *
 * <p><b>Uma linha por venda</b>, parcela {@code 1/1}, com o saldo devedor. A origem parcela em
 * até 4 vezes ({@code Nparcela}), mas não guarda a data de cada parcela — {@code jsonParcelas}
 * vem nulo — e o que sobra a receber é um número só. O número de parcelas vai para a observação.
 *
 * <p>{@code documento = '00'}: o campo guarda o id da venda no LC, e venda não é migrada.
 */
public class SysonReceberStep extends StepBase {

    /** Venda ainda sem vencimento fechado — vazio e nulo querem dizer a mesma coisa aqui. */
    private static final String VAZIO_OU_NULO_VENCIMENTO = "TRIM(IFNULL(v.vencimento,'')) = ''";
    /** Sem cartão: cartão não é fiado. Idem — a coluna vem vazia num cliente e nula noutro. */
    private static final String VAZIO_OU_NULO_CARTAO     = "TRIM(IFNULL(a.TipoCartao,'')) = ''";

    /** O fiado em aberto da origem. Fora do método para o teste poder conferir o filtro. */
    static final String SQL_FIADO_EM_ABERTO =
          "SELECT v.id, v.idcliente, v.data_venda, v.FormaPagamento, v.status, "
        + "a.restante, a.PrazoDias, a.Nparcela, a.dataVenda, a.ForaDeUso "
        + "FROM venda v INNER JOIN aprazo a ON a.id_venda = v.id "
        + "WHERE v.FormaPagamento = 'A PRAZO' AND v.status IN ('ABERTA','VENCIDA') "
        + "AND " + VAZIO_OU_NULO_VENCIMENTO + " AND a.restante > 0 "
        + "AND " + VAZIO_OU_NULO_CARTAO + " AND a.TipoPagamento = 'APRAZO'";

    /** SCRIPT: plano de contas 28 (não a constante 29 do LC). */
    private static final int ID_PLANOCONTAS_SYSON = 28;

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Object o = ctx.get(SysonClienteStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaCli = o instanceof Map ? (Map<Integer, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.warning("[SysonReceberStep] mapa de clientes ausente — receber vazio.");
            exec(my, "DELETE FROM lc_sistemas.receber");
            contarInseridos(ctx, 0);
            return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(SQL_FIADO_EM_ABERTO);

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_empresa, id_cliente, id_usuario, id_cobrador, "
                + "id_vendedor, id_operador, id_pagamento, id_planocontas, id_contamovimento, "
                + "id_convenio, tipo, status, documento, n_documento, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor_rec, data_rec, juros_rec, multa_rec, "
                + "retencao_rec, valor_arec, valor_desconto, agencia, conta, conciliado, "
                + "numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (" + ID_EMPRESA + ",?," + ID_USUARIO + "," + ID_COBRADOR + ","
                + ID_VENDEDOR + "," + ID_OPERADOR + ", " + ID_PAGAMENTO_REC + ","
                + ID_PLANOCONTAS_SYSON + "," + ID_CONTAMOV_REC + ",0, 'FD','CA','00','', "
                + "?,?,?,'1/1', ?,0.000,NULL,0.000,0.000,0.000, 0.000,0.000,'','','','', '',?,?)");

            String hoje = SysonUtil.hoje();

            while (rs.next()) {
                if (!SysonUtil.ativo(rs.getString("ForaDeUso"))) { ign++; continue; }

                Integer idOrigem = toIntOrNull(SysonUtil.txt(rs.getString("idcliente")));
                Integer idCli = idOrigem == null ? null : mapaCli.get(idOrigem);
                if (idCli == null) { ign++; continue; }

                String venda = SysonUtil.txt(rs.getString("id"));
                String dataVenda = SysonUtil.data(rs.getString("data_venda"));
                if (dataVenda == null) dataVenda = SysonUtil.data(rs.getString("dataVenda"));
                if (dataVenda == null) dataVenda = hoje;

                int prazo = (int) numBR(rs, "PrazoDias");
                String vencimento = SysonUtil.maisDias(dataVenda, prazo);
                double saldo = numBR(rs, "restante");
                int parcelas = (int) numBR(rs, "Nparcela");

                String obs = "VENDA: " + venda
                    + "\nSALDO RS: " + String.format(Locale.US, "%.2f", Double.valueOf(saldo))
                    + "\nPARCELAS NA ORIGEM: " + parcelas
                    + "\nPRAZO (DIAS): " + prazo
                    + "\nCLIENTE SYSON: " + SysonUtil.txt(rs.getString("idcliente"));

                try {
                    pst.setInt(1, idCli.intValue());
                    pst.setString(2, dataVenda);                            // lancamento
                    pst.setString(3, dataVenda + " " + SysonUtil.horaAgora());   // emissao
                    pst.setString(4, vencimento);
                    pst.setDouble(5, saldo);
                    pst.setString(6, "MIGRACAO SYSON PDV: " + hoje);        // historico
                    pst.setString(7, obs);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SysonReceberStep] venda=" + venda + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber venda=" + venda + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo venda/aprazo: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

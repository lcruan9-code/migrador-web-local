package br.com.lcsistemas.syspdv.siscomsql.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.siscomsql.SiscomSqlUtil;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Map;

/**
 * SISCOM SQL Server ({@code REC003}) &rarr; {@code lc_sistemas.receber}.
 *
 * <p><b>LIMITAÇÃO REGISTRADA:</b> na base do cliente medida em 19/11/2026 a tabela
 * {@code REC003} veio <b>VAZIA</b> (0 linhas), então este step <b>nunca rodou contra dado
 * real</b>. O mapeamento foi escrito pelas colunas do catálogo. Quando aparecer uma base com
 * título, conferir o total migrado contra o relatório do sistema antes de entregar — e só
 * então tirar este aviso.
 *
 * <p>O que define "em aberto" aqui é o <b>saldo</b>, não a flag: {@code SALDO} é a coluna que
 * o sistema mantém, e {@code BAIXADO} é só o carimbo. Quando o saldo não vier, cai em
 * {@code VALOR - VALOR_PAGO}; se mesmo assim der zero ou menos, o título não entra — migrar
 * título já pago é cobrar o cliente duas vezes.
 */
public class SiscomSqlReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaCli =
            (Map<Integer, Integer>) ctx.get(SiscomSqlUtil.MAPA_CLIENTE);
        if (mapaCli == null) {
            throw new MigracaoException(getNome(),
                "O mapa de clientes não chegou — rode o ClienteStep antes do ReceberStep.");
        }

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        int ins = 0, ign = 0, err = 0;
        double soma = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, "
                + "id_vendedor, id_operador, id_pagamento, id_planocontas, id_contamovimento, "
                + "id_convenio, tipo, status, documento, n_documento, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor_rec, data_rec, juros_rec, multa_rec, "
                + "retencao_rec, valor_arec, valor_desconto, agencia, conta, conciliado, "
                + "numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?,1,1,1,1,1,6,29,1,1,'FD','CA','00',?,?,?,?,'1/1',?,"
                + "        0.000,NULL,0.000,0.000,0.000,0.000,0.000,'','','','','',?,'')");

            String hoje = new Date(System.currentTimeMillis()).toString();

            for (Map<String, Object> r : SiscomSqlUtil.banco(ctx).ler(SiscomSqlUtil.T_RECEBER)) {
                int codCli = SiscomSqlUtil.inteiro(r, "CLIENTE");
                Integer idCli = mapaCli.get(Integer.valueOf(codCli));
                if (idCli == null) { ign++; continue; }   // inclui o balcão, que não é migrado

                double saldo = SiscomSqlUtil.num(r, "SALDO");
                if (saldo <= 0) {
                    saldo = SiscomSqlUtil.num(r, "VALOR") - SiscomSqlUtil.num(r, "VALOR_PAGO");
                }
                if (saldo <= 0) { ign++; continue; }

                String emissao = SiscomSqlUtil.data(r, "EMISSAO");
                if (emissao.isEmpty()) emissao = hoje;
                String vencto = SiscomSqlUtil.data(r, "VENCTO");

                try {
                    pst.setInt(1, idCli.intValue());
                    pst.setString(2, fit(SiscomSqlUtil.txt(r, "DP"), 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    if (vencto.isEmpty()) pst.setNull(5, Types.DATE);
                    else pst.setDate(5, Date.valueOf(vencto));
                    pst.setDouble(6, saldo);
                    pst.setString(7, "MIGRACAO SISCOM SQL: " + hoje);
                    pst.executeUpdate();
                    ins++; soma += saldo;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] cliente=" + codCli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber cliente=" + codCli + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando receber: " + e.getMessage(), e);
        } finally { close(pst); }

        if (ins == 0) {
            LOG.info("[" + getNome() + "] nenhum titulo a receber em aberto na origem"
                + " (na base de 19/11/2026 a tabela REC003 veio vazia).");
        } else {
            LOG.info(String.format("[%s] %d titulo(s), somando R$ %.2f.", getNome(), ins, soma));
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber",
            "rollback SiscomSqlReceberStep");
    }
}

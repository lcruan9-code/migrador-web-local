package br.com.lcsistemas.syspdv.plana.step;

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
 * PLANA ({@code RECEBER}) &rarr; {@code lc_sistemas.receber} (títulos EM ABERTO).
 *
 * <p>Em aberto é {@code SITUACAO IN ('A','P')} — aberto e parcial; o 'Q' é quitado.
 *
 * <p><b>Sem filtro de loja.</b> O script fixava {@code loja = 1}, e no banco de referência os 62
 * títulos em aberto estão todos na <b>loja 99</b>: com o filtro do script, o contas a receber
 * chegaria vazio ao LC. A loja é organização interna do Morpheus, não do LC — o que importa é o
 * título estar em aberto.
 *
 * <p>Valor migrado = {@code VALOR - VALORPAG}, o saldo. Ligação pelo {@code CLIENTE}, que é o
 * código que o {@link PlanaClienteStep} gravou em {@code numero_cartao}.
 */
public class PlanaReceberStep extends StepBase {

    /** SCRIPT: plano de contas 28 (não a constante 29 do LC). */
    private static final int ID_PLANOCONTAS_PLANA = 28;

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(PlanaUtil.MAPA_CLIENTE);
        Map<String, Integer> mapaCli = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.warning("[PlanaReceberStep] mapa de clientes vazio — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        String stamp = new Timestamp(System.currentTimeMillis()).toString();
        String hoje = new java.sql.Date(System.currentTimeMillis()).toString();
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT LANC, DOC, TIPO, DATAE, DATAV, VALOR, VALORPAG, CLIENTE, DESCRICAO, "
                + "REC_NOSSONUMERO, REC_OBSERVACAO, LOJA FROM RECEBER "
                + "WHERE SITUACAO IN ('A','P')");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, "
                + "id_vendedor, id_operador, id_pagamento, id_planocontas, id_contamovimento, "
                + "id_convenio, tipo, status, documento, n_documento, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor_rec, data_rec, juros_rec, "
                + "multa_rec, retencao_rec, valor_arec, valor_desconto, agencia, conta, "
                + "conciliado, numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?," + ID_EMPRESA + "," + ID_USUARIO + "," + ID_COBRADOR + ","
                + ID_VENDEDOR + "," + ID_OPERADOR + ", " + ID_PAGAMENTO_REC + ","
                + ID_PLANOCONTAS_PLANA + "," + ID_CONTAMOV_REC + ",0, 'FD','CA',?,?, "
                + "?,?,?,'1/1', ?,0.000,NULL,0.000,0.000,0.000, 0.000,0.000,'','','','', '',?,?)");

            while (rs.next()) {
                String codCliente = PlanaUtil.txt(rs, "CLIENTE");
                Integer idCli = mapaCli.get(codCliente);
                if (idCli == null) {
                    guardarAmostraErro(ctx, "receber sem cliente (CLIENTE=" + codCliente + ")");
                    ign++; continue;
                }
                double saldo = PlanaUtil.clamp(rs.getDouble("VALOR"))
                             - PlanaUtil.clamp(rs.getDouble("VALORPAG"));
                if (saldo <= 0) { ign++; continue; }

                String doc = PlanaUtil.txt(rs, "DOC");
                String emissao = PlanaUtil.data(rs, "DATAE");
                String vencimento = PlanaUtil.data(rs, "DATAV");
                if (emissao == null) emissao = vencimento != null ? vencimento : hoje;
                String obs = "TIPO: " + PlanaUtil.txt(rs, "TIPO")
                    + "\nCLIENTE: " + codCliente
                    + "\nLOJA: " + PlanaUtil.txt(rs, "LOJA")
                    + "\nDESC: " + PlanaUtil.txt(rs, "DESCRICAO")
                    + "\nNOSSO NUMERO: " + PlanaUtil.txt(rs, "REC_NOSSONUMERO")
                    + "\nOBS: " + PlanaUtil.txt(rs, "REC_OBSERVACAO");

                try {
                    pst.setInt(1, idCli.intValue());
                    pst.setString(2, doc.isEmpty() ? "00" : fit(doc, 15));          // documento
                    pst.setString(3, fit(PlanaUtil.txt(rs, "LANC"), 15));           // n_documento
                    pst.setString(4, emissao);                                      // lancamento
                    pst.setString(5, emissao + " 00:00:00");                        // emissao
                    if (vencimento != null) pst.setString(6, vencimento);
                    else pst.setNull(6, Types.DATE);
                    pst.setDouble(7, saldo);
                    pst.setString(8, "Migracao PLANA: " + stamp);
                    pst.setString(9, obs);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[PlanaReceberStep] doc=" + doc + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber doc=" + doc + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo RECEBER: " + e.getMessage(), e);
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

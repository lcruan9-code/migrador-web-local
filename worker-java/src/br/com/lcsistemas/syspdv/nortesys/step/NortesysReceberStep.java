package br.com.lcsistemas.syspdv.nortesys.step;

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
import java.util.Set;

/**
 * NORTESYS (SQL Server {@code dbo.titulos} em aberto) → {@code lc_sistemas.receber}
 *
 * <p>SCRIPT (bloco RECEBER), {@code where pagamento is null}:
 * <pre>
 *   select CASE credor WHEN 1 THEN 2690 WHEN 2 THEN 2689 ELSE credor END, 1,1,1,1,1,
 *          6, 28, 1, 0, 'FD', 'CA', '00', codtit, date(datadigt),
 *          concat(date(emissao),' 23:59:59'), vencimento, '1/1', (valor - valreceb),
 *          0,null,0,0,0,0, '','','','','', 'MIGRAÇÃO', null
 *   from titulos where pagamento is null;
 * </pre>
 *
 * <p><b>valor_original = valor − valreceb</b> (saldo em aberto), não o valor original do
 * título: é o que o script grava, e o script normaliza {@code valreceb} nulo para 0 logo antes
 * (aqui, {@code numBR} já devolve 0 para nulo/vazio).
 *
 * <p><b>id_cliente</b> sai do mapa ctx["mapaClienteNortesys"] ({@code clientes.codigo →
 * cliente.id}); o {@code CASE credor WHEN 1 ... WHEN 2 ...} do script é o remendo manual dos
 * dois ids reservados do destino, desnecessário com o mapa. Título cujo credor não casar com
 * nenhum cliente migrado é IGNORADO (não dá para pendurar receita em cliente inexistente) —
 * inclui o que foi pulado por ser CONSUMIDOR FINAL.
 *
 * <p><b>Constantes do SCRIPT:</b> id_pagamento=6, id_planocontas=<b>28</b> (o padrão do worker
 * é 29 — aqui vale o script), id_contamovimento=1, id_convenio=<b>0</b> (idem: o padrão do
 * worker é 1), tipo='FD', status='CA', documento='00', n_documento=codtit, parcela='1/1'.
 */
public class NortesysReceberStep extends StepBase {

    /** SCRIPT NORTESYS: 28 (o padrão do worker, ID_PLANOCONTAS_REC, é 29). */
    private static final int ID_PLANOCONTAS_NORTESYS = 28;
    /** SCRIPT NORTESYS: 0 (o padrão do worker, ID_CONVENIO, é 1). */
    private static final int ID_CONVENIO_NORTESYS = 0;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaCli = (Map<String, Integer>) ctx.get("mapaClienteNortesys");
        if (mapaCli == null) mapaCli = new HashMap<>();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Set<String> cols = probeColumns(ms, "dbo.titulos");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT " + NortesysCol.txt(cols, "t", "codtit", 40)
                + ", "    + NortesysCol.txt(cols, "t", "credor", 50)
                + ", "    + NortesysCol.txt(cols, "t", "valor", 40)
                + ", "    + NortesysCol.txt(cols, "t", "valreceb", 40)
                + ", "    + NortesysCol.txt(cols, "t", "pagamento", 40)
                + ", "    + NortesysCol.data(cols, "t", "datadigt")
                + ", "    + NortesysCol.data(cols, "t", "emissao")
                + ", "    + NortesysCol.data(cols, "t", "vencimento")
                + " FROM dbo.titulos t");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber("
                + "id_cliente, id_operador, id_cobrador, id_vendedor, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
                + "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, "
                + "valor_original, valor_rec, data_rec, juros_rec, multa_rec, valor_arec, "
                + "valor_desconto, agencia, conta, conciliado, numero_cheque, numero_boleto, "
                + "historico, obs) "
                + "VALUES (?, " + ID_OPERADOR + ", " + ID_COBRADOR + ", " + ID_VENDEDOR + ", "
                + ID_USUARIO + ", " + ID_EMPRESA + ", "
                + ID_PAGAMENTO_REC + ", " + ID_PLANOCONTAS_NORTESYS + ", " + ID_CONTAMOV_REC + ", "
                + ID_CONVENIO_NORTESYS + ", "
                + "'FD', 'CA', '00', ?, ?, ?, ?, '1/1', "
                + "?, 0, NULL, 0, 0, 0, "
                + "0, '', '', '', '', '', "
                + "'MIGRACAO', NULL)");

            while (rs.next()) {
                // SCRIPT: where pagamento is null (título ainda em aberto)
                String pagamento = NortesysCol.s(rs.getString("pagamento"));
                if (!pagamento.isEmpty()) { ign++; continue; }

                String credor = NortesysCol.chave(rs.getString("credor"));
                Integer idCli = credor.isEmpty() ? null : mapaCli.get(credor);
                if (idCli == null) { ign++; continue; }

                String codtit = NortesysCol.s(rs.getString("codtit"));
                Date datadigt   = safeGetDate(rs, "datadigt");
                Date emissao    = safeGetDate(rs, "emissao");
                Date vencimento = safeGetDate(rs, "vencimento");

                // SCRIPT: valor_original = (valor - valreceb) — saldo em aberto
                double saldo = NortesysCol.clamp(numBR(rs, "valor") - numBR(rs, "valreceb"));

                String emissaoStr = (emissao != null ? emissao.toString()
                                                     : new Date(System.currentTimeMillis()).toString())
                                    + " 23:59:59";

                try {
                    pst.setInt(1, idCli.intValue());
                    pst.setString(2, fit(codtit, 15));                                    // n_documento
                    if (datadigt != null) pst.setDate(3, datadigt); else pst.setNull(3, Types.DATE);
                    pst.setString(4, emissaoStr);                                         // emissao
                    if (vencimento != null) pst.setDate(5, vencimento); else pst.setNull(5, Types.DATE);
                    pst.setDouble(6, saldo);                                              // valor_original
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NortesysReceberStep] titulo codtit=" + codtit + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber codtit=" + codtit + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.titulos: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback NortesysReceberStep");
    }
}

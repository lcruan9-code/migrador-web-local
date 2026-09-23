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
 * NORTESYS (SQL Server {@code dbo.titulosp} em aberto) → {@code lc_sistemas.pagar}
 *
 * <p>SCRIPT (bloco PAGAR), {@code where valreceb = 0}:
 * <pre>
 *   SELECT 1, 1, 1, 38, CASE credor WHEN 1 THEN 9889 WHEN 2 THEN 9890 ELSE credor END, 1,
 *          'FP', 'CA', codtit, nfiscal, date(datadigt), concat(date(emissao),' 00:00:00'),
 *          vencimento, '1/1', valor, valor, '0.000','0.000', null, '0.000','0.000','0.000',
 *          '0.000', '', '', null, '', '', concat(fornecedor_nome,' - ','MIGRAÇÃO'), '0.000',
 *          'MIGRAÇÃO' FROM titulosp where valreceb = 0;
 * </pre>
 *
 * <p><b>"Em aberto" = nada recebido.</b> O script filtra {@code valreceb = 0}, que no SQL
 * exclui também as linhas com {@code valreceb} NULL. No bloco RECEBER o próprio script trata
 * NULL como zero ({@code update ... set valreceb = 0 where valreceb is null}); aqui aplicamos o
 * mesmo entendimento — NULL conta como zero, ou seja, título sem baixa é título em aberto.
 *
 * <p><b>id_fornecedor</b> sai do mapa ctx["mapaFornecedorNortesys"] ({@code cadfor.codigo →
 * fornecedor.id}); o {@code CASE credor WHEN 1 ... WHEN 2 ...} do script é o remendo dos ids
 * reservados do destino. Título cujo credor não casar é IGNORADO. O nome que vai para o
 * histórico vem de ctx["mapaFornecedorNomeNortesys"] — é a coluna temporária
 * {@code titulosp.fornecedor_nome} que o script cria com ALTER TABLE na origem (a origem aqui
 * é somente-leitura).
 *
 * <p><b>Constantes do SCRIPT:</b> id_pagamento=<b>1</b> (o padrão do worker é 46),
 * id_planocontas=<b>38</b> (padrão 108), id_contamovimento=1, tipo='FP', status='CA',
 * documento=codtit (diferente do RECEBER, onde documento='00'), numero_nf=nfiscal,
 * parcela='1/1', {@code valor_original = valor = valor} (o mesmo valor nas duas colunas).
 */
public class NortesysPagarStep extends StepBase {

    /** SCRIPT NORTESYS: 1 (o padrão do worker, ID_PAGAMENTO_PAGAR, é 46). */
    private static final int ID_PAGAMENTO_NORTESYS = 1;
    /** SCRIPT NORTESYS: 38 (o padrão do worker, ID_PLANOCONTAS_PAGAR, é 108). */
    private static final int ID_PLANOCONTAS_NORTESYS = 38;

    @Override public String getNome() { return "PagarStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaForn = (Map<String, Integer>) ctx.get("mapaFornecedorNortesys");
        Map<String, String>  mapaNome = (Map<String, String>)  ctx.get("mapaFornecedorNomeNortesys");
        if (mapaForn == null) mapaForn = new HashMap<>();
        if (mapaNome == null) mapaNome = new HashMap<>();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Set<String> cols = probeColumns(ms, "dbo.titulosp");

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT " + NortesysCol.txt(cols, "t", "codtit", 40)
                + ", "    + NortesysCol.txt(cols, "t", "credor", 50)
                + ", "    + NortesysCol.txt(cols, "t", "nfiscal", 40)
                + ", "    + NortesysCol.txt(cols, "t", "valor", 40)
                + ", "    + NortesysCol.txt(cols, "t", "valreceb", 40)
                + ", "    + NortesysCol.data(cols, "t", "datadigt")
                + ", "    + NortesysCol.data(cols, "t", "emissao")
                + ", "    + NortesysCol.data(cols, "t", "vencimento")
                + " FROM dbo.titulosp t");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar("
                + "id_usuario, id_empresa, id_pagamento, id_planocontas, id_fornecedor, "
                + "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor, valor_desc, valor_pag, data_pag, "
                + "juros_pag, multa_pag, multa, juros, agencia, conta, conciliado, numero_cheque, "
                + "numero_boleto, historico, valor_arec, obs) "
                + "VALUES (" + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_NORTESYS + ", "
                + ID_PLANOCONTAS_NORTESYS + ", ?, "
                + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', ?, ?, ?, ?, "
                + "?, '1/1', ?, ?, 0, 0, NULL, "
                + "0, 0, 0, 0, '', '', NULL, '', "
                + "'', ?, 0, 'MIGRACAO')");

            while (rs.next()) {
                // SCRIPT: where valreceb = 0 (NULL tratado como 0 — ver javadoc)
                double recebido = numBR(rs, "valreceb");
                if (recebido != 0.0) { ign++; continue; }

                String credor = NortesysCol.chave(rs.getString("credor"));
                Integer idForn = credor.isEmpty() ? null : mapaForn.get(credor);
                if (idForn == null) { ign++; continue; }

                String codtit  = NortesysCol.s(rs.getString("codtit"));
                String nfiscal = NortesysCol.s(rs.getString("nfiscal"));
                double valor   = NortesysCol.clamp(numBR(rs, "valor"));
                Date datadigt   = safeGetDate(rs, "datadigt");
                Date emissao    = safeGetDate(rs, "emissao");
                Date vencimento = safeGetDate(rs, "vencimento");

                String emissaoStr = (emissao != null ? emissao.toString()
                                                     : new Date(System.currentTimeMillis()).toString())
                                    + " 00:00:00";

                String nomeForn = mapaNome.get(credor);
                String historico = (nomeForn != null ? nomeForn : "") + " - MIGRACAO";

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(codtit, 20));                                     // documento
                    pst.setString(3, fit(nfiscal, 12));                                    // numero_nf
                    if (datadigt != null) pst.setDate(4, datadigt); else pst.setNull(4, Types.DATE);
                    pst.setString(5, emissaoStr);                                          // emissao
                    if (vencimento != null) pst.setDate(6, vencimento); else pst.setNull(6, Types.DATE);
                    pst.setDouble(7, valor);                                               // valor_original
                    pst.setDouble(8, valor);                                               // valor
                    pst.setString(9, historico);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NortesysPagarStep] titulop codtit=" + codtit + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar codtit=" + codtit + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.titulosp: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback NortesysPagarStep");
    }
}

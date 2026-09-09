package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.Map;

/**
 * INTERAGE {@code TITULOR} → {@code lc_sistemas.receber}
 *
 * <p><b>Mapeamento do script</b> ({@code 3 - Scrip INTERAGE.txt}, bloco do receber):
 * <pre>
 * filtro         ← STTIT IN ('E','P')   (em aberto / parcial)
 * id_cliente     ← TABCLI.CODCLI → cliente.id; quem não casa vai para o cliente 1
 * n_documento    ← CODTIT
 * lancamento     ← DATE(DTEMITIT)       vencimento ← DATE(DTVENTIT)
 * emissao        ← DTEMITIT + hora da migração
 * parcela        ← TRIM(LEADING 0 FROM PARCELA) reformatado ('02/04' → '2/04')
 * valor_original ← VLABATIT
 * tipo 'FD' · status 'CA' · documento '00' · id_pagamento 6 · id_planocontas 28 ·
 * id_contamovimento 1 · id_convenio 0 · demais valores zerados
 * historico      ← 'MIGRACAO INTERAGE'
 * </pre>
 *
 * <p>O filtro de texto virou {@code UPPER(TRIM(STTIT)) IN ('E','P')}: o {@code .txt} é escrito
 * para MySQL, onde {@code = 'e'} casaria com {@code 'E'}; no Firebird não casa, e um filtro
 * assim zera o step em silêncio (memória §3.1). Por isso o step também loga a distribuição de
 * {@code STTIT} antes de inserir — um {@code LOG.info} ali economiza um ciclo inteiro de upload.
 *
 * <p><b>Quem não casa vai para o padrão, não desaparece</b> (memória §3.5): o script faz
 * {@code UPDATE tituloR SET id_cliente = 1 WHERE id_cliente IS NULL} antes do INSERT, então o
 * título de cliente inexistente fica no cliente 1 em vez de ser descartado.
 *
 * <p><b>Divergências declaradas:</b>
 * <ul>
 *   <li>{@code obs ← 'CLIENTE: ' || TITULOR.NOMCLI}. O script insere {@code null}, mas o
 *       gabarito mostra a coluna preenchida assim em 100% dos registros — e é o que permite
 *       conferir o título quando o cliente caiu no padrão.</li>
 *   <li>{@code emissao} usa a hora da migração (é o que o gabarito mostra) em vez do
 *       {@code 23:59:59} literal do {@code .txt}.</li>
 *   <li>{@code data_rec} fica nula, como o {@code .txt} insere. O gabarito tem a coluna
 *       preenchida porque aquela migração foi feita com outra variante do script, que também
 *       trazia título já quitado; aqui só entra o que está em aberto ou parcial.</li>
 * </ul>
 */
public class InterageReceberStep extends InterageStepBase {

    /** id_planocontas do receber, literal do .txt (o padrão do worker é 29) — bate com o gabarito. */
    private static final int ID_PLANOCONTAS_REC_INTERAGE = 28;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaCli = (Map<String, Integer>) ctx.get("mapaClienteInterage");
        if (mapaCli == null) mapaCli = new HashMap<String, Integer>();
        if (mapaCli.isEmpty()) {
            LOG.warning("[InterageReceberStep] mapaClienteInterage vazio — todos os títulos vão "
                + "para o cliente 1. O grupo 'receber' depende de 'cliente'.");
        }

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        logarDistribuicaoSttit(fb);

        int ins = 0, ign = 0, err = 0, semCliente = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODTIT, CODCLI, NOMCLI, DTEMITIT, DTVENTIT, PARCELA, VLABATIT "
                + "FROM TITULOR WHERE UPPER(TRIM(STTIT)) IN ('E','P') "
                + "ORDER BY CODCLI");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber("
                + "id_cliente, id_operador, id_usuario, id_cobrador, id_vendedor, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
                + "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, "
                + "valor_original, valor_rec, data_rec, juros_rec, multa_rec, valor_arec, "
                + "valor_desconto, agencia, conta, conciliado, numero_cheque, numero_boleto, "
                + "historico, obs) "
                + "VALUES (?," + ID_OPERADOR + "," + ID_USUARIO + "," + ID_COBRADOR + ","
                + ID_VENDEDOR + "," + ID_EMPRESA + "," + ID_PAGAMENTO_REC + ","
                + ID_PLANOCONTAS_REC_INTERAGE + "," + ID_CONTAMOV_REC + ",0,"
                + "'FD','CA','00',?,?,?,?,?,"
                + "?,0.0000,NULL,0.0000,0.0000,0.0000,"
                + "0.0000,'','','','','',"
                + "?,?)");

            while (rs.next()) {
                String codtit = txt(rs, "CODTIT");
                String codcli = txt(rs, "CODCLI");
                String nomcli = txt(rs, "NOMCLI");

                Integer idCliente = mapaCli.get(semZerosEsquerda(codcli));
                if (idCliente == null) { idCliente = Integer.valueOf(1); semCliente++; }

                Date emissaoData = safeGetDate(rs, "DTEMITIT");
                Date vencimento = safeGetDate(rs, "DTVENTIT");
                Timestamp emissao = emissaoData == null ? null : emissaoComHora(emissaoData);

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(codtit, 15));                       // n_documento
                    setDataOrNull(pst, 3, emissaoData);                      // lancamento
                    setTsOrNull(pst, 4, emissao);                            // emissao
                    setDataOrNull(pst, 5, vencimento);                       // vencimento
                    pst.setString(6, fit(formatarParcela(txt(rs, "PARCELA")), 6));
                    pst.setDouble(7, numBR(rs, "VLABATIT"));                 // valor_original
                    pst.setString(8, CARIMBO_FINANCEIRO);                    // historico
                    pst.setString(9, "CLIENTE: " + nomcli);                  // obs
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[InterageReceberStep] codtit=" + codtit + " codcli=" + codcli
                        + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber codtit=" + codtit + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 1000 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TITULOR: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[InterageReceberStep] titulos=" + ins
            + " sem cliente casado (foram para o cliente 1)=" + semCliente);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static Timestamp emissaoComHora(Date dia) {
        java.util.Calendar agora = java.util.Calendar.getInstance();
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(dia.getTime());
        c.set(java.util.Calendar.HOUR_OF_DAY, agora.get(java.util.Calendar.HOUR_OF_DAY));
        c.set(java.util.Calendar.MINUTE, agora.get(java.util.Calendar.MINUTE));
        c.set(java.util.Calendar.SECOND, agora.get(java.util.Calendar.SECOND));
        c.set(java.util.Calendar.MILLISECOND, 0);
        return new Timestamp(c.getTimeInMillis());
    }

    /** O filtro por STTIT pode zerar o step; a distribuição no log evita um ciclo perdido. */
    private void logarDistribuicaoSttit(Connection fb) {
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT UPPER(TRIM(STTIT)) AS ST, COUNT(*) AS QTD "
                + "FROM TITULOR GROUP BY UPPER(TRIM(STTIT))");
            StringBuilder sb = new StringBuilder("[InterageReceberStep] TITULOR por STTIT:");
            while (rs.next()) {
                sb.append(" '").append(s(rs.getString("ST"))).append("'=").append(rs.getInt("QTD"));
            }
            LOG.info(sb.toString());
        } catch (SQLException e) {
            LOG.warning("[InterageReceberStep] distribuicao de STTIT indisponivel: " + e.getMessage());
        } finally { close(rs); close(st); }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback InterageReceberStep");
    }
}

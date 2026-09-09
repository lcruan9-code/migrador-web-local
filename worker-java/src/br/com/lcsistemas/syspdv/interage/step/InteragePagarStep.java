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
 * INTERAGE {@code TITULOP} → {@code lc_sistemas.pagar}
 *
 * <p><b>Mapeamento do script</b> ({@code 3 - Scrip INTERAGE.txt}, bloco do pagar):
 * <pre>
 * filtro         ← STTIT = 'E'   (em aberto)
 * id_fornecedor  ← TABFOR.CODFOR → fornecedor.id; quem não casa vai para o fornecedor 1
 * numero_nf      ← CODTIT
 * lancamento     ← DATE(DTEMITIT)      vencimento ← DATE(DTVENTIT)
 * emissao        ← DTEMITIT + hora da migração  (o script usa exatamente {@code time(now())})
 * parcela        ← '1/1' fixo         valor_original = valor ← VLABATIT
 * tipo 'FP' · status 'CA' · documento '00' · id_contamovimento 1 · demais valores zerados
 * historico      ← 'MIGRACAO INTERAGE'
 * </pre>
 *
 * <p>Filtro traduzido para {@code UPPER(TRIM(STTIT)) = 'E'} — no Firebird a comparação é
 * sensível a maiúsculas e o {@code CHAR(1)} vem com espaço à direita (memória §3.1). A
 * distribuição de {@code STTIT} vai para o log antes do INSERT, porque é o filtro que pode
 * zerar o step.
 *
 * <p><b>Quem não casa vai para o padrão, não desaparece</b> (memória §3.5): fornecedor não
 * encontrado vira {@code id_fornecedor = 1}, o registro padrão do schema.
 *
 * <p><b>TITULOP vazia é caso real</b> (o banco de teste tem 0 títulos a pagar): o step termina
 * com {@code ins=0} e um aviso, sem falhar.
 *
 * <p><b>Divergências declaradas:</b>
 * <ul>
 *   <li>{@code id_pagamento}/{@code id_planocontas}: o {@code .txt} usa os literais 1 e 38; o
 *       gabarito mostra {@code id_planocontas = 108} em 100% dos registros, que é a constante de
 *       plataforma {@code ID_PLANOCONTAS_PAGAR}. Usamos as constantes do worker
 *       ({@code ID_PAGAMENTO_PAGAR = 46}, {@code ID_PLANOCONTAS_PAGAR = 108}).</li>
 *   <li>{@code obs ← 'FORNECEDOR: ' || TITULOP.NOMFOR}. O script grava {@code ''}; o nome fica
 *       aqui pelo mesmo motivo do receber — é como se confere o título quando o fornecedor caiu
 *       no padrão.</li>
 * </ul>
 */
public class InteragePagarStep extends InterageStepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaForn = ctx.getMapaFornecedor();
        if (mapaForn == null) mapaForn = new HashMap<Integer, Integer>();
        if (mapaForn.isEmpty()) {
            LOG.warning("[InteragePagarStep] mapaFornecedor vazio — todos os títulos vão para o "
                + "fornecedor 1. O grupo 'pagar' depende de 'fornecedores'.");
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        logarDistribuicaoSttit(fb);

        int ins = 0, ign = 0, err = 0, semFornecedor = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODTIT, CODFOR, NOMFOR, DTEMITIT, DTVENTIT, VLABATIT "
                + "FROM TITULOP WHERE UPPER(TRIM(STTIT)) = 'E' "
                + "ORDER BY CODFOR");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar("
                + "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, "
                + "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor, valor_desc, valor_pag, data_pag, "
                + "juros_pag, multa_pag, multa, juros, agencia, conta, conciliado, "
                + "numero_cheque, numero_boleto, historico, valor_arec, obs) "
                + "VALUES (?," + ID_USUARIO + "," + ID_EMPRESA + "," + ID_PAGAMENTO_PAGAR + ","
                + ID_PLANOCONTAS_PAGAR + "," + ID_CONTAMOV_PAGAR + ",'FP','CA','00',"
                + "?,?,?,?,'1/1',"
                + "?,?,0.0000,0.0000,NULL,"
                + "0.0000,0.0000,0.0000,0.0000,'','','',"
                + "'','',?,0.0000,?)");

            while (rs.next()) {
                String codtit = txt(rs, "CODTIT");
                String codfor = txt(rs, "CODFOR");
                String nomfor = txt(rs, "NOMFOR");

                Integer chave = toIntOrNull(codfor);
                Integer idFornecedor = (chave == null) ? null : mapaForn.get(chave);
                if (idFornecedor == null) { idFornecedor = Integer.valueOf(1); semFornecedor++; }

                Date emissaoData = safeGetDate(rs, "DTEMITIT");
                Date vencimento = safeGetDate(rs, "DTVENTIT");
                Timestamp emissao = emissaoData == null ? null : emissaoComHora(emissaoData);
                double valor = numBR(rs, "VLABATIT");

                try {
                    pst.setInt(1, idFornecedor.intValue());
                    pst.setString(2, fit(codtit, 12));               // numero_nf
                    setDataOrNull(pst, 3, emissaoData);              // lancamento
                    setTsOrNull(pst, 4, emissao);                    // emissao
                    setDataOrNull(pst, 5, vencimento);               // vencimento
                    pst.setDouble(6, valor);                         // valor_original
                    pst.setDouble(7, valor);                         // valor
                    pst.setString(8, CARIMBO_FINANCEIRO);            // historico
                    pst.setString(9, "FORNECEDOR: " + nomfor);       // obs
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[InteragePagarStep] codtit=" + codtit + " codfor=" + codfor
                        + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar codtit=" + codtit + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TITULOP: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (ins == 0) {
            LOG.info("[InteragePagarStep] TITULOP sem titulo em aberto (STTIT='E'). "
                + "É caso real neste sistema — o step termina vazio, sem falhar.");
        } else {
            LOG.info("[InteragePagarStep] titulos=" + ins
                + " sem fornecedor casado (foram para o fornecedor 1)=" + semFornecedor);
        }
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
                + "FROM TITULOP GROUP BY UPPER(TRIM(STTIT))");
            StringBuilder sb = new StringBuilder("[InteragePagarStep] TITULOP por STTIT:");
            while (rs.next()) {
                sb.append(" '").append(s(rs.getString("ST"))).append("'=").append(rs.getInt("QTD"));
            }
            LOG.info(sb.toString());
        } catch (SQLException e) {
            LOG.warning("[InteragePagarStep] distribuicao de STTIT indisponivel: " + e.getMessage());
        } finally { close(rs); close(st); }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback InteragePagarStep");
    }
}

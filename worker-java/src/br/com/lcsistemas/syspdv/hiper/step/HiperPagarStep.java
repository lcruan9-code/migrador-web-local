package br.com.lcsistemas.syspdv.hiper.step;

import br.com.lcsistemas.syspdv.step.StepBase;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * HIPER (SQL Server dbo.documento_pagar) → lc_sistemas.pagar
 *
 * <p><b>Fonte de verdade:</b> os scripts do setor em
 * {@code Script\HIPER\2 - SCRIPT SEM GRADE -.txt} e {@code 5 - HIPER VERSAO TRADICIONAL.txt}.
 * Regras que vieram de lá:
 * <ul>
 *   <li>Somente título EM ABERTO: {@code data_quitacao IS NULL AND data_hora_estorno IS NULL}.</li>
 *   <li>Fornecedor vem de {@code id_entidade} — resolvido pelo mapa que o
 *       {@link HiperFornecedorStep} publica ({@code mapaFornecedorHiper}).</li>
 *   <li>{@code lancamento} = data_emissao (data) · {@code emissao} = data_emissao 00:00:00 ·
 *       {@code vencimento} = data_vencimento · {@code parcela} = "1/1" · demais valores
 *       zerados.</li>
 *   <li>{@code historico} = "&lt;&lt;MIGRAÇÃO HIPER&gt;&gt;" + descricao + numero_documento_pagar.</li>
 *   <li>Fixos: tipo 'FP', status 'CA'.</li>
 * </ul>
 *
 * <p><b>O que NÃO foi copiado:</b> os dois scripts têm um
 * {@code CASE id_entidade WHEN 1 THEN 3 WHEN 2 THEN 907 …} — remendo de cliente específico,
 * apontando para ids de fornecedor de UMA base. Regra de um cliente não vira regra do
 * migrador: aqui o de/para sai do mapa real do FornecedorStep e, se o fornecedor não existir,
 * o título é ignorado e contabilizado.
 *
 * <p>id_pagamento (46) e id_planocontas (108) batem com as constantes padrão do worker e com o
 * script "sem grade"; a variante "tradicional" usa 1/38, valores de base específica.
 *
 * <p><b>O valor do título é o {@code saldo}</b>, pela mesma razão do {@link HiperReceberStep}:
 * {@code documento_pagar} tem {@code valor} e {@code saldo} separados, e o que o Hiper mostra
 * na coluna "A pagar" é o saldo. Nesta base (COMERCIAL DIAS, 16/11/2026) os 27 títulos em
 * aberto têm Pago = 0,00 e os dois valores coincidem em R$ 13.936,82 — ou seja, aqui o defeito
 * não aparece, mas apareceria no primeiro cliente com pagamento parcial a fornecedor.
 */
public class HiperPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<String, Integer> mapaForn = (Map<String, Integer>) ctx.get("mapaFornecedorHiper");
        if (mapaForn == null || mapaForn.isEmpty()) {
            LOG.warning("[HiperPagarStep] mapaFornecedorHiper ausente — pagar vazio. "
                + "O grupo 'pagar' depende de 'fornecedores' (o portal já declara essa dependência).");
            contarInseridos(ctx, 0);
            return;
        }

        if (!HiperReceberStep.existeColuna(ms, "documento_pagar", "id_entidade")) {
            throw new MigracaoException(getNome(),
                "dbo.documento_pagar não tem id_entidade — schema do Hiper não reconhecido. "
                + "Enviar o banco para mapear esta variante.");
        }

        HiperReceberStep.exigirFinanceiroNoBackup(ms, "documento_pagar", "contas a pagar", getNome());

        String colValor = HiperReceberStep.existeColuna(ms, "documento_pagar", "saldo")
            ? "saldo" : "valor";
        if ("valor".equals(colValor)) {
            LOG.warning("[HiperPagarStep] documento_pagar sem coluna 'saldo' — usando o valor de "
                + "face. Título com pagamento parcial vai migrar cobrando o valor cheio.");
        }

        exec(my, "DELETE FROM lc_sistemas.pagar");

        int ins = 0, ign = 0, err = 0, quitados = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(r.id_entidade AS VARCHAR(30)) AS id_ent, "
                + "r.data_emissao, r.data_vencimento, r." + colValor + " AS valor_titulo, "
                + "r.descricao, "
                + "CAST(r.numero_documento_pagar AS VARCHAR(60)) AS num_doc "
                + "FROM dbo.documento_pagar r "
                + "WHERE r.data_quitacao IS NULL AND r.data_hora_estorno IS NULL "
                + "AND r.id_entidade IS NOT NULL");

            pst = prepararInsert(my, 
                "INSERT INTO lc_sistemas.pagar("
                + "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, "
                + "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor, valor_desc, valor_pag, "
                + "juros_pag, multa_pag, multa, juros, agencia, conta, numero_cheque, "
                + "numero_boleto, historico, valor_arec, obs) "
                + "VALUES (?," + ID_USUARIO + "," + ID_EMPRESA + "," + ID_PAGAMENTO_PAGAR + ","
                + ID_PLANOCONTAS_PAGAR + "," + ID_CONTAMOV_PAGAR + ",'FP','CA','','',?,?,?,'1/1',"
                + "?,?,0.000,0.000,0.000,0.000,0.000,0.000,'','','','',?,0.000,'')");

            while (rs.next()) {
                String idEnt = s(rs.getString("id_ent"));
                Integer lcForn = mapaForn.get(idEnt);
                if (lcForn == null) { ign++; continue; }   // fornecedor não migrado: título fica fora

                String nDoc = s(rs.getString("num_doc"));
                Date emissao = HiperReceberStep.safeDate(rs, "data_emissao");
                Date vencimento = HiperReceberStep.safeDate(rs, "data_vencimento");
                double valor = rs.getDouble("valor_titulo");
                // Saldo zerado sem data de quitação: já pago por outro caminho — CONTRATO §5.
                if (valor <= 0) { quitados++; ign++; continue; }
                String historico = HiperReceberStep.historicoMigracao(
                    s(rs.getString("descricao")), nDoc);

                try {
                    pst.setInt(1, lcForn);
                    if (emissao == null) pst.setNull(2, Types.DATE); else pst.setDate(2, emissao);
                    if (emissao == null) pst.setNull(3, Types.TIMESTAMP);
                    else pst.setTimestamp(3, Timestamp.valueOf(emissao.toString() + " 00:00:00"));
                    if (vencimento == null) pst.setNull(4, Types.DATE); else pst.setDate(4, vencimento);
                    pst.setDouble(5, valor);   // valor_original
                    pst.setDouble(6, valor);   // valor
                    pst.setString(7, fit(historico, 255));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[HiperPagarStep] documento=" + nDoc + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar documento=" + nDoc + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo dbo.documento_pagar: " + e.getMessage(), e);
        } finally { HiperReceberStep.fechar(rs); HiperReceberStep.fechar(st); HiperReceberStep.fechar(pst); }

        if (quitados > 0) {
            LOG.info("[HiperPagarStep] " + quitados + " título(s) sem data de quitação mas com "
                + "saldo zerado ficaram de fora — já estavam pagos.");
        }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback HiperPagarStep");
    }

    private static String s(String v) { return v == null ? "" : v.trim(); }
}

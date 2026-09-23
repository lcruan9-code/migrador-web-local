package br.com.lcsistemas.syspdv.vrsystem.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.Map;
import java.util.Set;

/**
 * E-Trade / VR System ({@code dbo.Financeiro_Conta}) → {@code lc_sistemas.pagar}.
 *
 * <p>Contas a pagar em aberto: {@code Pagar_Receber = 'P'}, {@code Situacao = 'A'},
 * {@code Filial__Codigo = 1}.
 *
 * <p><b>Sem o filtro {@code Tipo = 'P'}.</b> O lado do RECEBER usa esse filtro, e repeti-lo
 * aqui deixava o contas a pagar zerado — a maior parte dos títulos a pagar tem outro Tipo.
 * Decisão do cliente (2026-09-23): no pagar o Tipo não filtra nada.
 *
 * <p>A contraparte do título é resolvida pelo mapa que o {@link VrSystemFornecedorStep} deixa
 * em {@code ctx["vrMapaFornecedor"]} ({@code Cli_For.Codigo → fornecedor.id}); título cujo
 * Cli_For não é fornecedor não entra, e o step diz no log quantos foram.
 *
 * <p>A coluna que aponta para o Cli_For é sondada em execução: instalações diferentes do VR
 * nomeiam esse campo de formas diferentes, e a tabela {@code Cli_For} é a mesma para cliente
 * e fornecedor.
 */
@SuppressWarnings("unchecked")
public class VrSystemPagarStep extends StepBase {

    /** Nomes já vistos para a coluna que aponta o Cli_For do título. */
    private static final String[] COLUNAS_CONTRAPARTE =
        { "fornecedor__codigo", "cli_for__codigo", "cliente__codigo" };

    @Override public String getNome() { return "PagarStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Long, Integer> mapaForn = (Map<Long, Integer>) ctx.get("vrMapaFornecedor");
        if (mapaForn == null) {
            LOG.warning("[VrSystemPagarStep] vrMapaFornecedor ausente — pagar vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        Set<String> cols = probeColumns(ms, "dbo.Financeiro_Conta");
        String colContraparte = pick(cols, COLUNAS_CONTRAPARTE);
        if (colContraparte == null) {
            throw new MigracaoException(getNome(),
                "dbo.Financeiro_Conta não tem nenhuma coluna de contraparte conhecida "
                + "(procurei por: fornecedor__codigo, cli_for__codigo, cliente__codigo).");
        }
        LOG.info("[VrSystemPagarStep] contraparte pela coluna '" + colContraparte + "'");

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        int ins = 0, ign = 0, err = 0, semFornecedor = 0, semValor = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery(
                "SELECT " + colContraparte + " AS contraparte, Descricao, Emissao, Vencimento, "
                + "Valor, Parcela_Descricao "
                + "FROM dbo.Financeiro_Conta "
                + "WHERE Pagar_Receber = 'P' AND Situacao = 'A' AND Filial__Codigo = 1");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar("
                + "id_fornecedor, id_usuario, id_empresa, id_pagamento, id_planocontas, "
                + "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, "
                + "vencimento, competencia, parcela, valor_original, valor, valor_desc, valor_pag, "
                + "data_pag, juros_pag, multa_pag, multa, juros, agencia, conta, conciliado, "
                + "numero_cheque, numero_boleto, historico, valor_arec, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", "
                + "'FP', 'CA', ?, '', ?, ?, ?, NULL, ?, ?, ?, 0.000, 0.000, NULL, "
                + "0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, 0.000, '')");

            while (rs.next()) {
                long codigo = toLong(rs.getString("contraparte"));
                Integer idFornecedor = mapaForn.get(Long.valueOf(codigo));
                if (idFornecedor == null) { semFornecedor++; ign++; continue; }

                double valor = numBR(rs, "Valor");
                if (valor <= 0) { semValor++; ign++; continue; }

                String doc     = s(rs.getString("Descricao"));
                String parcela = s(rs.getString("Parcela_Descricao"));
                Date emissao   = safeGetDate(rs, "Emissao");
                Date vencto    = safeGetDate(rs, "Vencimento");

                String emissaoStr = emissao != null ? emissao.toString()
                                                    : new Date(System.currentTimeMillis()).toString();
                String lancStr = emissaoStr + " " + new Time(System.currentTimeMillis()).toString();

                try {
                    pst.setInt(1, idFornecedor.intValue());
                    pst.setString(2, fit(doc.isEmpty() ? String.valueOf(codigo) : doc, 20));
                    pst.setString(3, emissaoStr);
                    pst.setString(4, lancStr);
                    if (vencto != null) pst.setDate(5, vencto); else pst.setNull(5, Types.DATE);
                    pst.setString(6, fit(parcela.isEmpty() ? "1/1" : parcela, 6));
                    pst.setDouble(7, valor);
                    pst.setDouble(8, valor);
                    pst.setString(9, "MIGRACAO VR SYSTEM: " + new Timestamp(System.currentTimeMillis()));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[VrSystemPagarStep] codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar codigo=" + codigo + " doc='" + doc + "' -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo Financeiro_Conta: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semFornecedor > 0) {
            LOG.warning("[VrSystemPagarStep] " + semFornecedor + " titulo(s) em aberto cuja "
                + "contraparte nao esta no cadastro de fornecedores (Cli_For.Tipo <> 'F') — nao migrados.");
        }
        if (semValor > 0) {
            LOG.info("[VrSystemPagarStep] " + semValor + " titulo(s) com valor zerado — ignorados.");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    private static String s(String v) { return v == null ? "" : v.trim(); }

    private static long toLong(String v) {
        if (v == null) return 0L;
        String so = v.trim();
        int ponto = so.indexOf('.');
        if (ponto >= 0) so = so.substring(0, ponto);
        so = so.replaceAll("[^0-9-]", "");
        if (so.isEmpty() || "-".equals(so)) return 0L;
        try { return Long.parseLong(so); } catch (NumberFormatException e) { return 0L; }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

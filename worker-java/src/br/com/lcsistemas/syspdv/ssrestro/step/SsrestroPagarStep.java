package br.com.lcsistemas.syspdv.ssrestro.step;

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
 * SS RESTRO ({@code dbo.Contas} de despesa, com saldo) → {@code lc_sistemas.pagar}.
 *
 * <p>Mesma tabela e mesmas regras do {@link SsrestroReceberStep} — o critério de "em aberto" e
 * a resolução da direção estão em {@link SsrestroContas}. Aqui entra o que o plano de contas
 * classifica como despesa ({@code Históricos.Natureza = -1}) e tem saldo maior que zero.
 *
 * <p><b>Atenção ao conferir com o relatório do operador.</b> O {@code oagar.xls} lista 54
 * títulos (R$ 12.911,57) por {@code DataDePagamento IS NULL} — e nos 54 o {@code ValorPago} é
 * igual ao {@code ValorDaConta}: estão pagos, só sem a data registrada. Nenhum deles entra, e
 * está certo não entrar. O que entra vem dos títulos de {@code Natureza = 0} que o relatório
 * não mostra e cujo histórico é de despesa.
 *
 * <p>Título cujo fornecedor não casar com nenhum migrado é ignorado e contado.
 */
public class SsrestroPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        Map<String, Integer> mapaForn = (Map<String, Integer>) ctx.get("mapaFornecedorSsrestro");
        if (mapaForn == null) mapaForn = new HashMap<String, Integer>();

        if (!SsrestroUtil.temTabela(origem, SsrestroContas.TABELA)
         || !SsrestroUtil.temTabela(origem, SsrestroContas.TABELA_LANC)) {
            LOG.warning("[" + getNome() + "] " + SsrestroContas.TABELA + "/"
                      + SsrestroContas.TABELA_LANC + " nao existem nesta base.");
            contarInseridos(ctx, 0);
            return;
        }

        boolean temHist = SsrestroUtil.temTabela(origem, SsrestroContas.TABELA_HIST);
        if (!temHist) {
            LOG.warning("[" + getNome() + "] " + SsrestroContas.TABELA_HIST
                      + " nao existe; a direcao do titulo cai na Contas.Natureza.");
        }
        Set<String> colsContas = probeColumns(origem,
            SsrestroUtil.ORIGEM + "." + SsrestroUtil.id(SsrestroContas.TABELA));
        Set<String> colsLanc = probeColumns(origem,
            SsrestroUtil.ORIGEM + "." + SsrestroUtil.id(SsrestroContas.TABELA_LANC));
        Set<String> colsHist = temHist ? probeColumns(origem,
            SsrestroUtil.ORIGEM + "." + SsrestroUtil.id(SsrestroContas.TABELA_HIST))
            : new java.util.HashSet<String>();

        int ins = 0, ign = 0, err = 0;
        int baixados = 0, outraDirecao = 0, semFornecedor = 0, semDirecao = 0;
        double somaAberto = 0.0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(SsrestroContas.sql(colsContas, colsLanc, colsHist, temHist));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar("
              + "id_usuario, id_empresa, id_pagamento, id_planocontas, id_fornecedor, "
              + "id_contamovimento, tipo, status, documento, numero_nf, lancamento, emissao, "
              + "vencimento, parcela, valor_original, valor, valor_desc, valor_pag, data_pag, "
              + "juros_pag, multa_pag, multa, juros, agencia, conta, conciliado, numero_cheque, "
              + "numero_boleto, historico, valor_arec, obs) "
              + "VALUES (" + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
              + ID_PLANOCONTAS_PAGAR + ", ?, "
              + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', ?, ?, ?, ?, "
              + "?, ?, ?, ?, 0, 0, NULL, "
              + "0, 0, 0, 0, '', '', NULL, '', "
              + "'', ?, 0, ?)");

            while (rs.next()) {
                int direcao = SsrestroContas.direcao(rs);
                if (direcao == 0) { semDirecao++; ign++; continue; }
                if (direcao != SsrestroContas.A_PAGAR) { outraDirecao++; ign++; continue; }

                double saldo = SsrestroContas.saldo(rs);
                if (saldo <= 0.0) { baixados++; ign++; continue; }

                String codForn = SsrestroUtil.chave(SsrestroUtil.txt(rs, "fornecedor"));
                Integer idForn = codForn.isEmpty() ? null : mapaForn.get(codForn);
                if (idForn == null) { semFornecedor++; ign++; continue; }

                String codigo = SsrestroUtil.chave(SsrestroUtil.txt(rs, "codigo"));
                Date emissao    = safeGetDate(rs, "emissao");
                Date vencimento = safeGetDate(rs, "vencimento");
                Date lancamento = emissao != null ? emissao : vencimento;

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(SsrestroContas.nDocumento(rs), 20));
                    pst.setString(3, fit(SsrestroUtil.soDigitos(SsrestroUtil.txt(rs, "nf")), 12));
                    if (lancamento != null) pst.setDate(4, lancamento); else pst.setNull(4, Types.DATE);
                    pst.setString(5, dataHora(emissao, vencimento));
                    if (vencimento != null) pst.setDate(6, vencimento); else pst.setNull(6, Types.DATE);
                    pst.setString(7, fit(SsrestroContas.parcela(rs), 6));
                    pst.setDouble(8, saldo);   // valor_original
                    pst.setDouble(9, saldo);   // valor
                    pst.setString(10, fit(SsrestroContas.historico(rs), 100));
                    pst.setString(11, fit(obs(rs), 200));
                    pst.executeUpdate();
                    ins++;
                    somaAberto += saldo;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] conta codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar conta=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 1000 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo " + SsrestroContas.TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[" + getNome() + "] fora: " + baixados + " ja baixado(s) por saldo, "
               + outraDirecao + " de outra direcao, " + semFornecedor
               + " sem fornecedor migrado, " + semDirecao + " sem direcao. "
               + "Em aberto migrado: " + ins + " titulo(s), soma " + arredondar(somaAberto));
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A coluna emissao do destino é DATETIME; sem hora na origem, fecha no fim do dia. */
    private static String dataHora(Date emissao, Date vencimento) {
        Date base = emissao != null ? emissao : vencimento;
        if (base == null) base = new Date(System.currentTimeMillis());
        return base.toString() + " 23:59:59";
    }

    private static String obs(ResultSet rs) throws SQLException {
        String memo = SsrestroUtil.txt(rs, "memorando").toUpperCase();
        StringBuilder sb = new StringBuilder(SsrestroProdutoStep.MARCA);
        if (!memo.isEmpty()) sb.append(" | ").append(memo);
        return sb.toString();
    }

    private static String arredondar(double v) {
        return String.valueOf(Math.round(v * 100.0) / 100.0);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar",
                   "rollback SsrestroPagarStep");
    }
}

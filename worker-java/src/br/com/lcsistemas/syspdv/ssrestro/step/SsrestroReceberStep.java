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
 * SS RESTRO ({@code dbo.Contas} de receita, com saldo) → {@code lc_sistemas.receber}.
 *
 * <p>O critério de "em aberto" e a resolução da direção estão em {@link SsrestroContas} — leia
 * lá antes de mexer aqui, porque o pagar depende das mesmas regras.
 *
 * <p>Resumo: entra o título cuja direção é receita ({@code Históricos.Natureza = 1}, com a
 * {@code Contas.Natureza} de reserva) e cujo <b>saldo</b> ({@code ValorDaConta + acréscimos −
 * descontos − ValorPago}) é maior que zero. O {@code valor_original} é esse saldo, não o valor
 * de face — é o que resta a cobrar.
 *
 * <p><b>O título do balcão some junto com o balcão.</b> O cliente "(GERAL)" não é migrado
 * (contrato, seção 5), então o título pendurado nele é ignorado. Na base de referência isso não
 * custa nada: dos 39.746 títulos do balcão, <b>nenhum</b> tem saldo em aberto.
 *
 * <p>Título cujo cliente não casar com nenhum migrado também é ignorado e contado: não há onde
 * pendurar receita de cliente inexistente.
 */
public class SsrestroReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<String, Integer> mapaCli = (Map<String, Integer>) ctx.get("mapaClienteSsrestro");
        if (mapaCli == null) mapaCli = new HashMap<String, Integer>();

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
        int baixados = 0, outraDirecao = 0, semCliente = 0, semDirecao = 0;
        double somaAberto = 0.0;

        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(SsrestroContas.sql(colsContas, colsLanc, colsHist, temHist));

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
              + ID_PAGAMENTO_REC + ", " + ID_PLANOCONTAS_REC + ", " + ID_CONTAMOV_REC + ", "
              + ID_CONVENIO + ", "
              // 'FD' = titulo avulso (nao veio de venda migrada); documento '00' porque o campo
              // guarda o id da venda no LC, e venda nao e' migrada.
              + "'FD', 'CA', '00', ?, ?, ?, ?, ?, "
              + "?, 0, NULL, 0, 0, 0, "
              + "0, '', '', '', '', '', "
              + "?, ?)");

            while (rs.next()) {
                int direcao = SsrestroContas.direcao(rs);
                if (direcao == 0) { semDirecao++; ign++; continue; }
                if (direcao != SsrestroContas.A_RECEBER) { outraDirecao++; ign++; continue; }

                double saldo = SsrestroContas.saldo(rs);
                if (saldo <= 0.0) { baixados++; ign++; continue; }

                String codCliente = SsrestroUtil.chave(SsrestroUtil.txt(rs, "cliente"));
                Integer idCli = codCliente.isEmpty() ? null : mapaCli.get(codCliente);
                if (idCli == null) { semCliente++; ign++; continue; }

                String codigo = SsrestroUtil.chave(SsrestroUtil.txt(rs, "codigo"));
                Date emissao    = safeGetDate(rs, "emissao");
                Date vencimento = safeGetDate(rs, "vencimento");
                Date lancamento = emissao != null ? emissao : vencimento;

                try {
                    pst.setInt(1, idCli.intValue());
                    pst.setString(2, fit(SsrestroContas.nDocumento(rs), 15));
                    if (lancamento != null) pst.setDate(3, lancamento); else pst.setNull(3, Types.DATE);
                    pst.setString(4, dataHora(emissao, vencimento));
                    if (vencimento != null) pst.setDate(5, vencimento); else pst.setNull(5, Types.DATE);
                    pst.setString(6, fit(SsrestroContas.parcela(rs), 6));
                    pst.setDouble(7, saldo);
                    pst.setString(8, fit(SsrestroContas.historico(rs), 100));
                    pst.setString(9, fit(obs(rs), 200));
                    pst.executeUpdate();
                    ins++;
                    somaAberto += saldo;
                } catch (SQLException e) {
                    LOG.warning("[" + getNome() + "] conta codigo=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber conta=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 1000 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo " + SsrestroContas.TABELA + ": " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // Contrato: logar a distribuicao da coluna do WHERE que pode zerar o step.
        LOG.info("[" + getNome() + "] fora: " + baixados + " ja baixado(s) por saldo, "
               + outraDirecao + " de outra direcao, " + semCliente
               + " sem cliente migrado (inclui o balcao), " + semDirecao + " sem direcao. "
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
        String nf    = SsrestroUtil.soDigitos(SsrestroUtil.txt(rs, "nf"));
        StringBuilder sb = new StringBuilder(SsrestroProdutoStep.MARCA);
        if (!nf.isEmpty())   sb.append(" | NF ").append(nf);
        if (!memo.isEmpty()) sb.append(" | ").append(memo);
        return sb.toString();
    }

    private static String arredondar(double v) {
        return String.valueOf(Math.round(v * 100.0) / 100.0);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber",
                   "rollback SsrestroReceberStep");
    }
}

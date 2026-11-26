package br.com.lcsistemas.syspdv.uniplus.step;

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
 * UNIPLUS ({@code financeiro} com {@code tipo = 'R'}) &rarr; {@code lc_sistemas.receber}.
 *
 * <p>A regra e as evidências estão em {@link UniFinanceiroSql} — em resumo, o filtro é
 * {@code tipo='R' AND status='A' AND saldo>0} e <b>só o que o próprio UNIPLUS classifica como
 * "Receber"</b> ({@code tipodocumentofinanceiro.acao = 2}).
 *
 * <p><b>O que esse último pedaço evita.</b> Na base de referência há 9.963 títulos em aberto
 * somando R$ 308.570,38 — e <b>nenhum</b> é dívida de cliente: são recebíveis de cartão
 * ({@code acao = 20}), com a CIELO e a CEF MATRIZ no lugar do devedor. Sem o filtro por
 * {@code acao}, o cliente receberia 9.963 cobranças contra a operadora de cartão dentro do contas
 * a receber dele.
 *
 * <p><b>Migra o {@code saldo}, não o {@code valor}</b> — o comentário do próprio banco diz que
 * {@code saldo} é "saldo restante para quitação". E <b>juros e multa não viram dinheiro</b>: as
 * colunas são <i>percentuais</i> (também pelo comentário do banco), não valor realizado; o
 * realizado moraria em {@code financeirolancamento}, que está vazio. O LC recalcula.
 *
 * <p><b>LIMITAÇÃO REGISTRADA — leia antes de confiar neste step.</b> O caminho de <i>exclusão</i>
 * está provado: o step roda sobre os 9.963 títulos reais da base e corretamente não leva nenhum.
 * Mas o caminho de <i>inclusão</i> <b>nunca processou uma linha</b>: esta base não tem um único
 * título de crediário, duplicata ou cheque ({@code acao = 2} em zero linhas), e a única venda a
 * prazo do PDV está cancelada. Também não há nenhum título quitado ou excluído, então o
 * {@code status} 'Q'/'E' nunca foi exercitado. Na primeira base com crediário de verdade,
 * conferir a linha que este step loga (quantidade e soma) contra o relatório do cliente
 * <b>antes</b> de entregar.
 *
 * <p>O {@code documento} vai '00' porque no LC esse campo guarda o {@code venda.id} e só quando
 * {@code tipo = 'FV'}; aqui o título entra como 'FD' e o número de origem fica no
 * {@code n_documento}.
 */
public class UniReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        logarDistribuicao(pg);

        Object o = ctx.get(UniUtil.MAPA_CLIENTE);
        Map<String, Integer> mapaCli = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.warning("[UniReceberStep] mapa de clientes vazio — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        int ins = 0, ign = 0, err = 0, parciais = 0;
        double soma = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        String stamp = new Timestamp(System.currentTimeMillis()).toString();
        String hoje = new java.sql.Date(System.currentTimeMillis()).toString();
        try {
            st = pg.createStatement();
            rs = st.executeQuery(UniFinanceiroSql.emAberto('R', UniFinanceiroSql.ACAO_RECEBER));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, "
                + "id_vendedor, id_operador, id_pagamento, id_planocontas, id_contamovimento, "
                + "id_convenio, tipo, status, documento, n_documento, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor_rec, data_rec, juros_rec, "
                + "multa_rec, retencao_rec, valor_arec, valor_desconto, agencia, conta, "
                + "conciliado, numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?," + ID_EMPRESA + "," + ID_USUARIO + "," + ID_COBRADOR + ","
                + ID_VENDEDOR + "," + ID_OPERADOR + ", " + ID_PAGAMENTO_REC + ","
                + ID_PLANOCONTAS_REC + "," + ID_CONTAMOV_REC + "," + ID_CONVENIO
                + ", 'FD','CA','00',?, ?,?,?,?, ?,0.000,NULL,0.000,0.000,0.000, 0.000,0.000,"
                + "'','','','', '',?,?)");

            while (rs.next()) {
                String codCliente = UniUtil.txt(rs, "identidade");
                Integer idCli = mapaCli.get(codCliente);
                if (idCli == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (identidade="
                        + codCliente + ", titulo " + UniUtil.txt(rs, "id") + ")");
                    ign++; continue;
                }

                double saldo = UniUtil.clamp(rs.getDouble("saldo"));
                if (saldo <= 0) { ign++; continue; }   // cinto de seguranca: o WHERE ja' filtra
                double valor = UniUtil.clamp(rs.getDouble("valor"));
                if (saldo < valor) parciais++;

                String titulo = UniUtil.txt(rs, "id");
                String emissao = UniUtil.data(rs, "emissao");
                String vencimento = UniUtil.data(rs, "vencimento");
                if (emissao == null) emissao = vencimento != null ? vencimento : hoje;
                String parcela = UniUtil.txt(rs, "parcela");

                String obs = "UNIPLUS titulo " + titulo
                    + " | DOC " + UniUtil.txt(rs, "documento")
                    + " | " + UniUtil.txt(rs, "tipodoc")
                    + (saldo < valor ? " | PAGO PARCIAL: valor " + valor + " saldo " + saldo : "")
                    + " | " + UniUtil.txt(rs, "historico");

                try {
                    pst.setInt(1, idCli.intValue());
                    pst.setString(2, fit(titulo, 15));                      // n_documento
                    pst.setString(3, emissao);                              // lancamento
                    pst.setString(4, emissao + " 00:00:00");                // emissao
                    if (vencimento != null) pst.setString(5, vencimento);
                    else pst.setNull(5, Types.DATE);
                    pst.setString(6, fit(parcela.isEmpty() ? "1/1" : parcela + "/1", 6));
                    pst.setDouble(7, saldo);                                // valor_original
                    pst.setString(8, "Migracao UNIPLUS: " + stamp);         // historico
                    pst.setString(9, obs);
                    pst.executeUpdate();
                    ins++;
                    soma += saldo;
                } catch (SQLException e) {
                    LOG.warning("[UniReceberStep] titulo=" + titulo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber titulo=" + titulo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo financeiro: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // O numero que o operador confere contra o relatorio do cliente — ver a LIMITACAO no
        // javadoc. Na base de referencia: 0 titulos, porque os 9.963 sao de cartao.
        LOG.info("[UniReceberStep] " + ins + " titulo(s) de cliente em aberto, " + parciais
            + " pago(s) em parte, soma R$ " + Math.round(soma * 100) / 100.0
            + " (ignorados " + ign + ", erros " + err + ").");

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O que havia em aberto, por ação do tipo de documento, e quanto disso entrou. */
    private void logarDistribuicao(Connection pg) {
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery(UniFinanceiroSql.sqlDistribuicaoAcao('R'));
            while (rs.next()) {
                String acao = UniUtil.txt(rs, "acao");
                boolean entra = String.valueOf(UniFinanceiroSql.ACAO_RECEBER).equals(acao);
                LOG.info("[UniReceberStep] acao=" + acao + " (" + UniUtil.txt(rs, "descricao")
                    + "): " + rs.getInt("titulos") + " titulo(s), R$ " + rs.getDouble("saldo")
                    + (entra ? " — MIGRA" : " — fica de fora (nao e' divida de cliente)"));
            }
        } catch (SQLException e) {
            LOG.warning("[UniReceberStep] lendo distribuicao por acao: " + e.getMessage());
        } finally { close(rs); close(st); }
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

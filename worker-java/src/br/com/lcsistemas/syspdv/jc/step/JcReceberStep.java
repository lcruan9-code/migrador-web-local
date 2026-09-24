package br.com.lcsistemas.syspdv.jc.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * JC Sistemas ({@code CADCONTAS} com {@code D5} em RECEBER/RENEGOCIADA) &rarr;
 * {@code lc_sistemas.receber}.
 *
 * <p>As colunas não têm nome: {@code D2} emissão, {@code D3} vencimento, {@code D4} valor (texto
 * em pt-BR, "197,90"), {@code D5} situação, {@code D6} origem ("VENDA:0148928"), {@code D7} nome
 * do cliente, {@code D10} haver.
 *
 * <p>SCRIPT: só entra o que tem valor maior que zero; {@code n_documento} recebe o {@code D6}
 * apenas quando ele NÃO é uma venda. O cliente é encontrado pelo nome — a conta não guarda
 * código —, e quem não casa vai para o cliente 1, como manda o script.
 */
public class JcReceberStep extends StepBase {

    private static final int ID_PAGAMENTO_JC   = 6;
    private static final int ID_PLANOCONTAS_JC = 29;
    private static final int ID_CONTAMOV_JC    = 1;
    private static final int ID_CONVENIO_JC    = 1;

    /** SCRIPT: título sem cliente casado fica no cliente 1. */
    private static final int CLIENTE_PADRAO = 1;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection ms = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<String, Integer> mapaCliente =
            JcProdutoStep.mapaTexto(ctx, JcClienteStep.CHAVE_MAPA_NOME);
        String historico = "Migracao JC SISTEMAS: " + JcUtil.hoje();

        int ins = 0, ign = 0, err = 0, semCliente = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = ms.createStatement();
            rs = st.executeQuery("SELECT D2, D3, D4, D6, D7, D10 FROM dbo.CadContas "
                + "WHERE D5 IN ('RECEBER', 'RENEGOCIADA')");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber("
                + "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, "
                + "id_pagamento, id_planocontas, id_contamovimento, id_convenio, "
                + "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, "
                + "valor_original, valor_rec, data_rec, juros_rec, multa_rec, valor_arec, "
                + "valor_desconto, agencia, conta, conciliado, numero_cheque, numero_boleto, "
                + "historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_COBRADOR + ", "
                + ID_VENDEDOR + ", " + ID_OPERADOR + ", "
                + ID_PAGAMENTO_JC + ", " + ID_PLANOCONTAS_JC + ", "
                + ID_CONTAMOV_JC + ", " + ID_CONVENIO_JC + ", "
                + "'FD', 'CA', '00', ?, ?, ?, ?, '1/1', "
                + "?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, ?)");

            while (rs.next()) {
                double valor = numBR(rs, "D4");
                if (valor <= 0) { ign++; continue; }          // SCRIPT: d4 > 0.0

                String nome = JcUtil.txt(rs.getString("D7"));
                Integer idCliente = mapaCliente.get(nome.toUpperCase());
                if (idCliente == null) { semCliente++; idCliente = Integer.valueOf(CLIENTE_PADRAO); }

                String origem = JcUtil.txt(rs.getString("D6"));
                String emissao = JcUtil.data(rs, "D2");
                if (emissao == null) emissao = JcUtil.hoje();

                String obs = "Cliente: " + nome + " | Haver: " + JcUtil.txt(rs.getString("D10"));

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(origem.toUpperCase().contains("VENDA") ? "" : origem, 20));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " " + JcUtil.horaAgora());
                    pst.setString(5, JcUtil.data(rs, "D3"));
                    pst.setDouble(6, valor);
                    pst.setString(7, historico);
                    pst.setString(8, fit(obs, 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[JcReceberStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CadContas (receber): " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semCliente > 0) {
            LOG.warning("[JcReceberStep] " + semCliente
                + " titulo(s) sem cliente correspondente — foram para o cliente 1 (regra do script).");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

package br.com.lcsistemas.syspdv.shoficina.step;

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
 * SHOFICINA ({@code CONTAS} com {@code TIPO='R'}) &rarr; {@code lc_sistemas.receber}.
 *
 * <h3>O que está em aberto: {@code PAGO = 'N'}</h3>
 *
 * <p>Resultado: <b>293 títulos / R$ 67.020,66</b> nas 21.163 linhas de tipo R.
 * A justificativa completa — e por que as colunas {@code ECF_*} não servem — está em
 * {@link ShUtil#emAberto}. Em resumo, os dois outros critérios possíveis erram:
 *
 * <ul>
 *   <li>o <b>filtro do script do setor</b> ({@code ecf_dinheiro &lt; valor AND ecf_cheque &lt;
 *       valor AND …}) deixa passar <b>41 títulos já quitados</b>, R$ 18.020,00, porque quem
 *       pagou em duas formas tem cada parcela menor que o total. Um exemplo medido: o título
 *       222, de R$ 372,50, pago com R$ 6,90 em dinheiro e R$ 365,60 em cheque;</li>
 *   <li><b>{@code saldo &gt; 0}</b> (a conta dos ECF) pega 595 títulos — <b>302 a mais</b>,
 *       R$ 67.067,94, todos com {@code PAGO = 'S'}. São títulos pagos por meio que o caixa
 *       não registrou nas colunas ECF. Cobrá-los seria cobrar de quem já pagou.</li>
 * </ul>
 *
 * <p><b>O valor do título é o valor em aberto.</b> Os 293 têm as cinco colunas {@code ECF_*}
 * nulas, ou seja, <b>nenhum tem baixa parcial</b>. Por isso {@code valor_original = VALOR}
 * está certo aqui — o que não valeria se houvesse pagamento parcial.
 *
 * <p>Ligação com o cliente por {@code COD_CLIENTE → CLIENTES.CODIGO}. Medido nos títulos em
 * aberto: <b>casam 590 de 595</b> pelo critério do saldo; os que não casam apontam para
 * códigos que não existem no cadastro e são ignorados com amostra de erro.
 */
public class ShoficinaReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<Integer, Integer> mapaCli =
            (Map<Integer, Integer>) ctx.get(ShoficinaClienteStep.CHAVE_MAPA);
        if (mapaCli == null || mapaCli.isEmpty()) {
            throw new MigracaoException(getNome(),
                "O mapa de clientes esta vazio — o ClienteStep tem de rodar antes.");
        }
        String hoje = new java.text.SimpleDateFormat("dd/MM/yyyy")
            .format(new java.util.Date());

        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            // O TIPO é comparado em maiúscula por segurança: o próprio script do setor
            // escreve ora 'P', ora 'p', e um dia isso vale para o 'R' também.
            rs = st.executeQuery(
                "SELECT codigo, cod_cliente, referencia, parcela, valor, "
                + "data_docto, vencimento, observacao, obs_cob "
                + "FROM " + ShUtil.ORIGEM + ".contas "
                + "WHERE UPPER(TRIM(tipo)) = 'R' AND UPPER(TRIM(pago)) <> 'S' "
                + "ORDER BY codigo");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, "
                + "id_cobrador, id_vendedor, id_operador, id_pagamento, id_planocontas, "
                + "id_contamovimento, id_convenio, tipo, status, documento, n_documento, "
                + "lancamento, emissao, vencimento, parcela, valor_original, valor_rec, "
                + "data_rec, juros_rec, multa_rec, retencao_rec, valor_arec, valor_desconto, "
                + "agencia, conta, conciliado, numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_COBRADOR + ", "
                + ID_VENDEDOR + ", " + ID_OPERADOR + ", " + ID_PAGAMENTO_REC + ", "
                + ID_PLANOCONTAS_REC + ", " + ID_CONTAMOV_REC + ", " + ID_CONVENIO + ", "
                + "'FD', 'CA', '00', ?,?,?,?,?,?, 0.000, NULL, 0.000, 0.000, 0.000, "
                + "0.000, 0.000, '', '', '', '', '', ?, ?)");

            while (rs.next()) {
                int idTitulo = rs.getInt("codigo");
                int codCli = rs.getInt("cod_cliente");
                Integer idCliente = mapaCli.get(Integer.valueOf(codCli));
                if (idCliente == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (COD_CLIENTE="
                        + codCli + ", titulo=" + idTitulo + ")");
                    ign++; continue;
                }

                String lancamento = ShUtil.data(rs, "data_docto");
                String vencimento = ShUtil.data(rs, "vencimento");
                if (lancamento == null) lancamento = vencimento;
                if (vencimento == null) vencimento = lancamento;

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(ShUtil.txt(rs.getString("referencia")), 15));
                    pst.setString(3, lancamento);
                    pst.setString(4, lancamento == null ? null : lancamento + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(parcela(rs), 6));
                    pst.setDouble(7, numBR(rs, "valor"));
                    pst.setString(8, "Migracao SHOFICINA: " + hoje);
                    pst.setString(9, fit(observacao(rs, idTitulo), 100));
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[ShoficinaReceberStep] titulo=" + idTitulo + ": "
                        + e.getMessage());
                    guardarAmostraErro(ctx, "receber titulo=" + idTitulo + " -> "
                        + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo contas (receber): "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[ShoficinaReceberStep] " + ins + " titulos em aberto (PAGO='N') migrados; "
            + ign + " sem cliente, " + err + " com erro.");
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A origem já traz a parcela em "01/01"; quando vem vazia, o título é único. */
    static String parcela(ResultSet rs) {
        String p = ShUtil.txt(rs, "parcela");
        return p.isEmpty() ? "1/1" : p;
    }

    /** A obs do título é varchar(100): o código de origem e o que o balcão escreveu. */
    private static String observacao(ResultSet rs, int codigo) {
        StringBuilder sb = new StringBuilder("CODIGO: ").append(codigo);
        String obs = ShUtil.txt(rs, "observacao");
        String cob = ShUtil.txt(rs, "obs_cob");
        if (!obs.isEmpty()) sb.append(" | ").append(obs);
        if (!cob.isEmpty()) sb.append(" | COB: ").append(cob);
        return sb.toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

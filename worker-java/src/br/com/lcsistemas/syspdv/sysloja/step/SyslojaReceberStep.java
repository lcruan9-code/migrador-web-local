package br.com.lcsistemas.syspdv.sysloja.step;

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
 * SYS LOJA / TK2000 ({@code duplrece}) → {@code lc_sistemas.receber}.
 *
 * <p>SCRIPT: só o que está em aberto ({@code where datpag is null}) e só quando o cliente foi
 * encontrado ({@code and id_cliente is not null}) — título sem dono não entra, senão vira
 * cobrança órfã no LC. O de-para do cliente, que o script fazia com uma coluna temporária
 * ({@code update duplrece ... inner join cliente on c.numero_cartao = r.codcli}), vem do
 * mapa que o ClienteStep deixou no contexto.
 *
 * <p>Os ids fixos (pagamento 6, plano de contas 28, conta movimento 1, convênio 0) são os do
 * SCRIPT deste sistema — cada script traz os seus, e é por isso que ficam nomeados aqui em
 * vez de herdados.
 */
public class SyslojaReceberStep extends StepBase {

    /** SCRIPT: {@code id_pagamento, id_planocontas, id_contamovimento, id_convenio} = 6, 28, 1, 0. */
    private static final int ID_PAGAMENTO_SYSLOJA    = 6;
    private static final int ID_PLANOCONTAS_SYSLOJA  = 28;
    private static final int ID_CONTAMOV_SYSLOJA     = 1;
    private static final int ID_CONVENIO_SYSLOJA     = 0;

    @Override public String getNome() { return "ReceberStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Map<Integer, Integer> mapaCliente = ctx.getMapaCliente();
        String historico = "Migracao: " + SyslojaData.hoje();

        int ins = 0, ign = 0, err = 0, semCliente = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT NroDup, CodCli, DatDup, DatVen, ValDup FROM "
                + SyslojaEsquema.tabela(ctx, origem, "duplrece") + " WHERE DatPag IS NULL");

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
                + ID_PAGAMENTO_SYSLOJA + ", " + ID_PLANOCONTAS_SYSLOJA + ", "
                + ID_CONTAMOV_SYSLOJA + ", " + ID_CONVENIO_SYSLOJA + ", "
                + "'FD', 'CA', '00', ?, ?, ?, ?, '1/1', "
                + "?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, '', '', '', '', '', ?, '')");

            while (rs.next()) {
                Integer codCli = toIntOrNull(rs.getString("CodCli"));
                Integer idCliente = codCli == null ? null : mapaCliente.get(codCli);
                if (idCliente == null) { semCliente++; ign++; continue; }

                String lancamento = SyslojaData.data(rs, "DatDup");
                String vencimento = SyslojaData.data(rs, "DatVen");

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(txt(rs.getString("NroDup")), 20));
                    pst.setString(3, lancamento);
                    // SCRIPT: emissao = concat(datdup,' ',time(now()))
                    pst.setString(4, lancamento == null ? SyslojaData.agora()
                                                        : lancamento + " " + SyslojaData.horaAgora());
                    pst.setString(5, vencimento);
                    pst.setDouble(6, numBR(rs, "ValDup"));
                    pst.setString(7, historico);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SyslojaReceberStep] NroDup=" + rs.getString("NroDup") + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber NroDup=" + rs.getString("NroDup") + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo duplrece: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        if (semCliente > 0) {
            LOG.warning("[SyslojaReceberStep] " + semCliente
                + " titulo(s) em aberto sem cliente correspondente — nao migrados (regra do script).");
        }
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    static String txt(String v) { return v == null ? "" : v.trim(); }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

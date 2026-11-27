package br.com.lcsistemas.syspdv.sysala.step;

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
 * SYS ALA ({@code sys_creceber_saldo_view}) &rarr; {@code lc_sistemas.receber}.
 *
 * <p><b>Lê a VIEW da própria origem, e isso é uma decisão, não preguiça.</b> O SYS ALA define o
 * que está em aberto numa view sua, a {@code sys_creceber_saldo_view}, que faz
 * {@code saldo = round(creceber_valor, 2) − Σ(recebimentos)} e ainda exclui, em quatro
 * condições no {@code WHERE}, o título de orçamento não encerrado, o de cupom fiscal 65 e o de
 * cupom comum quando o {@code sys_setup} manda não movimentar conta, e o avulso. Reescrever
 * essas quatro condições aqui seria copiar lógica frágil que o fornecedor pode mudar — e,
 * pior, seria uma segunda opinião sobre o que o cliente já considera em aberto. Lendo a view, o
 * step concorda com o sistema por construção.
 *
 * <p><b>Prova contra o relatório do cliente (27/11/2026).</b> O cliente emitiu em 26/11/2026
 * 16:01 a "Relação de Contas a Receber - Vencidos/AVencer", 240 páginas, sem nenhum filtro. O
 * cruzamento título a título (cliente + vencimento + valor) fechou <b>7.560 de 7.560</b>:
 *
 * <table><caption>o que o relatório diz e o que este step leva</caption>
 * <tr><th>conjunto</th><th>títulos</th><th>soma</th></tr>
 * <tr><td>{@code saldo <> 0} na view</td><td>7.561</td><td>1.066.752,41</td></tr>
 * <tr><td>relatório do cliente</td><td>7.560</td><td>1.066.741,91</td></tr>
 * <tr><td>este step ({@code saldo > 0}, menos o balcão)</td><td>7.480</td><td>1.050.116,56</td></tr>
 * </table>
 *
 * <p>As três diferenças, todas explicadas:
 * <ul>
 *   <li><b>+R$ 10,50</b> — o título 178932 (cliente 3094) é o maior código da view, foi emitido
 *       em 26/11/2026 e é o único daquele dia fora do PDF (os outros 31 estão lá). Nasceu depois
 *       das 16:01 da impressão. Não é divergência, é relógio;</li>
 *   <li><b>−R$ 16,11</b> — um título de saldo negativo, que é crédito do cliente e não dívida.
 *       Fica de fora pelo {@code saldo > 0}, que é a regra da casa;</li>
 *   <li><b>−R$ 16.651,96 em 80 títulos</b> — são do cliente 1, "CONSUMIDOR", o balcão, que não
 *       migra (contrato §5). Este step loga esse número separado.</li>
 * </ul>
 *
 * <p><b>ARMADILHA, para quem for conferir:</b> o filtro {@code saldo > 0} devolve 7.560 títulos
 * <b>por coincidência</b> — tira o negativo e põe o título novo. Quem conferir só a quantidade
 * vai achar que fechou. <b>É a soma que prova.</b>
 *
 * <p><b>Vencimento é {@code creceber_dprorrogacao}, não {@code creceber_dvencimento}.</b> É a
 * data que o relatório imprime. Duas provas: o título 16203 (cliente 2482) tem 01/12/2019 no
 * vencimento e 01/01/2020 no PDF; e o corte vencido/a vencer por {@code dprorrogacao} devolve
 * R$ 862.118,35 de vencido, o número exato do rodapé. A coluna é NOT NULL e tem 0 nulos, então
 * o {@code COALESCE} com o vencimento original é cinto de segurança para outra base, não
 * necessidade desta.
 *
 * <p><b>Migra o SALDO, não o valor original</b> — medido: <b>445 títulos</b> têm pagamento
 * parcial, e a soma dos valores originais (1.171.205,75) passa a dos saldos em
 * <b>R$ 104.463,84</b>. Migrar o original cobraria esse dinheiro de novo do cliente final.
 *
 * <p><b>A "Correção" do relatório (R$ 685.543,14) não entra.</b> É juro calculado pela tela no
 * instante da emissão, com atraso chegando a 4.002 dias. O LC recalcula pelas regras dele.
 */
public class SysAlaReceberStep extends StepBase {

    /** O balcão não migra, então o título dele também não — ver {@link SysAlaClienteStep}. */
    private static final String CODIGO_BALCAO = "1";

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(SysAlaUtil.MAPA_CLIENTE);
        Map<String, Integer> mapaCli = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            throw new MigracaoException(getNome(),
                "mapa de clientes vazio — o ClienteStep precisa rodar antes do ReceberStep");
        }

        int ins = 0, ign = 0, err = 0, parciais = 0, doBalcao = 0, semCliente = 0;
        double soma = 0, somaBalcao = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        String stamp = new Timestamp(System.currentTimeMillis()).toString();
        String hoje = new java.sql.Date(System.currentTimeMillis()).toString();
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT creceber_codigo, creceber_cod_cliente, creceber_titulo,"
                + "       creceber_parc_ini, creceber_parc_fim, creceber_valor, saldo,"
                + "       creceber_ddigitado, creceber_dmovimento, creceber_dvencimento,"
                + "       creceber_dprorrogacao, creceber_numero_fatura, creceber_obs,"
                + "       crebecer_cod_forma"
                + "  FROM sys_creceber_saldo_view"
                + " WHERE saldo > 0"
                + " ORDER BY creceber_codigo");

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
                double saldo = SysAlaUtil.clamp(rs.getDouble("saldo"));
                if (saldo <= 0) { ign++; continue; }   // cinto: o WHERE da view já filtra

                String codCliente = SysAlaUtil.txt(rs, "creceber_cod_cliente");
                if (CODIGO_BALCAO.equals(codCliente)) {
                    doBalcao++; somaBalcao += saldo; ign++; continue;
                }
                Integer idCli = mapaCli.get(codCliente);
                if (idCli == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (cli_codigo="
                        + codCliente + ", titulo " + SysAlaUtil.txt(rs, "creceber_titulo") + ")");
                    semCliente++; ign++; continue;
                }

                double valor = SysAlaUtil.clamp(rs.getDouble("creceber_valor"));
                if (saldo < valor) parciais++;

                String titulo = SysAlaUtil.txt(rs, "creceber_titulo");
                String emissao = primeiraData(rs, "creceber_dmovimento", "creceber_ddigitado");
                String vencimento = primeiraData(rs, "creceber_dprorrogacao",
                                                 "creceber_dvencimento");
                if (emissao == null) emissao = vencimento != null ? vencimento : hoje;

                String obs = "SYS ALA titulo " + titulo
                    + " | CRECEBER " + SysAlaUtil.txt(rs, "creceber_codigo")
                    + " | FATURA " + SysAlaUtil.txt(rs, "creceber_numero_fatura")
                    + (saldo < valor
                        ? " | PAGO PARCIAL: valor " + valor + " saldo " + saldo : "")
                    + " | " + SysAlaUtil.txt(rs, "creceber_obs");

                try {
                    pst.setInt(1, idCli.intValue());
                    pst.setString(2, fit(titulo, 15));                       // n_documento
                    pst.setString(3, emissao);                               // lancamento
                    pst.setString(4, emissao + " 00:00:00");                 // emissao
                    if (vencimento != null) pst.setString(5, vencimento);
                    else pst.setNull(5, Types.DATE);
                    pst.setString(6, fit(parcela(rs), 6));
                    pst.setDouble(7, saldo);                                 // valor_original
                    pst.setString(8, "Migracao SYS ALA: " + stamp);          // historico
                    pst.setString(9, obs);
                    pst.executeUpdate();
                    ins++;
                    soma += saldo;
                } catch (SQLException e) {
                    LOG.warning("[SysAlaReceberStep] titulo=" + titulo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber titulo=" + titulo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) {
                    try { my.commit(); } catch (SQLException ignored) { }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo sys_creceber_saldo_view: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // É ESTA linha que o operador confere contra o relatório do cliente.
        // Esperado na base de referência: 7.480 titulos, R$ 1.050.116,56, 445 parciais.
        LOG.info("[SysAlaReceberStep] " + ins + " titulo(s) em aberto, " + parciais
            + " pago(s) em parte, soma R$ " + arredondar(soma)
            + " | balcao fora: " + doBalcao + " titulo(s), R$ " + arredondar(somaBalcao)
            + " (o cliente CONSUMIDOR nao migra — contrato §5)"
            + (semCliente > 0 ? " | SEM CLIENTE NO CADASTRO: " + semCliente : "")
            + " | erros " + err + ".");

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** A data preferida; a segunda só quando a primeira vier nula. */
    private static String primeiraData(ResultSet rs, String preferida, String alternativa) {
        String d = SysAlaUtil.data(rs, preferida);
        return d != null ? d : SysAlaUtil.data(rs, alternativa);
    }

    /**
     * {@code parc_ini/parc_fim} como o LC escreve.
     *
     * <p>Os dois são NOT NULL na origem e o relatório imprime "01/01" na esmagadora maioria —
     * crediário de mercadinho é parcela única.
     */
    private static String parcela(ResultSet rs) {
        int ini = SysAlaUtil.inteiro(rs, "creceber_parc_ini");
        int fim = SysAlaUtil.inteiro(rs, "creceber_parc_fim");
        if (ini <= 0) ini = 1;
        if (fim < ini) fim = ini;
        return ini + "/" + fim;
    }

    private static double arredondar(double v) { return Math.round(v * 100) / 100.0; }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

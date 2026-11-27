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
 * SYS ALA ({@code sys_cpagar_saldo_view}) &rarr; {@code lc_sistemas.pagar}.
 *
 * <p>Mesma arquitetura do {@link SysAlaReceberStep}: lê a view da própria origem, que faz
 * {@code saldo = round(cpagar_valor, 2) − Σ(sys_despesa)}, e migra só o que tem
 * {@code saldo > 0}. A simetria é de propósito — no SYS ALA o pagar é a imagem espelhada do
 * receber ({@code sys_cpagar}/{@code sys_despesa} contra {@code sys_creceber}/{@code sys_receita}).
 *
 * <p><b>LIMITAÇÃO GRAVE — leia antes de confiar neste step.</b> Na base de referência (medido em
 * 27/11/2026) a baixa do contas a pagar <b>não existe em lugar nenhum</b>:
 *
 * <ul>
 *   <li>{@code sys_despesa}, que é a tabela de pagamentos, tem <b>0 linhas</b>;</li>
 *   <li>{@code cpagar_status} é <b>NULL nos 17.289 títulos</b>;</li>
 *   <li>não há FK nem coluna de baixa em {@code sys_cpagar} além dessas duas, e as candidatas
 *       foram descartadas uma a uma ({@code sys_conta} com 2 linhas de caixa,
 *       {@code sys_deb_cred} com 2 linhas de cadastro, {@code sys_transferencia_conta},
 *       {@code sys_transferencia_doc}, {@code sys_cpagar_avulso} e
 *       {@code sys_apagar_areceber_status}, todas vazias);</li>
 *   <li>os <b>17.289 títulos todos</b> têm {@code cpagar_numero_faturamento} apontando para
 *       {@code sys_entrada_doc} — ou seja, o pagar deste cliente é gerado automaticamente pela
 *       entrada de mercadoria, e ele nunca deu baixa em nenhum.</li>
 * </ul>
 *
 * <p>O contraste com o receber é o que fecha o diagnóstico: <b>183.970 recebimentos</b> gravados
 * contra <b>zero</b> pagamentos. Não é dado faltando no backup, é um módulo que o cliente não
 * usa. Com isso, a view devolve <b>R$ 12.849.273,01 "em aberto"</b> numa loja cujo contas a
 * receber inteiro é R$ 1,07 milhão — seria dívida fantasma.
 *
 * <p><b>DECISÃO DO OPERADOR, 27/11/2026: migra assim mesmo.</b> A medição acima foi levada ao
 * operador, com o número e a consequência ("o cliente recebe o histórico inteiro como dívida em
 * aberto e vai ter de limpar à mão no LC"), e ele confirmou que <b>a loja tem contas a pagar de
 * verdade</b> e optou por migrar tudo em vez de deixar de fora. É escolha de negócio dele, não
 * do código.
 *
 * <p>O que o step faz com isso: <b>não recusa, mas avisa alto</b>. Quando detecta que não existe
 * nenhuma baixa registrada, escreve um aviso no log do portal dizendo que todo título que já
 * existiu está entrando como dívida, com a quantidade e a soma — para que o número apareça na
 * cara de quem acompanha a migração, e não só aqui no javadoc. A base em que o módulo de pagar
 * for usado de verdade não dispara aviso nenhum: o {@code saldo > 0} filtra sozinho.
 */
public class SysAlaPagarStep extends StepBase {

    @Override public String getNome() { return "PagarStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection pg = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.pagar");
        execIgnore(my, "ALTER TABLE lc_sistemas.pagar AUTO_INCREMENT = 1", "reset AI pagar");

        if (!temBaixaRegistrada(pg)) {
            long[] aberto = totalEmAberto(pg);
            LOG.warning("[SysAlaPagarStep] ATENCAO: a origem nao tem NENHUMA baixa de contas a"
                + " pagar (sys_despesa vazia e cpagar_status nulo em 100%), entao TODO titulo que"
                + " ja' existiu entra como divida em aberto: " + aberto[0] + " titulo(s) somando"
                + " R$ " + (aberto[1] / 100.0) + ". Migrando assim por decisao do operador"
                + " (27/11/2026), ciente de que o historico inteiro vai junto e de que a limpeza"
                + " do que ja' foi pago tera' de ser feita no LC.");
            guardarAmostraErro(ctx, "contas a pagar migrado SEM filtro de baixa: a origem nao"
                + " registra pagamento, entao os " + aberto[0] + " titulos do historico entram"
                + " como divida em aberto (R$ " + (aberto[1] / 100.0) + ")");
        }

        Object o = ctx.get(SysAlaUtil.MAPA_FORNECEDOR);
        Map<String, Integer> mapaForn = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaForn == null || mapaForn.isEmpty()) {
            throw new MigracaoException(getNome(),
                "mapa de fornecedores vazio — o FornecedorStep precisa rodar antes do PagarStep");
        }

        int ins = 0, ign = 0, err = 0, parciais = 0, semFornecedor = 0;
        double soma = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        String stamp = new Timestamp(System.currentTimeMillis()).toString();
        String hoje = new java.sql.Date(System.currentTimeMillis()).toString();
        try {
            st = pg.createStatement();
            rs = st.executeQuery(
                "SELECT cpagar_codigo, cpagar_cod_fornecedor, cpagar_titulo, cpagar_parc_ini,"
                + "       cpagar_parc_fim, cpagar_valor, saldo, cpagar_ddigitado,"
                + "       cpagar_dmovimento, cpagar_dvencimento, cpagar_dprorrogacao,"
                + "       cpagar_numero_fatura, cpagar_numero_faturamento, cpagar_obs"
                + "  FROM sys_cpagar_saldo_view"
                + " WHERE saldo > 0"
                + " ORDER BY cpagar_codigo");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_empresa, id_usuario, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, competencia, parcela, "
                + "valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, "
                + "multa, juros, agencia, conta, conciliado, numero_cheque, numero_boleto, "
                + "historico, valor_arec, obs) "
                + "VALUES (?," + ID_EMPRESA + "," + ID_USUARIO + "," + ID_PAGAMENTO_PAGAR + ","
                + ID_PLANOCONTAS_PAGAR + "," + ID_CONTAMOV_PAGAR
                + ", 'FD','CA','00',?, ?,?,?,NULL,?, ?,?,0.000,0.000,NULL, 0.000,0.000,0.000,"
                + "0.000, '','','','', '',?,0.000,?)");

            while (rs.next()) {
                double saldo = SysAlaUtil.clamp(rs.getDouble("saldo"));
                if (saldo <= 0) { ign++; continue; }

                String codForn = SysAlaUtil.txt(rs, "cpagar_cod_fornecedor");
                Integer idForn = mapaForn.get(codForn);
                if (idForn == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor no cadastro (for_codigo="
                        + codForn + ", titulo " + SysAlaUtil.txt(rs, "cpagar_titulo") + ")");
                    semFornecedor++; ign++; continue;
                }

                double valor = SysAlaUtil.clamp(rs.getDouble("cpagar_valor"));
                if (saldo < valor) parciais++;

                String titulo = SysAlaUtil.txt(rs, "cpagar_titulo");
                String emissao = primeiraData(rs, "cpagar_dmovimento", "cpagar_ddigitado");
                String vencimento = primeiraData(rs, "cpagar_dprorrogacao",
                                                 "cpagar_dvencimento");
                if (emissao == null) emissao = vencimento != null ? vencimento : hoje;

                String obs = "SYS ALA titulo " + titulo
                    + " | CPAGAR " + SysAlaUtil.txt(rs, "cpagar_codigo")
                    + " | ENTRADA " + SysAlaUtil.txt(rs, "cpagar_numero_faturamento")
                    + (saldo < valor
                        ? " | PAGO PARCIAL: valor " + valor + " saldo " + saldo : "")
                    + " | " + SysAlaUtil.txt(rs, "cpagar_obs");

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(SysAlaUtil.txt(rs, "cpagar_numero_fatura"), 12));
                    pst.setString(3, emissao);                               // lancamento
                    pst.setString(4, emissao + " 00:00:00");                 // emissao
                    if (vencimento != null) pst.setString(5, vencimento);
                    else pst.setNull(5, Types.DATE);
                    pst.setString(6, fit(parcela(rs), 6));
                    pst.setDouble(7, saldo);                                 // valor_original
                    pst.setDouble(8, saldo);                                 // valor
                    pst.setString(9, "Migracao SYS ALA: " + stamp);          // historico
                    pst.setString(10, obs);
                    pst.executeUpdate();
                    ins++;
                    soma += saldo;
                } catch (SQLException e) {
                    LOG.warning("[SysAlaPagarStep] titulo=" + titulo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar titulo=" + titulo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) {
                    try { my.commit(); } catch (SQLException ignored) { }
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(),
                "Erro lendo sys_cpagar_saldo_view: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        // A linha que o operador confere contra o relatório de contas a pagar do cliente.
        LOG.info("[SysAlaPagarStep] " + ins + " titulo(s) em aberto, " + parciais
            + " pago(s) em parte, soma R$ " + Math.round(soma * 100) / 100.0
            + (semFornecedor > 0 ? " | SEM FORNECEDOR NO CADASTRO: " + semFornecedor : "")
            + " | erros " + err + ".");

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * Existe pelo menos um pagamento registrado na origem?
     *
     * <p>Sem isso, {@code saldo = valor − 0} para todo título e a view devolve o histórico
     * inteiro como dívida em aberto. Ver a LIMITAÇÃO no javadoc da classe.
     */
    private boolean temBaixaRegistrada(Connection pg) {
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT COUNT(*) FROM sys_despesa");
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException e) {
            LOG.warning("[SysAlaPagarStep] lendo sys_despesa: " + e.getMessage());
            return false;
        } finally { close(rs); close(st); }
    }

    /** {quantidade, soma em centavos} que a view daria — só para o log da trava. */
    private long[] totalEmAberto(Connection pg) {
        Statement st = null; ResultSet rs = null;
        try {
            st = pg.createStatement();
            rs = st.executeQuery("SELECT COUNT(*) AS qt, COALESCE(SUM(saldo), 0) AS total"
                + " FROM sys_cpagar_saldo_view WHERE saldo > 0");
            if (rs.next()) {
                return new long[]{ rs.getLong("qt"), Math.round(rs.getDouble("total") * 100) };
            }
        } catch (SQLException e) {
            LOG.warning("[SysAlaPagarStep] medindo sys_cpagar_saldo_view: " + e.getMessage());
        } finally { close(rs); close(st); }
        return new long[]{ 0, 0 };
    }

    private static String primeiraData(ResultSet rs, String preferida, String alternativa) {
        String d = SysAlaUtil.data(rs, preferida);
        return d != null ? d : SysAlaUtil.data(rs, alternativa);
    }

    private static String parcela(ResultSet rs) {
        int ini = SysAlaUtil.inteiro(rs, "cpagar_parc_ini");
        int fim = SysAlaUtil.inteiro(rs, "cpagar_parc_fim");
        if (ini <= 0) ini = 1;
        if (fim < ini) fim = ini;
        return ini + "/" + fim;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

package br.com.lcsistemas.syspdv.neopdv.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * NEOPDV ({@code FLUXOCAIXA} com cliente) &rarr; {@code lc_sistemas.receber} (EM ABERTO).
 *
 * <p>A {@code FLUXOCAIXA} é o livro-caixa do NEOPDV e guarda os dois lados: o título é a
 * receber quando aponta para um cliente ({@code CODCLIENTE}) e a pagar quando aponta para um
 * fornecedor ({@code CODFORNECEDOR}) — ver {@link NeoPagarStep}. Em aberto é o que não tem
 * baixa: {@code DATAPAGTO IS NULL} (as linhas com {@code SITUACAO = 0} são justamente as
 * baixadas).
 *
 * <p><b>Título de balcão não entra.</b> O cliente vem do mapa do {@link NeoClienteStep}, que
 * pula o AO CONSUMIDOR e o cadastro de homologação de NF-e; o que sobra sem dono é ignorado
 * com amostra de erro. No banco de referência (mar/2023) <b>todos</b> os 377 títulos sem baixa
 * são vendas à vista em dinheiro lançadas no caixa para o AO CONSUMIDOR, então o resultado
 * ali é zero — não é falha, é um banco sem fiado. Ver {@link #sqlEmAberto}.
 *
 * <p>A parcela sai de {@code NUMEROPARCELA/QTDEPARCELAS}, e a descrição da origem
 * ({@code "PDV - VENDA ..."}) vai para o histórico.
 */
public class NeoReceberStep extends StepBase {

    /** Em aberto é o que não tem baixa e tem dono. */
    static final String SQL_EM_ABERTO = "DATAPAGTO IS NULL AND COALESCE(CODCLIENTE,0) > 0";

    /**
     * Venda à vista em dinheiro não é título.
     *
     * <p>O NEOPDV lança no caixa uma linha por venda do PDV e <b>não carimba a baixa nela</b>:
     * quem recebe {@code DATAPAGTO} é a linha de fechamento do dia ("PDV - VENDA DINHEIRO
     * AGRUPADO"). Olhando só o {@code DATAPAGTO}, as 377 vendas de balcão do banco de
     * referência pareceriam fiado em aberto — R$ 12.373,55 de dívida que não existe. Nos dias
     * em que a linha de fechamento existe ela bate exatamente com a soma das vendas daquele
     * dia (23/03: 5 vendas = R$ 108,62 e o agrupado R$ 108,62), o que mostra que o dinheiro já
     * entrou.
     *
     * <p>O fiado de verdade tem forma de pagamento própria — a {@code TIPOPAGTO} do NEOPDV traz
     * o código 6 FIADO, além de cheque, cartão e PIX. Por isso o corte é só no par
     * dinheiro + à vista, resolvido pela descrição e não pelo número, para sobreviver a um
     * cliente que tenha renumerado as tabelas.
     */
    static String sqlEmAberto(Integer tipoDinheiro, Integer formaAVista) {
        if (tipoDinheiro == null || formaAVista == null) return SQL_EM_ABERTO;
        return SQL_EM_ABERTO
             + " AND NOT (COALESCE(CODTIPOPAGTO,0) = " + tipoDinheiro
             + " AND COALESCE(CODFORMAPAGTO,0) = " + formaAVista + ")";
    }

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(NeoClienteStep.CHAVE_MAPA);
        Map<Integer, Integer> mapaCli = o instanceof Map ? (Map<Integer, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.warning("[NeoReceberStep] mapa de clientes vazio — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, CODCLIENTE, NUMEROPARCELA, QTDEPARCELAS, VALORLIQUIDO, "
                + "DATAVENC, DATAEMISSAO, "
                + "CAST(NUMERODOCUMENTO AS VARCHAR(20) CHARACTER SET OCTETS) AS NUMERODOCUMENTO, "
                + "CAST(DESCRICAO AS VARCHAR(100) CHARACTER SET OCTETS) AS DESCRICAO "
                + "FROM FLUXOCAIXA WHERE "
                + sqlEmAberto(codigoDe(fb, "TIPOPAGTO", "DINHEIRO"),
                              codigoDe(fb, "FORMAPAGTO", "A VISTA")));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(id_cliente, id_empresa, id_usuario, id_cobrador, "
                + "id_vendedor, id_operador, id_pagamento, id_planocontas, id_contamovimento, "
                + "id_convenio, tipo, status, documento, n_documento, lancamento, emissao, "
                + "vencimento, parcela, valor_original, valor_rec, data_rec, juros_rec, "
                + "multa_rec, retencao_rec, valor_arec, valor_desconto, agencia, conta, "
                + "conciliado, numero_cheque, numero_boleto, historico, obs) "
                + "VALUES (?, " + ID_EMPRESA + ", " + ID_USUARIO + ", " + ID_COBRADOR + ", "
                + ID_VENDEDOR + ", " + ID_OPERADOR + ", " + ID_PAGAMENTO_REC + ", "
                + ID_PLANOCONTAS_REC + ", " + ID_CONTAMOV_REC + ", 1, 'FD', 'CA', '00', "
                + "?,?,?,?,?,?, 0.000, NULL, 0.000, 0.000, 0.000, 0.000, 0.000, "
                + "'', '', '', '', '', ?, ?)");

            while (rs.next()) {
                int cod = rs.getInt("CODIGO");
                int codCli = rs.getInt("CODCLIENTE");
                Integer idCliente = mapaCli.get(Integer.valueOf(codCli));
                if (idCliente == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (CODCLIENTE="
                        + codCli + ", titulo CODIGO=" + cod + ") — balcao ou homologacao");
                    ign++; continue;
                }

                String emissao = NeoUtil.data(rs, "DATAEMISSAO", hoje);
                String vencimento = NeoUtil.data(rs, "DATAVENC", emissao);

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(octets(rs, "NUMERODOCUMENTO"), 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(parcela(rs.getInt("NUMEROPARCELA"),
                                                 rs.getInt("QTDEPARCELAS")), 6));
                    pst.setDouble(7, numBR(rs, "VALORLIQUIDO"));
                    pst.setString(8, octets(rs, "DESCRICAO"));
                    pst.setString(9, "MIGRACAO NEOPDV: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NeoReceberStep] CODIGO=" + cod + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber CODIGO=" + cod + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo FLUXOCAIXA: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /**
     * O código de uma descrição numa tabela de apoio do NEOPDV ({@code TIPOPAGTO},
     * {@code FORMAPAGTO}); {@code null} quando a tabela ou a descrição não existem — aí o
     * filtro fica só no que não tem baixa.
     */
    private Integer codigoDe(Connection fb, String tabela, String descricao) {
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT CODIGO FROM " + tabela
                + " WHERE UPPER(TRIM(DESCRICAO)) = '" + descricao + "'");
            if (rs.next()) return Integer.valueOf(rs.getInt(1));
        } catch (SQLException e) {
            LOG.warning("[NeoReceberStep] " + tabela + " indisponivel: " + e.getMessage());
        } finally { close(rs); close(st); }
        LOG.warning("[NeoReceberStep] " + tabela + " sem '" + descricao
            + "': venda a vista em dinheiro nao sera' separada do fiado.");
        return null;
    }

    /** {@code n/total}; cai para {@code n/n} quando a origem não diz quantas parcelas são. */
    static String parcela(int numero, int total) {
        int n = numero > 0 ? numero : 1;
        int t = total >= n ? total : n;
        return n + "/" + t;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

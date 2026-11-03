package br.com.lcsistemas.syspdv.nex.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NEX ({@code CP.nx1}) &rarr; {@code lc_sistemas.pagar} (contas a pagar EM ABERTO).
 *
 * <p><b>Em aberto é o que não foi baixado E ainda tem saldo.</b> O booleano {@code Baixado}
 * sozinho não basta: no banco de referência há títulos com {@code Baixado = false} e
 * {@code ValorPago = Valor} — já pagos, só sem a marca. Migrar esses faria a loja começar no LC
 * devendo o que já pagou. Dos 4.774 títulos, 12 passam pelo filtro, somando R$ 4.842,64.
 *
 * <p>O título liga ao fornecedor por {@code CP.Fornecedor}, que é o {@code ID} do cadastro de
 * cliente/fornecedor — o mesmo mapa que o {@link NexFornecedorStep} deixa no contexto. Título
 * cuja contraparte não está entre os fornecedores é ignorado com amostra de erro.
 *
 * <p>O {@code numDoc} é a linha digitável do boleto (44 dígitos); ele vai para
 * {@code numero_boleto}, e o número do documento fica com o id do título na origem.
 */
public class NexPagarStep extends StepBase {

    private static final int MAX_NUMERO_NF = 15;
    /**
     * O que cabe em {@code numero_boleto} no LC.
     *
     * <p>Era <b>20</b> até a 3.2.1_17 do LC (03/11/2026), e por isso a linha digitável de
     * <b>44 dígitos</b> do NEX não cabia e ia inteira para a observação. A coluna passou a
     * {@code varchar(60)} nessa versão, então agora ela entra no campo próprio. O desvio para a
     * obs continua aqui como rede: boleto maior que isso ainda existe (código de barras de
     * concessionária chega a 48, e há origem que grava a linha com pontuação).
     *
     * <p>Só o {@code pagar} abriu — {@code receber.numero_boleto} segue em {@code varchar(20)}.
     */
    private static final int MAX_BOLETO = 60;

    @Override public String getNome() { return "PagarStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();
        List<Map<String, Object>> titulos = NexUtil.banco(ctx).ler("CP");

        exec(my, "DELETE FROM lc_sistemas.pagar");

        Object o = ctx.get(NexUtil.MAPA_FORNECEDOR);
        Map<Integer, Integer> mapaForn = o instanceof Map
            ? (Map<Integer, Integer>) o : new HashMap<Integer, Integer>();
        if (mapaForn.isEmpty()) {
            LOG.warning("[NexPagarStep] mapa de fornecedores vazio — contas a pagar fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        String stamp = new Timestamp(System.currentTimeMillis()).toString();
        String hoje = new Date(System.currentTimeMillis()).toString();
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.pagar(id_fornecedor, id_usuario, id_empresa, "
                + "id_pagamento, id_planocontas, id_contamovimento, tipo, status, documento, "
                + "numero_nf, lancamento, emissao, vencimento, competencia, parcela, "
                + "valor_original, valor, valor_desc, valor_pag, data_pag, juros_pag, multa_pag, "
                + "multa, juros, agencia, conta, conciliado, numero_cheque, numero_boleto, "
                + "historico, valor_arec, obs) "
                + "VALUES (?, " + ID_USUARIO + ", " + ID_EMPRESA + ", " + ID_PAGAMENTO_PAGAR + ", "
                + ID_PLANOCONTAS_PAGAR + ", " + ID_CONTAMOV_PAGAR + ", 'FP', 'CA', '00', ?, "
                + "?,?,?,?,'1/1', ?,?,0.000,0.000,NULL,0.000,0.000, 0.000,0.000, "
                + "'','','','',?, ?,0.000,?)");

            for (Map<String, Object> r : titulos) {
                if (NexUtil.flag(r, "Baixado")) { ign++; continue; }
                double valor = NexUtil.num(r, "Valor");
                double pago  = NexUtil.num(r, "ValorPago");
                double saldo = valor - pago;
                if (saldo <= 0) { ign++; continue; }      // baixado sem a marca

                Integer idForn = mapaForn.get(NexUtil.inteiro(r, "Fornecedor"));
                if (idForn == null) {
                    guardarAmostraErro(ctx, "pagar sem fornecedor (CP.Fornecedor="
                        + NexUtil.txt(r, "Fornecedor") + " doc=" + NexUtil.txt(r, "numDoc") + ")");
                    ign++; continue;
                }

                String vencimento = NexUtil.txt(r, "Vencimento");
                String lancamento = NexUtil.txt(r, "Scan");
                if (lancamento.isEmpty()) lancamento = vencimento.isEmpty() ? hoje : vencimento;
                if (vencimento.isEmpty()) vencimento = lancamento;

                // numDoc e' a linha digitavel do boleto (44 digitos). Cortada, viraria um numero
                // que nao e' de nada — entao ou cabe inteira em numero_boleto, ou vai inteira
                // para a observacao. Desde a 3.2.1_17 do LC a coluna aceita 60 e os 44 cabem.
                String doc = NexUtil.digitos(NexUtil.txt(r, "numDoc"));
                String boleto = doc.length() <= MAX_BOLETO ? doc : "";
                String obs = (doc.length() > MAX_BOLETO ? "LINHA DIGITAVEL: " + doc + "\n" : "")
                    + "DESCRICAO: " + NexUtil.txt(r, "Descr")
                    + "\nCATEGORIA: " + NexUtil.txt(r, "Catg")
                    + "\nVALOR NA ORIGEM: " + String.format(java.util.Locale.US, "%.2f",
                                                            Double.valueOf(valor))
                    + "\nJA PAGO: " + String.format(java.util.Locale.US, "%.2f", Double.valueOf(pago))
                    + "\nBANCO: " + NexUtil.txt(r, "Banco")
                    + "\nMIGRACAO NEX";

                try {
                    pst.setInt(1, idForn.intValue());
                    pst.setString(2, fit(NexUtil.txt(r, "ID"), MAX_NUMERO_NF));   // numero_nf
                    pst.setString(3, lancamento);
                    pst.setString(4, lancamento + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, lancamento);                                 // competencia
                    pst.setDouble(7, saldo);                                      // valor_original
                    pst.setDouble(8, saldo);                                      // valor
                    pst.setString(9, fit(boleto, MAX_BOLETO));                    // numero_boleto
                    pst.setString(10, "Migracao NEX: " + stamp);                  // historico
                    pst.setString(11, obs);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[NexPagarStep] titulo " + NexUtil.txt(r, "ID") + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "pagar " + NexUtil.txt(r, "ID") + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err + ign) % 500 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo pagar: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.pagar", "rollback pagar");
    }
}

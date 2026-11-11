package br.com.lcsistemas.syspdv.conectpdv.step;

import br.com.lcsistemas.syspdv.step.*;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.*;
import java.util.Map;

/**
 * CONECT PDV &rarr; {@code lc_sistemas.receber}, de <b>DUAS</b> tabelas.
 *
 * <h3>O crediário do CONECT PDV não mora na CONTA</h3>
 *
 * <p>Medido na base da SEBASTIAO ELETROMOVEIS (PARAIBANO/MA) em 11/11/2026:
 * <b>{@code CONTA} tem 7 linhas</b>, somando R$ 1.148,32. É a venda a prazo avulsa. O
 * crediário de verdade está em <b>{@code PARCELAS}</b>: 1.236 linhas, 187 clientes.
 *
 * <p>Enquanto este step lia só a CONTA, a migração entregava 7 títulos e o cliente
 * reclamava de "mais de 100 em aberto" — e tinha razão.
 *
 * <h3>O fechamento com o relatório do próprio sistema</h3>
 *
 * <p>O CONECT PDV emite o "EXTRATO DE CONTAS A RECEBER POR CLIENTES". Com o filtro
 * <i>TODAS AS CONTAS A PRAZO + PARCELAMENTOS</i> ele imprime <b>190 clientes e
 * R$ 227.083,03</b>. A conta fecha no centavo:
 *
 * <pre>
 *   SUM(PARCELAS.DIVIDA) com DIVIDA &gt; 0   =  225.934,71   (187 clientes)
 * + SUM(CONTA.TOTALLINHA)                  =    1.148,32   (  7 clientes)
 * = 227.083,03                                             (190 clientes, 4 em comum)
 * </pre>
 *
 * <p>É por isso que o título sai por <b>{@code DIVIDA}</b> e não por {@code VALOR}:
 * {@code VALOR} é a parcela cheia (soma 232.640,41) e {@code DIVIDA} é o que ainda se deve.
 * Quem decide isso não é palpite meu — é o relatório que o sistema entrega ao lojista.
 *
 * <h3>Prova contra a base real (11/11/2026)</h3>
 *
 * <p>Migração completa pelo caminho de produção, <b>0 erros em 10 steps</b>:
 * <b>1.239 títulos</b> — 1.232 de PARCELAS (R$ 225.782,39) mais 7 de CONTA (R$ 1.148,32) —
 * somando <b>R$ 226.930,71</b> em <b>189 clientes</b>, com 4 ignorados. A diferença para os
 * R$ 227.083,03 do relatório é exatamente o cliente sem cadastro. Conferido contra o
 * relatório do lojista, cliente a cliente: sebastião 4.515,00 · MARIA FRANCISCA 1.391,82 ·
 * ADRIANA TEREZA 719,84 · ALANA VITÓRIA 2.668,93.
 *
 * <h3>O que fica de fora, e por quê</h3>
 *
 * <ul>
 *   <li>{@code PARCELASQUITADAS} (3.761 linhas): parcela paga muda de tabela nesta origem.</li>
 *   <li>{@code PARCELASAPAGADAS} (343) e {@code PARCELASTEMP} (12): apagadas e rascunho.
 *       Nenhuma das duas entra no total do relatório.</li>
 *   <li>{@code DIVIDA <= 0}: 2 das 1.236 linhas. Título quitado não se migra (contrato §5).</li>
 *   <li>O {@code CODCLIENTE} 0 (2 parcelas, R$ 152,32) <b>não existe no CADASTROCLIENTE</b>.
 *       O relatório do sistema o imprime como cliente "000000" sem nome; aqui ele cai em
 *       "ignorados", porque título no LC exige cliente e inventar cadastro é pior.</li>
 * </ul>
 *
 * <p>{@code CONTA.CODIGO} e {@code PARCELAS.CODCLIENTE} são o código do cliente (conferido:
 * as 7 linhas da CONTA e 186 dos 187 códigos de PARCELAS casam com CADASTROCLIENTE.CODIGO) →
 * {@code cliente.id} pelo mapa {@code ctx["mapaClienteConect"]}.
 */
@SuppressWarnings("unchecked")
public class ConectPdvReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    /** Contadores das duas origens, para o log dizer de onde veio cada título. */
    private int ins = 0, ign = 0, err = 0;
    private int insParcelas = 0, insConta = 0;
    private double somaParcelas = 0, somaConta = 0;

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        Map<Integer, Integer> mapaCli = (Map<Integer, Integer>) ctx.get("mapaClienteConect");
        if (mapaCli == null) {
            LOG.warning("[ConectPdvReceberStep] mapaClienteConect ausente — receber vazio.");
            contarInseridos(ctx, 0); return;
        }

        exec(my, "DELETE FROM lc_sistemas.receber");

        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.receber(" +
                "id_cliente, id_empresa, id_usuario, id_cobrador, id_vendedor, id_operador, " +
                "id_pagamento, id_planocontas, id_contamovimento, id_convenio, " +
                "tipo, status, documento, n_documento, lancamento, emissao, vencimento, parcela, " +
                "valor_original, valor_rec, valor_arec, historico, obs) " +
                "VALUES (?,?,?,?,?,?, ?,?,?,?, ?,?,?,?,?,?,?,?, ?,?,?,?,?)");

            migrarParcelas(ctx, fb, pst, mapaCli);
            migrarConta(ctx, fb, pst, mapaCli);
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando receber: " + e.getMessage(), e);
        } finally { close(pst); }

        LOG.info("[ConectPdvReceberStep] " + ins + " titulo(s): "
            + insParcelas + " de PARCELAS (R$ " + String.format("%.2f", somaParcelas) + ") + "
            + insConta + " de CONTA (R$ " + String.format("%.2f", somaConta) + "); "
            + ign + " ignorado(s) por cliente fora do cadastro ou parcela quitada.");

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** O crediário — a maior parte do dinheiro. */
    private void migrarParcelas(MigracaoContext ctx, Connection fb, PreparedStatement pst,
                                Map<Integer, Integer> mapaCli) throws MigracaoException {
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODCLIENTE, CLIENTE, NUMERODOCUMENTO, NUMEROPARCELA, VENCIMENTO, " +
                "DATAVENDA, HORAVENDA, VALOR, VALORRECEBIDO, DIVIDA, JUROS, ORIGEM " +
                "FROM PARCELAS ORDER BY CODCLIENTE, VENCIMENTO");

            while (rs.next()) {
                double divida = clamp(rs.getDouble("DIVIDA"));
                if (!emAberto(divida)) { ign++; continue; }

                int codCli = rs.getInt("CODCLIENTE");
                Integer idCli = mapaCli.get(codCli);
                if (idCli == null) {
                    guardarAmostraErro(ctx, "parcela de cliente fora do cadastro (codcliente="
                        + codCli + ", R$ " + String.format("%.2f", divida) + ")");
                    ign++; continue;
                }

                String obs = "PARCELAMENTO: " + s(rs.getString("ORIGEM"))
                    + " | PARCELA: " + s(rs.getString("NUMEROPARCELA"))
                    + " | VALOR: " + String.format("%.2f", clamp(rs.getDouble("VALOR")))
                    + " | RECEBIDO: " + String.format("%.2f", clamp(rs.getDouble("VALORRECEBIDO")))
                    + " | JUROS: " + String.format("%.2f", clamp(rs.getDouble("JUROS")))
                    + " | CLIENTE: " + s(rs.getString("CLIENTE"));

                boolean ok = gravar(ctx, pst, idCli,
                    s(rs.getString("NUMERODOCUMENTO")),
                    safeGetDate(rs, "DATAVENDA"), s(rs.getString("HORAVENDA")),
                    safeGetDate(rs, "VENCIMENTO"),
                    parcelaOuPadrao(rs.getString("NUMEROPARCELA")),
                    divida, obs, codCli);
                if (ok) { insParcelas++; somaParcelas += divida; }
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PARCELAS: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
    }

    /** A venda a prazo avulsa — poucas linhas, mas entram no total do relatório. */
    private void migrarConta(MigracaoContext ctx, Connection fb, PreparedStatement pst,
                             Map<Integer, Integer> mapaCli) throws MigracaoException {
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, CLIENTE, DESCRICAO, NUMEROVENDA, DATACOMPRA, HORACOMPRA, " +
                "DATAVENCIMENTO, TOTALLINHA FROM CONTA ORDER BY CODIGO");

            while (rs.next()) {
                double total = clamp(rs.getDouble("TOTALLINHA"));
                if (!emAberto(total)) { ign++; continue; }

                int codCli = rs.getInt("CODIGO");
                Integer idCli = mapaCli.get(codCli);
                if (idCli == null) { ign++; continue; }

                String obs = "COD VENDA: " + s(rs.getString("NUMEROVENDA"))
                    + " | CLIENTE: " + s(rs.getString("CLIENTE"))
                    + " | PRODUTO: " + s(rs.getString("DESCRICAO"));

                boolean ok = gravar(ctx, pst, idCli,
                    s(rs.getString("NUMEROVENDA")),
                    safeGetDate(rs, "DATACOMPRA"), s(rs.getString("HORACOMPRA")),
                    safeGetDate(rs, "DATAVENCIMENTO"),
                    "1/1", total, obs, codCli);
                if (ok) { insConta++; somaConta += total; }
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo CONTA: " + e.getMessage(), e);
        } finally { close(rs); close(st); }
    }

    /** Grava um título. Devolve false quando a linha falhou (já contada em `err`). */
    private boolean gravar(MigracaoContext ctx, PreparedStatement pst, int idCli,
                           String documento, Date data, String hora, Date vencimento,
                           String parcela, double valor, String obs, int codCli) {
        // No destino `lancamento` é DATE e `emissao` é DATETIME — não é simétrico.
        // Estes dois já estiveram TROCADOS: a string com hora ia para o lancamento e o H2
        // recusava a linha inteira ("Cannot parse DATE constant 2022-11-29 13:39:47"),
        // derrubando os títulos da base do CONNECT PDC (04/11/2026). Passar um Timestamp
        // tipado numa coluna DATE o H2 converte sozinho — é o que SGBR e os steps genéricos
        // fazem —, mas uma STRING com hora ele lê ao pé da letra.
        String dataStr = data != null ? data.toString()
                       : new Date(System.currentTimeMillis()).toString();
        String dataHoraStr = dataStr + " "
            + (hora.isEmpty() ? new Time(System.currentTimeMillis()).toString() : hora);

        try {
            pst.setInt(1, idCli);
            pst.setInt(2, ID_EMPRESA);
            pst.setInt(3, ID_USUARIO);
            pst.setInt(4, ID_COBRADOR);
            pst.setInt(5, ID_VENDEDOR);
            pst.setInt(6, ID_OPERADOR);
            pst.setInt(7, ID_PAGAMENTO_REC);
            pst.setInt(8, ID_PLANOCONTAS_REC);
            pst.setInt(9, ID_CONTAMOV_REC);
            pst.setInt(10, ID_CONVENIO);
            pst.setString(11, "FD");
            pst.setString(12, "CA");
            pst.setString(13, "00");
            pst.setString(14, fit(documento, 15));   // n_documento é varchar(15)
            pst.setString(15, dataStr);              // lancamento  DATE
            pst.setString(16, dataHoraStr);          // emissao     DATETIME
            if (vencimento != null) pst.setDate(17, vencimento); else pst.setNull(17, Types.DATE);
            pst.setString(18, fit(parcela, 6));      // parcela é varchar(6)
            pst.setDouble(19, valor);                // valor_original = o que está em aberto
            pst.setDouble(20, 0.000);                // valor_rec
            pst.setDouble(21, 0.000);                // valor_arec
            pst.setString(22, "MIGRACAO CONECT PDV: " + new Timestamp(System.currentTimeMillis()));
            pst.setString(23, fit(obs, 255));
            pst.executeUpdate();
            ins++;
            return true;
        } catch (SQLException e) {
            LOG.warning("[ConectPdvReceberStep] cliCod=" + codCli + ": " + e.getMessage());
            guardarAmostraErro(ctx, "receber cliCod=" + codCli + " → " + e.getMessage());
            err++;
            return false;
        }
    }

    /**
     * Título quitado não se migra (contrato §5). Na base medida são 2 das 1.236 parcelas.
     *
     * <p>Fica num método com nome para o teste poder fixar a regra: trocar isto por
     * {@code >= 0} encheria o LC de título de R$ 0,00 que o lojista teria de apagar à mão.
     */
    static boolean emAberto(double valor) {
        return valor > 0;
    }

    /**
     * O "3/10" do carnê. A coluna da origem é varchar(15) e a do destino varchar(6), então o
     * {@code fit} corta — mas parcela vazia vira "1/1" para não sair título sem numeração.
     */
    static String parcelaOuPadrao(String bruto) {
        String p = bruto != null ? bruto.trim() : "";
        return p.isEmpty() ? "1/1" : p;
    }

    static double clamp(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0;
        if (v > 99999999.9999 || v < -99999999.9999) return 0;
        return v;
    }

    private static String s(String v) { return v != null ? v.trim() : ""; }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback ConectPdvReceberStep");
    }
}

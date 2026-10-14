package br.com.lcsistemas.syspdv.siac.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Map;

/**
 * SIAC ({@code SACDUPR}) &rarr; {@code lc_sistemas.receber} (títulos EM ABERTO).
 *
 * <p>Em aberto é o que não tem baixa: {@code DATPAG} vazia e {@code PAGO} fora de
 * {@code 'B'}/{@code 'S'}. No banco de referência são 3.386 de 141.841 linhas —
 * R$ 332.293,78; as outras 138.455 estão baixadas com {@code PAGO = 'B'}.
 *
 * <p><b>Título de balcão não entra.</b> O dono vem do {@code FORNEC}, que apesar do nome é o
 * código do cliente, e o cliente vem do mapa do {@link SiacClienteStep}, que pula o consumidor
 * final. No banco de referência <b>todos</b> os 3.386 títulos abertos são do CONSUMIDOR — o
 * único cadastro da SACCLI —, então o resultado ali é zero. Não é falha: é um dump sem
 * cadastro de cliente.
 *
 * <p>A parcela sai do {@code DUPLICATA}, que o SIAC grava como {@code 000014/01}.
 */
public class SiacReceberStep extends StepBase {

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        Object o = ctx.get(SiacUtil.MAPA_CLIENTE);
        Map<String, Integer> mapaCli = o instanceof Map ? (Map<String, Integer>) o : null;
        if (mapaCli == null || mapaCli.isEmpty()) {
            LOG.info("[SiacReceberStep] nenhum cliente no cadastro — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        String hoje = new Date(System.currentTimeMillis()).toString();
        int ins = 0, ign = 0, err = 0;
        PreparedStatement pst = null;
        try {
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

            for (Map<String, Object> r : SiacUtil.banco(ctx).ler("SACDUPR")) {
                if (!emAberto(r)) continue;

                String codCli = SiacUtil.txt(r, "FORNEC");
                Integer idCliente = mapaCli.get(codCli);
                if (idCliente == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (cod=" + codCli
                        + ", duplicata=" + SiacUtil.txt(r, "DUPLICATA") + ") — balcao");
                    ign++; continue;
                }

                String emissao = SiacUtil.data(r, "EMISSAO");
                if (emissao == null) emissao = hoje;
                String vencimento = SiacUtil.data(r, "VENC");
                if (vencimento == null) vencimento = emissao;

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(SiacUtil.txt(r, "DUPLICATA"), 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(parcela(SiacUtil.txt(r, "DUPLICATA")), 6));
                    pst.setDouble(7, valorEmAberto(r));
                    pst.setString(8, historico(r));
                    pst.setString(9, "MIGRACAO SIAC: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SiacReceberStep] duplicata=" + SiacUtil.txt(r, "DUPLICATA")
                        + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber " + SiacUtil.txt(r, "DUPLICATA")
                        + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ex) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro gravando receber: " + e.getMessage(), e);
        } finally { close(pst); }

        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Em aberto é o que não tem baixa: sem {@code DATPAG} e com {@code PAGO} fora de B/S. */
    static boolean emAberto(Map<String, Object> r) {
        if (!SiacUtil.txt(r, "DATPAG").isEmpty()) return false;
        String pago = SiacUtil.txt(r, "PAGO").toUpperCase();
        return !"B".equals(pago) && !"S".equals(pago);
    }

    /**
     * O que ainda falta receber.
     *
     * <p>{@code VALOR} é o do título e {@code VLPAGO} o que já entrou; quando há pagamento
     * parcial, o que vai para o LC é a diferença. Se a conta der zero ou negativo, vale o
     * valor do título — melhor migrar o valor cheio do que um título de R$ 0,00.
     */
    static double valorEmAberto(Map<String, Object> r) {
        double valor = SiacUtil.num(r, "VALOR");
        double pago = SiacUtil.num(r, "VLPAGO");
        double saldo = valor - pago;
        return saldo > 0 ? saldo : valor;
    }

    /**
     * A parcela, que o SIAC guarda junto do número: {@code 000014/01} é a parcela 01.
     *
     * <p>O total não existe na linha, então sai {@code n/n} — o LC só precisa de um rótulo.
     */
    static String parcela(String duplicata) {
        String d = duplicata == null ? "" : duplicata.trim();
        int barra = d.lastIndexOf('/');
        if (barra < 0 || barra == d.length() - 1) return "1/1";
        String n = d.substring(barra + 1).replaceFirst("^0+", "");
        if (n.isEmpty() || !n.matches("[0-9]+")) return "1/1";
        return n + "/" + n;
    }

    /** O que a origem diz do título, para o histórico do LC. */
    private static String historico(Map<String, Object> r) {
        StringBuilder sb = new StringBuilder();
        String tipo = SiacUtil.txt(r, "TIPO");
        if (!tipo.isEmpty()) sb.append("TIPO ").append(tipo).append(" ");
        for (String campo : new String[]{ "OBS", "OBS1", "OBS2", "OBS3" }) {
            String v = SiacUtil.txt(r, campo);
            if (!v.isEmpty()) sb.append(v).append(" ");
        }
        return sb.toString().trim();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

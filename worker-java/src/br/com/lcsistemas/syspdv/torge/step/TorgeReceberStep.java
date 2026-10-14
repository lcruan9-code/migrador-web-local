package br.com.lcsistemas.syspdv.torge.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;
import br.com.lcsistemas.syspdv.torge.RelatorioCsv;

import java.io.File;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * TORGE (relatório de contas a receber em CSV) &rarr; {@code lc_sistemas.receber}.
 *
 * <p>Os títulos <b>não existem no SQLite</b>: o PDV local só guarda as vendas recentes do
 * terminal (184 no banco de referência, todas do mesmo dia), enquanto os títulos abertos
 * referenciam documentos muito além disso. O contas a receber só sai pelo relatório do sistema
 * online, e é de lá que ele vem.
 *
 * <p><b>O título acha o cliente pelo NOME.</b> O relatório não traz código nem CPF — só o nome
 * do cliente. Por isso o {@link TorgeClienteStep} deixa o cadastro indexado por nome
 * normalizado (sem acento, sem caixa, sem espaço repetido). No banco de referência os <b>795
 * títulos casaram com os 18 nomes do cadastro, sem sobra</b>.
 *
 * <p>O valor que vai para o LC é o <b>principal</b> (coluna VALOR), não o "A RECEBER" do
 * relatório, que já vem somado com multa e juro calculados até a data da emissão do relatório
 * — juro é coisa que o LC recalcula sozinho na hora de receber. No banco de referência são
 * R$ 10.042,23 de principal contra R$ 10.352,86 com os acréscimos.
 *
 * <p>Sem o CSV no ZIP o step migra zero e avisa — não derruba a migração.
 */
public class TorgeReceberStep extends StepBase {

    /** Colunas do relatório, conferidas no arquivo — o título não bate com o dado. */
    static final int COL_DOCUMENTO = 4;
    static final int COL_EMISSAO   = 5;
    static final int COL_CLIENTE   = 6;
    static final int COL_VENCIMENTO = 10;
    static final int COL_VALOR     = 11;

    @Override public String getNome() { return "ReceberStep"; }

    @SuppressWarnings("unchecked")
    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.receber");
        execIgnore(my, "ALTER TABLE lc_sistemas.receber AUTO_INCREMENT = 1", "reset AI receber");

        File csv = TorgeUtil.pasta(ctx).receber();
        if (csv == null) {
            LOG.warning("[TorgeReceberStep] o ZIP nao traz o relatorio de contas a receber (.csv) "
                + "— o financeiro fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }
        Object o = ctx.get(TorgeUtil.MAPA_CLIENTE);
        Map<String, Integer> porNome = o instanceof Map ? (Map<String, Integer>) o : null;
        if (porNome == null || porNome.isEmpty()) {
            LOG.warning("[TorgeReceberStep] nenhum cliente no cadastro — receber fica vazio.");
            contarInseridos(ctx, 0);
            return;
        }

        List<String[]> titulos = TorgeUtil.linhasDeTitulo(RelatorioCsv.linhas(csv));
        LOG.info("[TorgeReceberStep] " + titulos.size() + " titulo(s) no " + csv.getName() + ".");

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

            for (String[] t : titulos) {
                String nomeCliente = TorgeUtil.col(t, COL_CLIENTE);
                Integer idCliente = porNome.get(TorgeUtil.chaveNome(nomeCliente));
                if (idCliente == null) {
                    guardarAmostraErro(ctx, "receber sem cliente no cadastro (nome=\""
                        + nomeCliente + "\", documento=" + TorgeUtil.col(t, COL_DOCUMENTO) + ")");
                    ign++; continue;
                }

                String emissao = RelatorioCsv.data(TorgeUtil.col(t, COL_EMISSAO));
                if (emissao.isEmpty()) emissao = hoje;
                String vencimento = RelatorioCsv.data(TorgeUtil.col(t, COL_VENCIMENTO));
                if (vencimento.isEmpty()) vencimento = emissao;
                String documento = TorgeUtil.col(t, COL_DOCUMENTO);

                try {
                    pst.setInt(1, idCliente.intValue());
                    pst.setString(2, fit(documento, 15));
                    pst.setString(3, emissao);
                    pst.setString(4, emissao + " 00:00:00");
                    pst.setString(5, vencimento);
                    pst.setString(6, fit(parcela(documento), 6));
                    pst.setDouble(7, RelatorioCsv.dinheiro(TorgeUtil.col(t, COL_VALOR)));
                    pst.setString(8, "TORGE " + documento);
                    pst.setString(9, "MIGRACAO TORGE: " + hoje);
                    pst.executeUpdate();
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[TorgeReceberStep] documento=" + documento + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "receber " + documento + " -> " + e.getMessage());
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

    /**
     * A parcela, que o TORGE guarda no fim do documento: {@code DNF000000632-01}.
     *
     * <p>O total de parcelas não está na linha, então sai {@code n/n} — o LC só precisa do
     * rótulo.
     */
    static String parcela(String documento) {
        String d = documento == null ? "" : documento.trim();
        int traco = d.lastIndexOf('-');
        if (traco < 0 || traco == d.length() - 1) return "1/1";
        String n = d.substring(traco + 1).replaceFirst("^0+", "");
        if (n.isEmpty() || !n.matches("[0-9]+")) return "1/1";
        return n + "/" + n;
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.receber", "rollback receber");
    }
}

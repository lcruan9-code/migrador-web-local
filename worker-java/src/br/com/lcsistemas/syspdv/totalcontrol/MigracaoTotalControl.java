package br.com.lcsistemas.syspdv.totalcontrol;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.totalcontrol.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>TOTAL CONTROL / CONTROL PDV</b> — origem Firebird, destino
 * lc_sistemas.
 *
 * <p><b>É o sistema mais antigo que o worker abre: ODS 10</b>, de Firebird 1.x/InterBase. O
 * Firebird 2.5 recusa ODS abaixo de 11, e nem com erro de ODS — devolve "is not a valid
 * database", que o detector por mensagem não reconhece. Por isso o engine 1.5 entrou no
 * {@code FIREBIRD/} e o {@code EngineEmbedded} passou a rotear ODS 10 para ele.
 *
 * <p>Tabelas que interessam: {@code PRODUTOS} (produto, com unidade, grupo e fabricante
 * soltos como texto dentro dele), {@code PESSOAFISICA} + {@code PESSOAJURIDICA} (o cadastro
 * de cliente é partido por tipo de pessoa), {@code FORNECEDORES}, {@code RECEBER} e
 * {@code PAGAR}. Endereço por <b>nome</b> da cidade mais a UF — não há IBGE no sistema.
 *
 * <p><b>Aberto e baixado moram em tabelas separadas</b>: o título recebido vai para a
 * {@code BAIXARECEBER} e o pago para a {@code BAIXAPAGAR}. Estar na {@code RECEBER} ou na
 * {@code PAGAR} já é estar em aberto.
 *
 * <p><b>O que a base de referência (out/2026) tem:</b> 5.258 produtos — e só isso.
 * {@code PESSOAFISICA}, {@code PESSOAJURIDICA}, {@code FORNECEDORES} e {@code PAGAR} estão
 * vazias, e os 168.912 títulos "em aberto" da {@code RECEBER} são liquidação de cartão de
 * balcão de 2017, sem cliente nenhum. Cliente, fornecedor e financeiro foram mapeados pela
 * ESTRUTURA das tabelas e ainda não foram conferidos contra números de cliente.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.totalcontrol}.
 */
public class MigracaoTotalControl implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoTotalControl.class.getName());
    private static final String NOME = "MigracaoTotalControl";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoTotalControl(MigracaoContext ctx,
                        MigracaoEngine.ProgressListener listener,
                        CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[TOTAL CONTROL] Iniciando " + total + " steps (Firebird ODS 10 → lc_sistemas)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);

            MigracaoStep step = steps.get(i);
            String nome = step.getNome();
            stepInicio(nome, i + 1, total);
            log("[Step " + (i + 1) + "/" + total + "] " + nome + " — executando...");

            try {
                step.prepare(ctx);
                step.execute(ctx);
                ctx.getDestinoConn().commit();

                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int insR = s != null ? s.inseridos : 0;
                int ignR = s != null ? s.ignorados : 0;
                int errR = s != null ? s.erros     : 0;
                log("[Step " + (i + 1) + "/" + total + "] " + nome
                    + " — OK. inseridos=" + insR + " ignorados=" + ignR + " erros=" + errR);

                if (errR > 0) {
                    @SuppressWarnings("unchecked")
                    java.util.List<String> amostras = (java.util.List<String>) ctx.get("amostraErros_" + nome);
                    if (amostras != null && !amostras.isEmpty()) {
                        log("[Step " + (i + 1) + "/" + total + "] " + nome
                            + " — Amostra dos primeiros " + amostras.size() + " erro(s):");
                        for (String em : amostras) log("    • " + em);
                    }
                }
                stepConcluido(nome, insR, ignR, errR, true);

            } catch (MigracaoException e) {
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — FALHOU: " + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception rb) { /* ignora */ }
                step.rollback(ctx);
                stepConcluido(nome, 0, 0, 0, false);
                step.cleanup(ctx);
                throw new MigracaoException(NOME,
                    "Migração interrompida em '" + nome + "': " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }
        log("[TOTAL CONTROL] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");
        boolean comReceber    = tudo || sel.contains("RECEBER");
        boolean comPagar      = tudo || sel.contains("PAGAR");

        // O título só existe com o dono.
        if (comReceber) comCliente = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("UNIDADE"))   steps.add(new TcUnidadeStep());
        if (comProduto || sel.contains("NCM"))       steps.add(new TcNcmStep());
        if (comProduto || sel.contains("CEST"))      steps.add(new TcCestStep());
        if (comProduto || sel.contains("FABRICANTE")) steps.add(new TcFabricanteStep());
        if (comProduto || sel.contains("CATEGORIA")) steps.add(new TcCategoriaStep());
        if (comFornecedor)                           steps.add(new TcFornecedorStep());
        if (comProduto)                              steps.add(new TcProdutoStep());
        if (comCliente)                              steps.add(new TcClienteStep());
        if (comReceber)                              steps.add(new TcReceberStep());
        if (comPagar)                                steps.add(new TcPagarStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) { if (listener != null) listener.onStepInicio(n, a, t); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

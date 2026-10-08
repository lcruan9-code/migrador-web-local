package br.com.lcsistemas.syspdv.hera;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.hera.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>HERA Sistemas / Gestão Fácil</b> — origem dump MySQL
 * ({@code .sql}), destino lc_sistemas.
 *
 * <p>O dump é do MySQL-Front e <b>não traz {@code CREATE DATABASE} nem {@code USE}</b>: quem
 * cria e nomeia o schema é o {@code GerenciadorMysqlDump}, sempre como {@code hera}.
 *
 * <p>Tabelas: {@code produotos} (o nome é esse mesmo) com a tributação em {@code aliquotas},
 * os lookups em {@code grupos}, {@code subgrupos}, {@code setores} e {@code unidademedida},
 * cliente e fornecedor na mesma {@code pessoas} (separados por dois {@code bit}), e as contas
 * em {@code contasreceber} e {@code contaspagar}.
 *
 * <p>Tudo que o script do setor faz NA ORIGEM (ALTER TABLE + UPDATE com JOIN para criar
 * id_cest, id_ncm, id_fornecedor, id_categoria…) vira mapa em memória; o banco do cliente não
 * é alterado.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.hera}.
 */
public class MigracaoHera implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoHera.class.getName());
    private static final String NOME = "MigracaoHera";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoHera(MigracaoContext ctx,
                        MigracaoEngine.ProgressListener listener,
                        CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[HERA] Iniciando " + total + " steps (HERA Sistemas dump MySQL → lc_sistemas)...");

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

                MigracaoContext.StepStats st = ctx.getStats().get(nome);
                int insR = st != null ? st.inseridos : 0;
                int ignR = st != null ? st.ignorados : 0;
                int errR = st != null ? st.erros     : 0;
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
        log("[HERA] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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
        // O produto liga por id_fornecedor, o receber por cliente e o pagar por fornecedor:
        // as dependências entram junto com quem precisa delas.
        if (comProduto) comFornecedor = true;
        if (comPagar)   comFornecedor = true;
        if (comReceber) comCliente = true;

        if (comProduto || sel.contains("CEST"))         steps.add(new HeraCestStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new HeraNcmStep());
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new HeraCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new HeraSubcategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new HeraUnidadeStep());
        if (comFornecedor)                              steps.add(new HeraFornecedorStep());
        if (comProduto)                                 steps.add(new HeraProdutoStep());
        if (comCliente)                                 steps.add(new HeraClienteStep());
        if (comReceber)                                 steps.add(new HeraReceberStep());
        if (comPagar)                                   steps.add(new HeraPagarStep());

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

package br.com.lcsistemas.syspdv.pontti;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.pontti.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração PONTTI — origem <b>dump MySQL</b> (.sql restaurado num container
 * efêmero), destino lc_sistemas.
 *
 * <p>Tabelas de origem: {@code produto} (cadastro, preços e tributação numa linha só),
 * {@code categoria_produto} → categoria, {@code fornecedor} e {@code cliente}. O script do
 * setor não cobre contas a receber/pagar, e por isso elas não entram.
 *
 * <p><b>O dump não declara schema</b> — não tem {@code CREATE DATABASE} nem {@code USE} —, então
 * o worker cria o banco {@code pontti} na subida do container e é lá que as tabelas caem; as
 * consultas usam o banco padrão da conexão.
 *
 * <p>Chaves são texto de 32 caracteres ({@code produto.Id_Fornecedor → fornecedor.Id}), e a
 * cidade sai do NOME + UF, como no script. Tudo que o script faz NA ORIGEM (ALTER TABLE +
 * UPDATE com JOIN para criar unidade_id, id_categoria, cidade_id…) vira mapa em memória.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.pontti} — só StepBase e os steps compartilhados
 * de fechamento são reaproveitados.
 */
public class MigracaoPontti implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoPontti.class.getName());
    private static final String NOME = "MigracaoPontti";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoPontti(MigracaoContext ctx,
                       MigracaoEngine.ProgressListener listener,
                       CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[PONTTI] Iniciando " + total + " steps (SGF Firebird → lc_sistemas)...");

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
        log("[PONTTI] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");
        boolean comCliente    = tudo || sel.contains("CLIENTE");

        // O PRODUTO depende do FORNECEDOR (id_fornecedor).
        if (comProduto) comFornecedor = true;

        if (comProduto || sel.contains("CATEGORIA")) steps.add(new PonttiCategoriaStep());
        if (comProduto || sel.contains("UNIDADE"))   steps.add(new PonttiUnidadeStep());
        if (comProduto || sel.contains("NCM"))       steps.add(new PonttiNcmStep());
        if (comProduto || sel.contains("CEST"))      steps.add(new PonttiCestStep());
        if (comFornecedor)                           steps.add(new PonttiFornecedorStep());
        if (comProduto)                              steps.add(new PonttiProdutoStep());
        if (comCliente)                              steps.add(new PonttiClienteStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) { if (listener != null) listener.onStepInicio(n, a, t); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

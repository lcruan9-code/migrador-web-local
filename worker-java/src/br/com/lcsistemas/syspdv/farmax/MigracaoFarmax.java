package br.com.lcsistemas.syspdv.farmax;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.farmax.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração FARMAX (farmácia/drogaria) — origem <b>Firebird</b> (.FDB), destino
 * lc_sistemas.
 *
 * <p>Tabelas de origem: {@code PRODUTOS} (cadastro, preços e estoque por filial na mesma linha),
 * {@code LABORATORIOS} → fabricante, {@code CLASSES} → categoria, {@code GRUPOS} →
 * subcategoria, {@code PRINCIPIO_ATIVO} → a descrição do produto, {@code LISTA_MARCACAO} →
 * tipo do medicamento, {@code DISTRIBUIDORES} → fornecedor, {@code CLIENTES} → cliente,
 * {@code CONTAS_RECEBER} (saldo &gt; 0) → receber e {@code CONTAS_PAGAR} (status 'A', filial
 * 0/1) → pagar.
 *
 * <p>Tudo que o script faz NA ORIGEM (ALTER TABLE criando id_fabricante, id_categoria,
 * id_cidade, tipo_med, principio…; UPDATE com INNER JOIN para preencher) vira mapa em memória:
 * a origem do worker é somente-leitura.
 *
 * <p>O banco é ODS 13.1 (Firebird 5). As instalações oficiais do FB4/FB5 vêm sem SYSDBA
 * definido no banco de segurança, então a conexão pode cair no engine embedded — ver
 * {@code ConexaoFirebirdEmbedded}. Isso é do motor, não deste adaptador.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.farmax} — só StepBase e os steps compartilhados
 * de fechamento são reaproveitados.
 */
public class MigracaoFarmax implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoFarmax.class.getName());
    private static final String NOME = "MigracaoFarmax";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoFarmax(MigracaoContext ctx,
                          MigracaoEngine.ProgressListener listener,
                          CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[FARMAX] Iniciando " + total + " steps (FARMAX Firebird → lc_sistemas)...");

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
        log("[FARMAX] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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

        // Dependências: FORNECEDOR p/ PAGAR; CLIENTE p/ RECEBER
        if (comPagar)   comFornecedor = true;
        if (comReceber) comCliente    = true;

        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new FarmaxFabricanteStep());
        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new FarmaxCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new FarmaxSubcategoriaStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new FarmaxNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new FarmaxCestStep());
        if (comFornecedor)                              steps.add(new FarmaxFornecedorStep());
        if (comProduto)                                 steps.add(new FarmaxProdutoStep());
        if (comCliente)                                 steps.add(new FarmaxClienteStep());
        if (comReceber)                                 steps.add(new FarmaxReceberStep());
        if (comPagar)                                   steps.add(new FarmaxPagarStep());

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

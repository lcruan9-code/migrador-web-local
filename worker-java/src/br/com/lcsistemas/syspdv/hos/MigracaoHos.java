package br.com.lcsistemas.syspdv.hos;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.hos.step.*;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>HOS</b> (farmácia/drogaria) — origem <b>Firebird</b>
 * ({@code CADASTRO.FDB}, ODS 13 → FB 4.0), destino lc_sistemas.
 *
 * <p>O arquivo do cliente é um banco único e grande: 1.050 tabelas, 300 com dados. Só 16
 * interessam. Medido em 10/11/2026 na base da BENDITA FARMA (Biritinga/BA, empresa única):
 * PRODUTOS 65.817 · ESTOQUES 65.817 · COD_BARRAS 63.720 · CLIENTES 1.677 · FORNECE 69 ·
 * CREDIARIOS 6.858 · FIN_CONTAS_PAGAR 419 · CONVENIO e CLIENTES_CONVENIOS <b>0</b>.
 *
 * <p><b>O script do setor é MySQL contra um schema {@code hos}</b> — o setor converte a base
 * antes de rodar. Aqui se lê o Firebird direto, e três coisas que o script assume não se
 * confirmam na origem:
 * <ul>
 *   <li><b>O filtro do contas a pagar devolve zero.</b> O script filtra {@code PAGO = 'Não'};
 *       o banco grava {@code 'NÃO'} (maiúsculo, com til) e, pior, {@code PAGO} é coluna
 *       <i>calculada</i>. Ver {@link br.com.lcsistemas.syspdv.hos.step.HosPagarStep}.</li>
 *   <li><b>{@code ORIGEM_CST} não é a tributação.</b> É INTEGER e vale 0 nos 65.817 produtos.
 *       A tributação real sai de {@code PRODUTOS.ALIQUOTA} → {@code TRIBUTACAO_ICMS}.</li>
 *   <li><b>O NCM casa por código, não por texto.</b> {@code PRODUTOS.CLASSIFICACAO} é nome de
 *       categoria (BOMBONIERE, ÁGUA E BEBIDAS), não NCM: casaria 0 produtos.</li>
 * </ul>
 *
 * <p><b>Armadilha que atravessa o pacote inteiro:</b> código de produto, código de barras,
 * CEST e NCM são <b>DOUBLE</b> no Firebird. Lidos como texto viram notação científica
 * ({@code 7.896026170635E12}) e perdem dígito. Todo acesso passa por
 * {@link br.com.lcsistemas.syspdv.hos.step.HosUtil#numeroInteiro}.
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.hos}.
 */
public class MigracaoHos implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoHos.class.getName());
    private static final String NOME = "MigracaoHos";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoHos(MigracaoContext ctx,
                       MigracaoEngine.ProgressListener listener,
                       CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[HOS] Iniciando " + total + " steps (Firebird CADASTRO.FDB → lc_sistemas)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) {
                throw new MigracaoException(NOME, "Cancelado no step " + (i + 1) + "/" + total);
            }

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

                // O canal de amostras não serve só a erro: o ConvenioStep o usa para avisar
                // que a origem veio sem convênio nenhum, que é o caso desta base.
                @SuppressWarnings("unchecked")
                java.util.List<String> amostras =
                    (java.util.List<String>) ctx.get("amostraErros_" + nome);
                if (amostras != null && !amostras.isEmpty()) {
                    log("[Step " + (i + 1) + "/" + total + "] " + nome + " — avisos:");
                    for (String em : amostras) log("    • " + em);
                }
                stepConcluido(nome, insR, ignR, errR, true);

            } catch (MigracaoException e) {
                log("[Step " + (i + 1) + "/" + total + "] " + nome + " — FALHOU: "
                    + e.getMessage());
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
        log("[HOS] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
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
        // O receber liga por cliente e o pagar por fornecedor — pelo mapa que só o step de
        // cadastro monta. A dependência entra junto com quem precisa dela.
        if (comReceber) comCliente    = true;
        if (comPagar)   comFornecedor = true;

        if (comProduto || sel.contains("CATEGORIA"))    steps.add(new HosCategoriaStep());
        if (comProduto || sel.contains("SUBCATEGORIA")) steps.add(new HosSubcategoriaStep());
        if (comProduto || sel.contains("FABRICANTE"))   steps.add(new HosFabricanteStep());
        if (comProduto || sel.contains("UNIDADE"))      steps.add(new HosUnidadeStep());
        if (comProduto || sel.contains("NCM"))          steps.add(new HosNcmStep());
        if (comProduto || sel.contains("CEST"))         steps.add(new HosCestStep());
        if (comFornecedor)                              steps.add(new HosFornecedorStep());
        if (comProduto)                                 steps.add(new HosProdutoStep());
        if (comCliente)                                 steps.add(new HosClienteStep());
        // Convênio é cadastro do cliente: o vínculo precisa do mapa que o ClienteStep monta.
        if (comCliente)                                 steps.add(new HosConvenioStep());
        if (comCliente)                                 steps.add(new HosConvenioClienteStep());
        if (comReceber)                                 steps.add(new HosReceberStep());
        if (comPagar)                                   steps.add(new HosPagarStep());

        steps.add(new AjustePosMigracaoStep());
        steps.add(new AjusteGeralStep());
        if (comProduto || sel.contains("GRUPO_TRIBUTACAO")) steps.add(new GrupoTributacaoStep());

        return steps;
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String n, int a, int t) {
        if (listener != null) listener.onStepInicio(n, a, t);
    }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) {
        if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok);
    }
}

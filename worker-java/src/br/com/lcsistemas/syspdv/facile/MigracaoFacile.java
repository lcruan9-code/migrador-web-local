package br.com.lcsistemas.syspdv.facile;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.facile.step.FacileCestStep;
import br.com.lcsistemas.syspdv.facile.step.FacileCstCfopStep;
import br.com.lcsistemas.syspdv.facile.step.FacileFornecedorStep;
import br.com.lcsistemas.syspdv.facile.step.FacileNcmStep;
import br.com.lcsistemas.syspdv.facile.step.FacileProdutoStep;
import br.com.lcsistemas.syspdv.facile.step.FacileUnidadeStep;
import br.com.lcsistemas.syspdv.step.AjusteGeralStep;
import br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep;
import br.com.lcsistemas.syspdv.step.GrupoTributacaoStep;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Estratégia de migração <b>FACILE — CHS Sistemas</b> — origem Firebird
 * (ODS 12, engine 3.0), destino lc_sistemas.
 *
 * <p>Base de referência: loja de calçados e confecção em São Gonçalo/RJ, Simples Nacional,
 * banco de 113 MB medido em 07/12/2026. O cliente entregou o arquivo com extensão
 * {@code .chs}; é um Firebird comum, renomeado à mão antes de chegar aqui. <b>Não veio
 * script do setor nem relatório extraído: o próprio banco é a única fonte do mapeamento.</b>
 *
 * <p><b>Não confundir com o sistema {@code facilsistemas}</b> (Facil Sistemas), que já existe
 * no worker: outro fornecedor, ODS 13.1, 591 tabelas. Dos 12 nomes de tabela que aquele
 * pacote usa, só 4 existem aqui, e são genéricos.
 *
 * <h3>Como a origem é por dentro</h3>
 * 210 tabelas (89 não vazias), <b>zero chave estrangeira</b> — as ligações são por convenção.
 * O charset do banco é NONE e o texto é <b>Cp1252</b>; a conexão do worker já abre assim
 * ({@code ConexaoFirebirdEmbedded}), e ler como UTF-8 torceria 34 descrições de produto.
 * Valor e quantidade são {@code NUMERIC} nativo com escala, não texto pt-BR.
 *
 * <h3>Escopo, e por que ele é pequeno</h3>
 * Entram <b>produto e fornecedor</b> mais os lookups (unidade, NCM, CEST, CST/CFOP). Ficam
 * de fora, por decisão medida e não por omissão:
 * <ul>
 *   <li><b>CLIENTE:</b> a tabela {@code CLIENTES} tem <b>0 linhas</b> e nenhum dos 7.579
 *       cupons identifica comprador ({@code CAIXA.COD_CLIENTE} = 0 em todos).</li>
 *   <li><b>A RECEBER:</b> {@code TITULO_REC} tem <b>1 linha</b> — R$ 3,90, vencida em
 *       2015-07-18, apontando para um cliente que não existe. {@code REC_CONTAS} está
 *       vazia e não há fiado no caixa.</li>
 *   <li><b>A PAGAR:</b> decisão do operador em 07/12/2026. A {@code CONTAS_PAGAR} tem 352
 *       linhas e <b>apenas 5 baixas registradas em toda a sua história</b>, a última de
 *       2022-12-14; 247 das 347 "em aberto" venceram entre 2016 e 2018 (R$ 152 mil), e a
 *       loja vendeu até 2026-11-30. Não é controle de dívida, é o log das notas de compra
 *       importadas. Migrar criaria centenas de milhares em cobrança inventada.</li>
 *   <li><b>CATEGORIA, FABRICANTE e GRADE:</b> a origem não tem. Ver o javadoc do
 *       {@link FacileProdutoStep} para a evidência de cada uma.</li>
 *   <li><b>{@code MULTIPDV2} e {@code TRIBEXT}:</b> são tabelas externas apontando para
 *       {@code c:\erpchs\txt\*.txt} na máquina do cliente. Os dados não estão no arquivo
 *       entregue e o servidor recusa a leitura.</li>
 * </ul>
 *
 * <p>Isolado em {@code br.com.lcsistemas.syspdv.facile} (CONTRATO §6).
 */
public class MigracaoFacile implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoFacile.class.getName());
    private static final String NOME = "MigracaoFacile";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final CancelCheck cancelCheck;

    public MigracaoFacile(MigracaoContext ctx,
                          MigracaoEngine.ProgressListener listener,
                          CancelCheck cancelCheck) {
        this.ctx = ctx; this.listener = listener; this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[FACILE] Iniciando " + total + " steps (Firebird → lc_sistemas)...");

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
        log("[FACILE] Todos os steps concluídos. Controle retorna ao MigracaoEngine.");
    }

    private List<MigracaoStep> buildSteps() {
        Set<String> sel  = ctx.getConfig().getTabelasSelecionadas();
        boolean     tudo = !ctx.getConfig().temSelecao();
        List<MigracaoStep> steps = new ArrayList<MigracaoStep>();

        boolean comProduto    = tudo || sel.contains("PRODUTO");
        boolean comFornecedor = tudo || sel.contains("FORNECEDORES");

        // o produto aponta para o fornecedor pelo CNPJ: sem o cadastro, 3.486 produtos
        // cairiam no fornecedor PADRAO em silêncio
        if (comProduto) comFornecedor = true;

        if (comFornecedor)                            steps.add(new FacileFornecedorStep());
        if (comProduto || sel.contains("UNIDADE"))    steps.add(new FacileUnidadeStep());
        if (comProduto || sel.contains("NCM"))        steps.add(new FacileNcmStep());
        if (comProduto || sel.contains("CEST"))       steps.add(new FacileCestStep());
        if (comProduto)                               steps.add(new FacileCstCfopStep());
        if (comProduto)                               steps.add(new FacileProdutoStep());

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

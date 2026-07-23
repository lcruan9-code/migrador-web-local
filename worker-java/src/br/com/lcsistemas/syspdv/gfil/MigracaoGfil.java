package br.com.lcsistemas.syspdv.gfil;

import br.com.lcsistemas.syspdv.adaptador.AdaptadorMigracao;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.core.MigracaoStep;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.gfil.step.*;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;

/**
 * Estratégia de migração GFIL (Firebird 4, ODS 13) → lc_sistemas. Sistema ISOLADO:
 * pacote próprio {@code br.com.lcsistemas.syspdv.gfil} e steps próprios (nenhum step de
 * negócio de outro sistema é reutilizado; só o framework — StepBase, interfaces do núcleo).
 *
 * <p>PECULIARIDADE — banco travado: o GFIL remove o mapping do SYSDBA (SQLSTATE 28000). O
 * cliente envia o arquivo JÁ LIBERADO ({@code BD_BloqueadoParaGFIL.fdb}) pela ferramenta
 * oficial (sem senha do GFIL). Liberado, abre com SYSDBA/masterkey e o worker lê via Jaybird
 * (charSet=Cp1252, FB4 auto por ODS).
 *
 * <p>Mapeamentos seguem o .txt "script direto das tabelas" (fonte de verdade). Tributação =
 * {@link GfilGrupoTributacaoStep} (porte próprio da procedure NOVOGRUPOTRIB2).
 *
 * Ordem: Ncm · Unidade · Fabricante · Cest · Categoria · Produto · Cliente · Fornecedor ·
 *        Receber · Pagar · GrupoTributacao.
 */
public class MigracaoGfil implements AdaptadorMigracao {

    private static final Logger LOG = Logger.getLogger(MigracaoGfil.class.getName());
    private static final String NOME = "MigracaoGfil";

    private final MigracaoContext ctx;
    private final MigracaoEngine.ProgressListener listener;
    private final AdaptadorMigracao.CancelCheck cancelCheck;

    public MigracaoGfil(MigracaoContext ctx,
                        MigracaoEngine.ProgressListener listener,
                        AdaptadorMigracao.CancelCheck cancelCheck) {
        this.ctx         = ctx;
        this.listener    = listener;
        this.cancelCheck = cancelCheck;
    }

    @Override public String getNome() { return NOME; }

    @Override
    public void executar(Connection conn) throws Exception {
        verificarLiberado(conn);

        List<MigracaoStep> steps = buildSteps();
        int total = steps.size();
        log("[GFIL] Iniciando " + total + " steps (GFIL Firebird → MySQL)...");

        for (int i = 0; i < total; i++) {
            if (isCancelado()) throw new MigracaoException(NOME, "Cancelado no step " + (i+1) + "/" + total);

            MigracaoStep step = steps.get(i);
            String nome = step.getNome();
            stepInicio(nome, i+1, total);
            log("[Step " + (i+1) + "/" + total + "] " + nome + " — preparando...");

            try {
                step.prepare(ctx);
                log("[Step " + (i+1) + "/" + total + "] " + nome + " — executando...");
                step.execute(ctx);
                ctx.getDestinoConn().commit();

                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int ins = s != null ? s.inseridos : 0, ign = s != null ? s.ignorados : 0, errs = s != null ? s.erros : 0;
                log("[Step " + (i+1) + "/" + total + "] " + nome + " — OK. ins=" + ins + " ign=" + ign + " err=" + errs);
                stepConcluido(nome, ins, ign, errs, true);

            } catch (MigracaoException e) {
                log("[Step " + (i+1) + "/" + total + "] " + nome + " — FALHOU: " + e.getMessage());
                try { ctx.getDestinoConn().rollback(); } catch (Exception rb) {}
                step.rollback(ctx);
                MigracaoContext.StepStats s = ctx.getStats().get(nome);
                int ins = s != null ? s.inseridos : 0, ign = s != null ? s.ignorados : 0, errs = s != null ? s.erros : 0;
                stepConcluido(nome, ins, ign, errs, false);
                step.cleanup(ctx);
                throw new MigracaoException(NOME, "Migração interrompida em '" + nome + "': " + e.getMessage(), e);
            } finally {
                step.cleanup(ctx);
            }
        }
        log("[GFIL] Todos os steps concluídos.");
    }

    /** Gatekeeper: confirma que o .fdb é GFIL liberado (MON$OWNER=GFILMASTER). Não-fatal — só orienta. */
    private void verificarLiberado(Connection fb) {
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery("SELECT MON$OWNER FROM MON$DATABASE");
            String owner = rs.next() ? String.valueOf(rs.getString(1)).trim() : "";
            if ("GFILMASTER".equalsIgnoreCase(owner)) {
                log("[GFIL] Banco liberado OK (owner=GFILMASTER).");
            } else {
                log("[GFIL] AVISO: owner='" + owner + "' (esperado GFILMASTER). "
                  + "Se o arquivo ainda estiver travado pelo GFIL, envie o BD_BloqueadoParaGFIL.fdb liberado.");
            }
        } catch (Exception e) {
            log("[GFIL] AVISO: não foi possível ler MON$OWNER (" + e.getMessage() + "). Prosseguindo.");
        } finally {
            try { if (rs != null) rs.close(); } catch (Exception ignored) {}
            try { if (st != null) st.close(); } catch (Exception ignored) {}
        }
    }

    private List<MigracaoStep> buildSteps() {
        return Arrays.<MigracaoStep>asList(
            new GfilNcmStep(),
            new GfilUnidadeStep(),
            new GfilFabricanteStep(),
            new GfilCestStep(),
            new GfilCategoriaStep(),
            new GfilProdutoStep(),
            new GfilClienteStep(),
            new GfilFornecedorStep(),
            new GfilReceberStep(),
            new GfilPagarStep(),
            // Pós-processamento genérico (framework, não-específico de sistema): corrige nulos em
            // produto/cliente/fornecedor e popula tabelas de estoque — necessário ANTES do grupo de
            // tributação para o banco gerado não dar erro de nulo no sistema LC.
            new br.com.lcsistemas.syspdv.step.AjustePosMigracaoStep(),
            new br.com.lcsistemas.syspdv.step.AjusteGeralStep(),
            new GfilGrupoTributacaoStep()
        );
    }

    private boolean isCancelado() { return cancelCheck != null && cancelCheck.isCancelado(); }
    private void log(String msg) { LOG.info(msg); if (listener != null) listener.onLog(msg); }
    private void stepInicio(String nome, int atual, int total) { if (listener != null) listener.onStepInicio(nome, atual, total); }
    private void stepConcluido(String n, int ins, int ign, int err, boolean ok) { if (listener != null) listener.onStepConcluido(n, ins, ign, err, ok); }
}

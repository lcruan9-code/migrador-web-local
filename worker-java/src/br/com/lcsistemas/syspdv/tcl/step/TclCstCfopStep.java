package br.com.lcsistemas.syspdv.tcl.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;
import br.com.lcsistemas.syspdv.tcl.TclTributacao;

/**
 * TCL ERP — carrega a tributação de ICMS da origem para o contexto, antes do produto.
 *
 * <p>Toda a regra (e o porquê de não ser um de-para chumbado) está em {@link TclTributacao}.
 * Este step existe só para a leitura acontecer uma vez, e não 10.628 vezes.
 */
public class TclCstCfopStep extends StepBase {

    @Override public String getNome() { return "CstCfopStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        TclTributacao trib = TclTributacao.carregar(ctx.getOrigemConn(), ctx.getDestinoConn(), ctx);
        ctx.put("tributacaoTcl", trib);
        contarInseridos(ctx, 0);
    }
}

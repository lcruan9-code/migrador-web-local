package br.com.lcsistemas.syspdv.engine;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Migração que perdeu uma entidade inteira não pode sair como "sucesso".
 *
 * <p>O buraco era este: o step registrava os erros, o resumo escrevia "Com erros (1988)"
 * ao lado dele, e o motor terminava com <i>"Migração concluída com sucesso!"</i> assim
 * mesmo. O arquivo saía e o operador entregava.
 *
 * <p>Aconteceu em 01/11/2026 no SUPORTEWERE: um tipo trocado em duas colunas de data fez o
 * H2 recusar <b>todos</b> os 3.040 títulos (1.988 a receber, 1.052 a pagar). A base teria
 * ido ao cliente com o financeiro vazio e o carimbo de aprovada.
 *
 * <p>A regra é estreita de propósito — ver os dois últimos testes, que são o que impede
 * esta trava de reprovar migração boa dos outros 68 sistemas.
 */
class EntidadePerdidaTest {

    private static void conferir(MigracaoContext ctx) throws Throwable {
        MigracaoEngine engine = new MigracaoEngine(new MigracaoConfig());
        Method m = MigracaoEngine.class.getDeclaredMethod(
            "conferirEntidadePerdida", MigracaoContext.class);
        m.setAccessible(true);
        try {
            m.invoke(engine, ctx);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw e.getCause();
        }
    }

    private static MigracaoContext ctxCom(Object... trios) {
        MigracaoContext ctx = new MigracaoContext(new MigracaoConfig());
        for (int i = 0; i < trios.length; i += 3) {
            ctx.registrarStats((String) trios[i],
                ((Integer) trios[i + 1]).intValue(), 0,
                ((Integer) trios[i + 2]).intValue());
        }
        return ctx;
    }

    @Test
    void step_que_perdeu_tudo_reprova_a_migracao() {
        MigracaoContext ctx = ctxCom(
            "ProdutoStep", Integer.valueOf(37495), Integer.valueOf(0),
            "ReceberStep", Integer.valueOf(0),     Integer.valueOf(1988));

        MigracaoException e = assertThrows(MigracaoException.class, () -> conferir(ctx));
        assertTrue(e.getMessage().contains("ReceberStep"), "o recado tem que dizer QUAL step");
        assertTrue(e.getMessage().contains("1988"),        "e quantos registros se perderam");
    }

    @Test
    void mais_de_um_step_perdido_aparece_no_mesmo_recado() {
        // Foi exatamente o caso real: receber e pagar caíram juntos, pela mesma causa.
        MigracaoContext ctx = ctxCom(
            "ReceberStep", Integer.valueOf(0), Integer.valueOf(1988),
            "PagarStep",   Integer.valueOf(0), Integer.valueOf(1052));

        MigracaoException e = assertThrows(MigracaoException.class, () -> conferir(ctx));
        assertTrue(e.getMessage().contains("ReceberStep"));
        assertTrue(e.getMessage().contains("PagarStep"));
        assertTrue(e.getMessage().contains("3040"), "soma os dois: 1988 + 1052");
    }

    @Test
    void erro_em_algumas_linhas_continua_passando() {
        // Dado sujo da origem que não tem conserto é aviso, não reprovação — é assim que os
        // 68 sistemas já funcionam, e mudar isso quebraria migração que hoje é entregue.
        MigracaoContext ctx = ctxCom(
            "ProdutoStep", Integer.valueOf(37495), Integer.valueOf(12));
        assertDoesNotThrow(() -> conferir(ctx));
    }

    @Test
    void step_que_insere_zero_SEM_erro_e_legitimo() {
        // CstCfopStep só carrega dicionário em memória: insere nada e não erra nada.
        MigracaoContext ctx = ctxCom(
            "CstCfopStep", Integer.valueOf(0),     Integer.valueOf(0),
            "ProdutoStep", Integer.valueOf(37495), Integer.valueOf(0));
        assertDoesNotThrow(() -> conferir(ctx));
    }
}

package br.com.lcsistemas.syspdv.engine;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Repassa ao log do JOB a causa distinta dos avisos emitidos pelos steps.
 *
 * Sem isto o portal — e a MIA — recebem so' o contador. Numa migracao real do
 * syspdv o job terminou como "concluida com sucesso" com
 * {@code [ProdutoStep] ins=0 ign=0 err=42}: os 42 produtos foram recusados pela
 * MESMA causa ("Data conversion error" na aliquota), mas essa frase so' existia
 * no console do worker. Quem precisava decidir o que fazer — o usuario, ou a
 * MIA em nome dele — via o numero e nao via o motivo, e portanto nao tinha como
 * corrigir nem perguntar nada.
 *
 * Deduplica por causa normalizada (o identificador do registro muda a cada
 * linha, a causa nao) e corta em {@link #LIMITE_CAUSAS} para nao trocar um log
 * silencioso por um log inundado.
 */
final class CaptorDeCausas extends Handler {

    /** Acima disto, o padrao ja' esta' claro e o resto e' ruido. */
    private static final int LIMITE_CAUSAS = 5;

    /** A mensagem carrega o SQL inteiro no rabo; a causa esta' no comeco. */
    private static final int TAMANHO_MAXIMO = 240;

    private static final String NOME_RAIZ = "br.com.lcsistemas";

    private final Consumer<String> destino;
    private final Set<String> jaVistas = new LinkedHashSet<String>();
    private int suprimidas = 0;

    private CaptorDeCausas(Consumer<String> destino) {
        this.destino = destino;
        setLevel(Level.WARNING);
    }

    static CaptorDeCausas instalar(Consumer<String> destino) {
        CaptorDeCausas captor = new CaptorDeCausas(destino);
        Logger.getLogger(NOME_RAIZ).addHandler(captor);
        return captor;
    }

    void remover() {
        Logger raiz = Logger.getLogger(NOME_RAIZ);
        raiz.removeHandler(this);
        if (suprimidas > 0) {
            destino.accept("[Causa] ... e mais " + suprimidas
                + " aviso(s) de causa semelhante, omitidos.");
        }
    }

    @Override
    public void publish(LogRecord registro) {
        if (registro == null || registro.getLevel().intValue() < Level.WARNING.intValue()) return;
        String mensagem = registro.getMessage();
        if (mensagem == null || mensagem.isEmpty()) return;

        String resumo = encurtar(mensagem);
        // Normaliza o que varia de linha para linha (procod=1, procod=2, ...):
        // sem isso, 42 falhas identicas contariam como 42 causas distintas.
        String assinatura = resumo.replaceAll("\\d+", "N");
        if (!jaVistas.add(assinatura)) return;
        if (jaVistas.size() > LIMITE_CAUSAS) { suprimidas++; return; }
        destino.accept("[Causa] " + resumo);
    }

    private static String encurtar(String mensagem) {
        String limpa = mensagem.replace('\n', ' ').replace('\r', ' ').trim();
        int corte = limpa.indexOf("; SQL statement");
        if (corte > 0) limpa = limpa.substring(0, corte);
        if (limpa.length() > TAMANHO_MAXIMO) limpa = limpa.substring(0, TAMANHO_MAXIMO) + "...";
        return limpa;
    }

    @Override public void flush() { }
    @Override public void close() { }
}

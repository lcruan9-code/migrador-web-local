package br.com.lcsistemas.syspdv.unificador.step;

/**
 * Contadores de um step. Nada é mutado em silêncio: tudo que entra, é ignorado ou
 * falha aparece aqui e vai para o relatório de conferência.
 */
public class ContagemStep {

    private final String nome;
    private long inseridos;
    private long ignorados;
    private long erros;
    private String detalhe = "";

    public ContagemStep(String nome) { this.nome = nome; }

    public String getNome()      { return nome; }
    public long   getInseridos() { return inseridos; }
    public long   getIgnorados() { return ignorados; }
    public long   getErros()     { return erros; }
    public String getDetalhe()   { return detalhe; }

    public void inseridos(long n) { inseridos += n; }
    public void ignorados(long n) { ignorados += n; }
    public void erros(long n)     { erros     += n; }

    /** Frase curta e legível para a tela — nunca JSON cru. */
    public void detalhe(String texto) { this.detalhe = (texto == null) ? "" : texto; }

    @Override public String toString() {
        return nome + ": " + inseridos + " inserido(s), " + ignorados
             + " ignorado(s), " + erros + " erro(s)"
             + (detalhe.isEmpty() ? "" : " — " + detalhe);
    }
}

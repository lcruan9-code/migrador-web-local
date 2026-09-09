package br.com.lcsistemas.syspdv.relatorio;

/**
 * Filtro dos relatórios, montado a partir da query string.
 *
 * <p>Aceita {@code de}/{@code ate} (yyyy-MM-dd, inclusivos), {@code sistema}, {@code status},
 * {@code uf} e {@code dias} (atalho para "últimos N dias"). Parâmetro ausente ou ilegível não
 * filtra nada — relatório que silenciosamente esconde linhas por causa de uma data mal digitada é
 * pior do que relatório que mostra tudo.
 */
public final class FiltroRelatorio {

    private static final long DIA_MS = 86400000L;

    private long deMs = Long.MIN_VALUE;
    private long ateMs = Long.MAX_VALUE;
    private String sistema;
    private String status;
    private String uf;

    private FiltroRelatorio() {}

    /** Filtro vazio — aceita tudo. */
    public static FiltroRelatorio tudo() { return new FiltroRelatorio(); }

    /**
     * Monta a partir da query string crua (pode ser null).
     *
     * @param leitor função que devolve o valor de um parâmetro (o mesmo queryParam do AppWorker)
     */
    public static FiltroRelatorio daQuery(Leitor leitor) {
        FiltroRelatorio f = new FiltroRelatorio();
        f.sistema = normal(leitor.valor("sistema"));
        f.status  = normal(leitor.valor("status"));
        f.uf      = normal(leitor.valor("uf"));

        Integer dias = inteiro(leitor.valor("dias"));
        if (dias != null && dias > 0) {
            f.deMs = hoje0h() - (dias - 1L) * DIA_MS;   // "7 dias" inclui hoje
        }
        Long de = dataInicioDoDia(leitor.valor("de"));
        if (de != null) f.deMs = de.longValue();
        Long ate = dataInicioDoDia(leitor.valor("ate"));
        if (ate != null) f.ateMs = ate.longValue() + DIA_MS - 1;   // até o fim do dia
        return f;
    }

    public boolean aceita(RegistroMigracao r) {
        if (r == null) return false;
        long t = r.inicioMs();
        if (t < deMs || t > ateMs) return false;
        if (sistema != null && !sistema.equalsIgnoreCase(nz(r.sistema()))) return false;
        if (status  != null && !status.equalsIgnoreCase(nz(r.status())))   return false;
        if (uf      != null && !uf.equalsIgnoreCase(nz(r.uf())))           return false;
        return true;
    }

    public String sistema() { return sistema; }
    public String status()  { return status; }
    public String uf()      { return uf; }
    public long   deMs()    { return deMs; }
    public long   ateMs()   { return ateMs; }

    /** Descrição do período para o cabeçalho do relatório exportado. */
    public String descricaoPeriodo() {
        java.text.SimpleDateFormat d = new java.text.SimpleDateFormat("dd/MM/yyyy");
        boolean temDe = deMs != Long.MIN_VALUE, temAte = ateMs != Long.MAX_VALUE;
        if (!temDe && !temAte) return "todo o histórico";
        if (temDe && temAte)   return d.format(new java.util.Date(deMs)) + " a " + d.format(new java.util.Date(ateMs));
        if (temDe)             return "a partir de " + d.format(new java.util.Date(deMs));
        return "até " + d.format(new java.util.Date(ateMs));
    }

    // ── apoio ────────────────────────────────────────────────────────────────

    /** Só para não acoplar o filtro ao HttpExchange. */
    public interface Leitor { String valor(String chave); }

    private static String normal(String v) {
        if (v == null) return null;
        String t = v.trim();
        return (t.isEmpty() || "todos".equalsIgnoreCase(t) || "*".equals(t)) ? null : t;
    }

    private static String nz(String v) { return v == null ? "" : v; }

    private static Integer inteiro(String v) {
        if (v == null) return null;
        try { return Integer.valueOf(v.trim()); } catch (NumberFormatException e) { return null; }
    }

    private static Long dataInicioDoDia(String iso) {
        if (iso == null || iso.trim().isEmpty()) return null;
        try {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd");
            f.setLenient(false);
            java.util.Calendar c = java.util.Calendar.getInstance();
            c.setTime(f.parse(iso.trim()));
            zerarHora(c);
            return Long.valueOf(c.getTimeInMillis());
        } catch (Exception e) {
            return null;   // data ilegível não filtra
        }
    }

    private static long hoje0h() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        zerarHora(c);
        return c.getTimeInMillis();
    }

    private static void zerarHora(java.util.Calendar c) {
        c.set(java.util.Calendar.HOUR_OF_DAY, 0);
        c.set(java.util.Calendar.MINUTE, 0);
        c.set(java.util.Calendar.SECOND, 0);
        c.set(java.util.Calendar.MILLISECOND, 0);
    }
}

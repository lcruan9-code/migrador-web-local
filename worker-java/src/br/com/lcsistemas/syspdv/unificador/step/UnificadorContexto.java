package br.com.lcsistemas.syspdv.unificador.step;

import br.com.lcsistemas.syspdv.firebird.GerenciadorFirebird.LogCallback;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Estado de UMA filial sendo unificada dentro da matriz.
 *
 * Vive por filial, não por rodada: os steps rodam uma vez por filial, em sequência,
 * contra a matriz que vai crescendo. O que atravessa filiais (o catálogo já
 * ampliado) está no banco, não aqui.
 */
public class UnificadorContexto {

    /** A empresa 1 é a matriz — dona do cadastro unificado. */
    public static final int ID_EMPRESA_MATRIZ = 1;

    /** Padrões do LC usados quando a referência da filial não atravessa. */
    public static final int ID_USUARIO_PADRAO        = 1;
    public static final int ID_FORNECEDOR_PADRAO     = 1;
    public static final int ID_NATOP_AJUSTE_ENTRADA  = 13;  // AJUSTE POR CORRECAO DE DIVERGENCIA (ENTRADA)

    private final Connection conn;
    private final String     schemaMatriz;
    private final String     schemaFilial;
    private final int        idEmpresaDestino;
    private final int        idLocalEstoque;
    private final boolean    mesmaEmpresa;
    private final boolean    dedupProdutoPorNome;
    private final Set<String> tabelas;
    private final LogCallback log;

    /** Contadores por step, na ordem em que os steps rodaram. */
    private final Map<String, ContagemStep> contagens =
            new LinkedHashMap<String, ContagemStep>();

    /** Amostra de erros por linha — no máximo AMOSTRA_MAX, para não inundar o relatório. */
    public static final int AMOSTRA_MAX = 20;
    private final List<String> amostraErros = new ArrayList<String>();

    public UnificadorContexto(Connection conn, String schemaMatriz, String schemaFilial,
                              int idEmpresaDestino, int idLocalEstoque, boolean mesmaEmpresa,
                              boolean dedupProdutoPorNome, Set<String> tabelas,
                              LogCallback log) {
        this.conn                = conn;
        this.schemaMatriz        = schemaMatriz;
        this.schemaFilial        = schemaFilial;
        this.idEmpresaDestino    = idEmpresaDestino;
        this.idLocalEstoque      = idLocalEstoque;
        this.mesmaEmpresa        = mesmaEmpresa;
        this.dedupProdutoPorNome = dedupProdutoPorNome;
        this.tabelas             = tabelas;
        this.log                 = (log != null) ? log : msg -> {};
    }

    public Connection getConn()             { return conn; }
    public String  getSchemaMatriz()        { return schemaMatriz; }

    /**
     * true se a matriz tem a tabela de referência pedida.
     *
     * <p>Um banco LC inteiro tem todas; a SAÍDA de uma migração
     * ({@code TabelasParaImportacao.sql}) leva só as tabelas de entrega — nela não existem
     * {@code cfop}, {@code pagamento} nem {@code nutricional}, que nascem com o LC na
     * instalação. Quem monta SQL contra essas tabelas precisa perguntar antes: consultar uma
     * tabela ausente derruba o step inteiro ("Table 'matriz.cfop' doesn't exist").
     */
    public boolean temTabelaNaMatriz(String tabela) {
        String sql = "SELECT COUNT(*) FROM information_schema.tables "
                   + "WHERE table_schema = ? AND table_name = ?";
        try (java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, schemaMatriz);
            ps.setString(2, tabela);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        } catch (java.sql.SQLException e) {
            // Sem resposta do banco, o caminho seguro é o de sempre: conferir na matriz.
            return true;
        }
    }
    public String  getSchemaFilial()        { return schemaFilial; }
    public int     getIdEmpresaDestino()    { return idEmpresaDestino; }
    public int     getIdLocalEstoque()      { return idLocalEstoque; }
    public boolean isDedupProdutoPorNome()  { return dedupProdutoPorNome; }

    /**
     * Verdadeiro quando as duas cargas são da MESMA empresa, e não matriz + filial.
     *
     * <p>Acontece na unificação de duas SAÍDAS DE MIGRAÇÃO: o cliente migrou a mesma loja
     * duas vezes (sistemas diferentes, ou um complemento) e quer um arquivo só. Nesse caso
     * não há empresa nova para alocar — tudo entra na empresa 1, local 1, que já tem o
     * movimento da primeira carga. Estoque e títulos então <b>somam</b> no que já está lá,
     * em vez de exigirem um destino vazio.
     *
     * <p>Em matriz + filial continua falso: cada loja tem sua empresa, e um destino com
     * movimento é sinal de carga repetida — erro que precisa travar.
     */
    public boolean isMesmaEmpresa()         { return mesmaEmpresa; }

    /**
     * Escopo escolhido pelo operador. Conjunto vazio (ou nulo) significa "tudo" —
     * mesmo contrato de {@code MigracaoConfig.temSelecao()} na migração normal.
     *
     * Os apelidos existem porque a tela manda os nomes do catálogo de grupos
     * (`FORNECEDORES` no plural, `ESTOQUE_SALDO`/`AJUSTE_ESTOQUE` no estoque) e o
     * step pergunta pelo nome da entidade. Sem isso o step de fornecedor não
     * rodaria nunca — e ficaria sem gravar em silêncio.
     */
    public boolean quer(String tabela) {
        if (tabelas == null || tabelas.isEmpty()) return true;
        if (tabelas.contains(tabela)) return true;
        for (String apelido : apelidos(tabela)) {
            if (tabelas.contains(apelido)) return true;
        }
        return false;
    }

    private static String[] apelidos(String tabela) {
        if ("FORNECEDOR".equals(tabela)) return new String[]{ "FORNECEDORES" };
        if ("ESTOQUE".equals(tabela))    return new String[]{ "ESTOQUE_SALDO", "AJUSTE_ESTOQUE" };
        return new String[0];
    }

    public void log(String msg) { log.log(msg); }

    public ContagemStep contagem(String step) {
        ContagemStep c = contagens.get(step);
        if (c == null) { c = new ContagemStep(step); contagens.put(step, c); }
        return c;
    }

    public Map<String, ContagemStep> getContagens() {
        return Collections.unmodifiableMap(contagens);
    }

    /** Guarda uma amostra do erro de uma linha. Nunca deixa o erro passar em branco. */
    public void guardarAmostraErro(String step, String msg) {
        if (amostraErros.size() < AMOSTRA_MAX) {
            amostraErros.add("[" + step + "] " + msg);
        }
    }

    public List<String> getAmostraErros() {
        return Collections.unmodifiableList(amostraErros);
    }
}

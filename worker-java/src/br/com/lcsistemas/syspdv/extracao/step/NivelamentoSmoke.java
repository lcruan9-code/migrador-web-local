package br.com.lcsistemas.syspdv.extracao.step;

/**
 * Fixa o defeito real da extração do FELY MOTOS (09/09/2026):
 * {@code Falha no step Estoque: Unknown column 'id_naturezaoperacao' in 'field list'}.
 *
 * <p>O backup do cliente era de uma versão anterior à existência da coluna. O
 * {@link NivelamentoStep} tem de encontrar essa coluna no espelho do schema atual
 * ({@code banco_novo.sql}) e produzir um {@code ADD COLUMN} que o MySQL aceite numa tabela que
 * <b>já tem linhas</b> — é aí que mora a armadilha: {@code NOT NULL} sem {@code DEFAULT} é
 * recusado em modo estrito, e {@code TEXT} não aceita {@code DEFAULT} nenhum.
 *
 * <p>Roda sem banco e sem Docker: o que se testa aqui é a leitura do espelho e a forma do DDL.
 */
public class NivelamentoSmoke {

    private static int falhas = 0;

    public static void main(String[] args) throws Exception {
        colunaDoDefeitoRealEhEncontrada();
        declaracaoSobreviveEmTabelaComLinhas();
        linhaDeChaveNaoViraColuna();
        nomeDaTabelaEhLido();
        todasAsTabelasDaExtracaoExistemNoEspelho();

        System.out.println(falhas == 0
            ? "\nSMOKE OK — nivelamento de schema antigo conforme.\n"
            : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    /** O caso do job: a coluna existe no espelho e o step sabe montar o ADD COLUMN dela. */
    private static void colunaDoDefeitoRealEhEncontrada() throws Exception {
        System.out.println("=== 1) id_naturezaoperacao (a coluna que derrubou o job) ===");
        String decl = declaracaoNoEspelho("estoque", "id_naturezaoperacao");
        check(decl != null, "estoque.id_naturezaoperacao está no banco_novo.sql");
        if (decl == null) return;
        System.out.println("       declaração: " + decl);
        check(decl.toUpperCase().startsWith("INT"), "é coluna inteira, como o step assume");
        check(!decl.toUpperCase().contains("AUTO_INCREMENT"), "AUTO_INCREMENT foi removido");
        check(!decl.toUpperCase().contains("NOT NULL") || decl.toUpperCase().contains("DEFAULT"),
              "NOT NULL só passa acompanhado de DEFAULT — senão o ALTER falha com linhas na tabela");

        // as outras tabelas do trio de estoque usam a mesma coluna
        check(declaracaoNoEspelho("ajusteestoque", "id_naturezaoperacao") != null,
              "ajusteestoque.id_naturezaoperacao também é suprida");
    }

    /** Toda coluna do espelho tem de gerar DDL aplicável numa tabela que já tem dado. */
    private static void declaracaoSobreviveEmTabelaComLinhas() {
        System.out.println("\n=== 2) forma do DDL ===");
        String[] entrada = {
            "`id_naturezaoperacao` int(11) NOT NULL,",
            "`obs` text NOT NULL,",
            "`preco_venda` decimal(18,4) NOT NULL,",
            "`nome` varchar(80) NOT NULL,",
            "`data_hora` datetime NOT NULL,",
            "`id` int(11) NOT NULL AUTO_INCREMENT,",
        };
        for (String linha : entrada) {
            String[] col = NivelamentoStep.colunaDaLinha(linha);
            check(col != null, "linha lida: " + linha.trim());
            if (col == null) continue;
            String up = col[1].toUpperCase();
            boolean seguro = !up.contains("NOT NULL") || up.contains("DEFAULT");
            check(seguro, "  " + col[0] + " → " + col[1]);
            check(!up.contains("AUTO_INCREMENT"), "  " + col[0] + " sem AUTO_INCREMENT");
        }
        // TEXT não aceita DEFAULT: a saída tem de abrir mão do NOT NULL, não inventar default
        String[] texto = NivelamentoStep.colunaDaLinha("`obs` text NOT NULL,");
        check(texto != null && !texto[1].toUpperCase().contains("DEFAULT"),
              "TEXT não recebe DEFAULT (o MySQL recusaria)");
        check(texto != null && !texto[1].toUpperCase().contains("NOT NULL"),
              "TEXT vira nulável em vez de quebrar o ALTER");
    }

    private static void linhaDeChaveNaoViraColuna() {
        System.out.println("\n=== 3) chave e índice não são coluna ===");
        String[] naoSaoColuna = {
            "PRIMARY KEY (`id`),",
            "KEY `idx_produto` (`id_produto`),",
            "UNIQUE KEY `uk_codigo` (`codigo`),",
            "CONSTRAINT `fk_x` FOREIGN KEY (`id_produto`) REFERENCES `produto` (`id`)",
        };
        for (String l : naoSaoColuna) {
            check(NivelamentoStep.colunaDaLinha(l) == null, "ignorada: " + l.trim());
        }
    }

    private static void nomeDaTabelaEhLido() {
        System.out.println("\n=== 4) nome da tabela ===");
        check("produto".equals(NivelamentoStep.nomeDoCreateTable("CREATE TABLE `produto` (")),
              "com acento grave");
        check("estoque".equals(NivelamentoStep.nomeDoCreateTable("CREATE TABLE IF NOT EXISTS estoque (")),
              "sem acento grave e com IF NOT EXISTS");
        check(NivelamentoStep.nomeDoCreateTable("INSERT INTO produto VALUES (1)") == null,
              "linha que não é CREATE TABLE devolve null");
    }

    /** Se o espelho não declarar uma tabela da extração, o nivelamento fica cego nela. */
    private static void todasAsTabelasDaExtracaoExistemNoEspelho() throws Exception {
        System.out.println("\n=== 5) o espelho cobre as tabelas da extração ===");
        String sql = espelho();
        for (String tab : NivelamentoStep.TABELAS) {
            boolean achou = sql.contains("`" + tab + "`") || sql.matches("(?s).*CREATE TABLE\\s+" + tab + "\\s*\\(.*");
            check(achou, tab + " declarada no banco_novo.sql");
        }
    }

    // ── apoio ────────────────────────────────────────────────────────────────

    private static String espelho() throws Exception {
        java.io.InputStream in = NivelamentoStep.class.getResourceAsStream(
            "/br/com/lcsistemas/syspdv/resource/banco_novo.sql");
        if (in == null) throw new IllegalStateException("banco_novo.sql não está no classpath");
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        return new String(bo.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
    }

    /** Percorre o espelho do mesmo jeito que o step e devolve a declaração de uma coluna. */
    private static String declaracaoNoEspelho(String tabela, String coluna) throws Exception {
        String[] linhas = espelho().split("\r?\n");
        boolean dentro = false;
        for (String linha : linhas) {
            String t = linha.trim();
            if (t.isEmpty() || t.startsWith("--")) continue;
            if (!dentro) {
                dentro = tabela.equals(NivelamentoStep.nomeDoCreateTable(t));
                continue;
            }
            if (t.startsWith(")")) return null;
            String[] col = NivelamentoStep.colunaDaLinha(t);
            if (col != null && col[0].equals(coluna)) return col[1];
        }
        return null;
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }
}

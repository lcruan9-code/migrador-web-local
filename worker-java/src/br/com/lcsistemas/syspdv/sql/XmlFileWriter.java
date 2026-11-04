package br.com.lcsistemas.syspdv.sql;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import java.io.*;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;

/** Serializa lc_sistemas (H2) no formato XML do LC WEB. Additive: só roda se gerarLcWeb.
 *
 *  Task 5: além do dump genérico de colunas (Tasks 3-4), este writer reproduz o layout
 *  real do LC WEB (oráculo = amostra exportacaoTabelas.xml):
 *   - transforms de produto (IEArquivo.exportar): nome sem acentos; codigo sem zeros à
 *     esquerda quando pode_balanca == "S";
 *   - campos derivados (join) inline: fornecedor.cidade_codigocidade / estado_iduf,
 *     produto.cestCodigo / ncmCodigo;
 *   - objetos aninhados (entidades LC serializadas pelo JAXB): produto, cliente e
 *     grupoTributacao.
 *  Onde a entidade LC omite/adiciona campos em relação à tabela, usamos listas de
 *  EXCLUSAO por tabela + extras sintéticos, todos calibrados pela amostra.
 *
 *  Task 6 — tabelas de referência (CFOPs/CSTs/Empresa/LocalEstoque/Pagamento): medido
 *  contra a amostra PRODO Super Car, cada seção teve um destino diferente:
 *   - CSTs e LocalEstoque: o dump genérico já bate byte-a-byte com a amostra (H2 completo,
 *     sem escapes) — nenhuma mudança nelas.
 *   - CFOPs: contagem bate (615), mas o texto de `aplicacao` no `banco_novo.sql` carrega
 *     escapes literais de mysqldump (`\r\n`, `\"`) que não podem ser desescapados no
 *     bootstrap (mudaria produção) — por isso vem de SNAPSHOT fixo (bloco verbatim da
 *     amostra), não do H2.
 *   - Pagamento: vem do H2 (04/11/2026). Antes vinha de SNAPSHOT — e nunca veio, porque o
 *     recorte do snapshot procurava `"    &lt;Pagamento&gt;\n"` num arquivo CRLF e achava -1;
 *     o fallback "nunca quebra a exportação" mandava o H2 em silêncio. Quando o recorte foi
 *     consertado ficou claro que o snapshot era a escolha ERRADA aqui: ele tem <b>1</b>
 *     registro da amostra (A PRAZO, 29/04/2026), enquanto o H2 traz as <b>15</b> formas
 *     padrão do LC (DINHEIRO, PIX, cartões...). O que faltava no H2 era só o aninhado
 *     `&lt;contaMovimento&gt;`, agora sintetizado em `extrasDaLinha`.
 *   - Empresa: mantém o caso especial da Task 4 (só `<cnpj>` via config) — a amostra veio
 *     com o grafo completo da entidade (com `<cidade>/<estado>/<localEstoque>` aninhados),
 *     mas esse conteúdo é dado real de produção (CNPJ/cidade/nome da revenda) que o H2 de
 *     migração NÃO reproduz: o `MigracaoEngine` só atualiza `empresa.cnpj` no destino: o
 *     resto (fantasia/endereço/cidade/estado) fica no valor template do bootstrap. Fechar
 *     essa seção por completo exigiria a classe real da entidade `Empresa` (1 único registro
 *     na amostra não dá margem pra calibrar a forma com confiança) — fica registrado como
 *     PENDÊNCIA / Task 9, sem mudança de comportamento aqui (ver Task 6 report).
 */
public class XmlFileWriter {
    private static final Charset ISO = Charset.forName("ISO-8859-1");
    // Ordem EXATA das seções conforme a amostra:
    private static final String[][] SECOES = {
        // {wrapper, registro, tabelaH2 (ou "" p/ referência/estático)}
        {"Categorias","categoria","categoria"},
        {"Subcategorias","subcategoria","subcategoria"},
        {"Fabricantes","fabricante","fabricante"},
        {"Unidades","unidade","unidade"},
        {"Fornecedores","fornecedor","fornecedor"},
        {"NCMs","ncm","ncm"},
        {"CESTs","cest","cest"},
        {"CFOPs","cfop","cfop"},
        {"CSTs","cst","cst"},
        {"GruposTributacao","grupoTributacao","grupotributacao"},
        {"Produtos","produto","produto"},
        {"EstoqueSaldo","estoqueSaldo","estoquesaldo"},
        {"Cliente","cliente","cliente"},
        {"LocalEstoque","localEstoque","localestoque"},
        {"Empresa","empresa","empresa"},
        // O ERP ANTIGO escrevia "pagameno" (typo) e a amostra de referência preserva isso. O LC
        // 3.2.1_17 corrigiu: IETabela.EstruturaExportacaoWeb do PI.jar (20/10/2026) declara
        // @XmlElement(name="pagamento") e não tem "pagameno" em lugar nenhum — conferido no
        // constant pool da classe instalada. Com o nome velho o JAXB do LC WEB simplesmente não
        // casa o elemento e a lista chega vazia: as formas de pagamento não carregam.
        {"Pagamento","pagamento","pagamento"},
        {"Receber","receber","receber"},        // LC WEB inclui financeiro (podeFinanceiro=true)
        {"Pagar","pagar","pagar"},
    };

    // Renome de coluna -> elemento, por tabela (typos/nomes divergentes do H2 vs. formato LC WEB).
    private static final Map<String, Map<String, String>> RENOME = new HashMap<>();
    // Colunas do H2 que NÃO existem na entidade LC (portanto ausentes no XML): excluídas do dump.
    private static final Map<String, Set<String>> EXCLUIR = new HashMap<>();
    static {
        Map<String, String> cst = new HashMap<>();
        cst.put("codigotributario", "codigo_tributario");
        cst.put("codigofiscal", "codigo_fiscal");
        RENOME.put("cst", cst);

        // produto: a entidade Produto omite estas colunas da tabela.
        EXCLUIR.put("produto", new HashSet<>(Arrays.asList(
            "cod_ean","codigo_med","data_promocaofinal","data_promocaoinicial","data_vigencia_med",
            "edicao_pharmacos","estoque","id_cfop","id_cst","imendes_datahoraalteracacao",
            "pode_saneamento_fiscal","ref_anvisa_med","trib_cofinsaliqsaida","trib_cofinssaida",
            "trib_genero","trib_icmsaliqredbasecalcsaida","trib_icmsaliqsaida","trib_icmsfcpaliq",
            "trib_icmsobs","trib_ipialiqsaida","trib_ipisaida","trib_issaliqsaida",
            "trib_pisaliqsaida","trib_pissaida")));
        // cliente: a entidade Cliente omite datas (nascimento/admissao/emissao).
        EXCLUIR.put("cliente", new HashSet<>(Arrays.asList(
            "admissao_conj","admissao_emp","avalista_admissao","avalista_nascimento",
            "emissao","nascimento_adi","nascimento_conj")));
        // grupotributacao: omite imendes_datahora_alteracao.
        EXCLUIR.put("grupotributacao", new HashSet<>(Arrays.asList("imendes_datahora_alteracao")));
    }

    private static String nomeEl(String tabela, String col) {
        Map<String, String> m = RENOME.get(tabela);
        return (m != null && m.containsKey(col)) ? m.get(col) : col;
    }

    // --- Task 6: seções de referência servidas por SNAPSHOT fixo (bloco verbatim extraído
    // da amostra), em vez de geradas do H2 — ver javadoc da classe (CFOPs/Pagamento). ---
    // Pagamento SAIU daqui em 04/11/2026: o snapshot tem 1 registro da amostra e o H2 tem as 15
    // formas padrão do LC — ver o javadoc da classe. Sobrou CFOPs, que só existe na exportação
    // de arquivo único (o pacote 3.2.1 que a produção usa nem exporta CFOP).
    private static final Set<String> SNAPSHOT_WRAPPERS = new HashSet<>(Arrays.asList("CFOPs"));
    private static final String SNAPSHOT_RESOURCE = "/br/com/lcsistemas/syspdv/resource/lcweb_ref_snapshot.xml";
    private static Map<String, String> snapshotBlocos; // wrapper -> bloco completo ("    <W>...    </W>\n"), carregado 1x

    /** Carrega (1x, lazy) o recurso de snapshot e recorta cada seção `<Wrapper>...</Wrapper>`
     *  pelo texto literal — sem parser XML, para preservar os bytes exatamente como extraídos
     *  da amostra (inclusive caracteres Latin-1 fora do ASCII). */
    private static synchronized Map<String, String> carregarSnapshots() throws IOException {
        if (snapshotBlocos != null) return snapshotBlocos;
        Map<String, String> mapa = new HashMap<>();
        try (InputStream is = XmlFileWriter.class.getResourceAsStream(SNAPSHOT_RESOURCE)) {
            if (is == null) {
                snapshotBlocos = mapa;
                return mapa;
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(is, ISO))) {
                char[] buf = new char[8192];
                int n;
                while ((n = r.read(buf)) >= 0) sb.append(buf, 0, n);
            }
            String texto = sb.toString();
            for (String wrapper : SNAPSHOT_WRAPPERS) {
                // O recurso é CRLF (4.482 de 4.482 quebras). Procurar "    <W>\n" dava -1 em
                // TODO wrapper, e o recorte devolvia null para sempre — com o fallback mudo
                // logo abaixo, a exportação saía do H2 sem ninguém perceber. Casa os dois
                // finais de linha, que é o que o recurso pode ter dependendo do checkout.
                int i = indiceDaTag(texto, "    <" + wrapper + ">");
                int j = indiceDaTag(texto, "    </" + wrapper + ">");
                if (i >= 0 && j >= 0 && j > i) {
                    int fim = texto.indexOf('\n', j);
                    mapa.put(wrapper, texto.substring(i, fim < 0 ? texto.length() : fim + 1));
                }
            }
        }
        snapshotBlocos = mapa;
        return mapa;
    }

    /** Posição de uma tag que ocupa a linha inteira, aceitando LF ou CRLF no fim. */
    static int indiceDaTag(String texto, String tag) {
        int i = texto.indexOf(tag);
        while (i >= 0) {
            int depois = i + tag.length();
            if (depois >= texto.length()) return i;
            char c = texto.charAt(depois);
            if (c == '\n' || c == '\r') return i;
            i = texto.indexOf(tag, depois);
        }
        return -1;
    }

    // --- lookups carregados 1x por exportação (joins de campos derivados/aninhados) ---
    private final Map<Integer,String> cidadeIbge = new HashMap<>();   // cidades.id -> codigocidade
    private final Map<Integer,String> estadoIduf = new HashMap<>();   // estados.id -> iduf
    private final Map<Integer,String> ncmCodigo  = new HashMap<>();   // ncm.id -> codigo
    private final Map<Integer,String> cestCodigo = new HashMap<>();   // cest.id -> cest
    private final Map<Integer,String[]> cfopMap  = new HashMap<>();   // cfop.id -> {codigocfop, descricao}
    private final Map<Integer,String[]> cstMap   = new HashMap<>();   // cst.id  -> {codigotributario, descricao}

    private final Path out;
    private final MigracaoConfig cfg;
    public XmlFileWriter(Path out, MigracaoConfig cfg) { this.out = out; this.cfg = cfg; }

    /**
     * Liga os tratamentos que sao <b>so do pacote LC WEB</b>.
     *
     * <p>O arquivo unico (3.1) sai do {@code IEArquivo.exportar}, que manda o financeiro cru; o
     * pacote web sai do {@code exportarLcWeb}, que filtra e calcula. O writer e o mesmo, entao
     * quem separa os dois e esta chave.
     */
    private boolean pacoteWeb = false;

    /**
     * O {@code WHERE} que cada tabela leva <b>no pacote web</b>.
     *
     * <p>Hoje so o receber tem: {@code r.tipo in ('FD','FV') and r.status = 'CA' and
     * r.id_cliente > 2}, copia do filtro que o LC ERP passa ao
     * {@code ReceberDao.getListaReceber(...)}. Sao os titulos <b>em aberto</b> ('CA'), de venda
     * ou de lancamento manual, de cliente de verdade: os ids 1 e 2 sao o balcao e o consumidor
     * que o LC traz de fabrica.
     *
     * <p>Na pratica a migracao ja grava so isso, mas o filtro nao e redundante: impede que um
     * sistema novo, que gravasse titulo ja baixado, contaminasse o pacote do WEB.
     */
    private static final Map<String, String> FILTRO_WEB;
    static {
        Map<String, String> m = new HashMap<>();
        m.put("receber", "tipo IN ('FD','FV') AND status = 'CA' AND id_cliente > 2");
        FILTRO_WEB = Collections.unmodifiableMap(m);
    }

    /**
     * LEGADO (LC 3.1): arquivo ÚNICO {@code exportacaoTabelas.xml} com raiz {@code <Tabelas>}.
     * Mantido porque o {@link XmlDiffHarness} usa este caminho para validar, contra a amostra
     * real, o CONTEÚDO de cada registro (que a 3.2.1 não alterou). A entrega em produção usa
     * {@link #escreverPacoteWeb(Path, Connection)}.
     */
    public void writeFromConnection(Connection h2) throws IOException, SQLException {
        carregarRefs(h2);
        try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(out.toFile()), ISO))) {
            w.write("<?xml version=\"1.0\" encoding=\"ISO-8859-1\" standalone=\"yes\"?>\n");
            w.write("<Tabelas>\n");
            w.write("    <timezone>America/Sao_Paulo</timezone>\n");
            for (String[] s : SECOES) writeSecao(w, h2, s[0], s[1], s[2]);
            w.write("</Tabelas>\n");
        }
    }

    /* ══════════════════════════════════════════════════════════════════════════
       LC WEB 3.2.1 — pacote com VÁRIOS XMLs (um por entidade, os grandes em lotes)
       Espelha IEArquivo.exportarLcWeb() do LC ERP 3.2.1:
         - raiz de cada arquivo passa a ser <TabelasWeb> (era <Tabelas>);
         - o timezone saiu da raiz e virou config_001.xml (raiz <Config>);
         - NCM/CEST/CFOP/CST NÃO são exportados no fluxo web (o LC WEB já os tem);
         - lista vazia não gera arquivo;
         - todos os arquivos ficam na RAIZ do zip (sem subpasta).
       O conteúdo de cada <registro> é o mesmo da 3.1 (entidades não mudaram).
       ══════════════════════════════════════════════════════════════════════════ */

    private static final String RAIZ_WEB = "TabelasWeb";

    /** Arquivo único: {nomeArquivo, wrapper, registro, tabelaH2}. Ordem = a do LC ERP. */
    private static final String[][] WEB_UNICOS = {
        {"pagamento_001.xml",    "Pagamento",     "pagamento",    "pagamento"},
        {"localestoque_001.xml", "LocalEstoque",  "localEstoque", "localestoque"},
        {"categorias_001.xml",   "Categorias",    "categoria",    "categoria"},
        {"subcategorias_001.xml","Subcategorias", "subcategoria", "subcategoria"},
        {"fabricantes_001.xml",  "Fabricantes",   "fabricante",   "fabricante"},
        {"unidades_001.xml",     "Unidades",      "unidade",      "unidade"},
        {"fornecedores_001.xml", "Fornecedores",  "fornecedor",   "fornecedor"},
    };

    /** Em lotes: {nomeBase, tamanhoLote, wrapper, registro, tabelaH2}. Lotes iguais aos do ERP. */
    private static final String[][] WEB_LOTES = {
        {"grupotributacao", "2000", "GruposTributacao", "grupoTributacao", "grupotributacao"},
        {"produtos",        "5000", "Produtos",         "produto",         "produto"},
        {"estoque",         "5000", "EstoqueSaldo",     "estoqueSaldo",    "estoquesaldo"},
        {"receber",         "5000", "Receber",          "receber",         "receber"},
        {"pagar",           "5000", "Pagar",            "pagar",           "pagar"},
        {"cliente",         "2000", "Cliente",          "cliente",         "cliente"},
    };

    /**
     * Gera o pacote LC WEB 3.2.1 dentro de {@code pasta} e devolve os arquivos criados
     * (na ordem de geração). Não compacta — quem chama zipa a pasta.
     */
    public List<Path> escreverPacoteWeb(Path pasta, Connection h2) throws IOException, SQLException {
        pacoteWeb = true;
        carregarRefs(h2);
        java.nio.file.Files.createDirectories(pasta);
        List<Path> gerados = new ArrayList<>();

        // Empresa é template fixo (sempre sai) e config vem do timezone da JVM.
        escreverArquivoWeb(pasta, "empresa_001.xml", "Empresa", "empresa", "empresa", h2, true, gerados);
        escreverConfigWeb(pasta, gerados);

        for (String[] a : WEB_UNICOS) {
            // Pagamento vem do snapshot de referência: sempre presente, como no ERP.
            boolean sempre = SNAPSHOT_WRAPPERS.contains(a[1]);
            escreverArquivoWeb(pasta, a[0], a[1], a[2], a[3], h2, sempre, gerados);
        }
        for (String[] l : WEB_LOTES) {
            escreverLotesWeb(pasta, l[0], Integer.parseInt(l[1]), l[2], l[3], l[4], h2, gerados);
        }
        return gerados;
    }

    /** config_001.xml — raiz {@code <Config>} com o timezone da máquina (igual ao ERP). */
    private void escreverConfigWeb(Path pasta, List<Path> gerados) throws IOException {
        Path arq = pasta.resolve("config_001.xml");
        try (BufferedWriter w = abrir(arq)) {
            w.write(cabecalhoXml());
            w.write("<Config>\n");
            w.write("    <timezone>" + esc(java.time.ZoneId.systemDefault().toString()) + "</timezone>\n");
            w.write("</Config>\n");
        }
        gerados.add(arq);
    }

    /** Um arquivo com a seção inteira. {@code sempre=false} e tabela vazia -> não gera nada. */
    private void escreverArquivoWeb(Path pasta, String nomeArquivo, String wrapper, String registro,
                                    String tabela, Connection h2, boolean sempre, List<Path> gerados)
            throws IOException, SQLException {
        if (!sempre && contarRegistros(h2, tabela) == 0) return;
        Path arq = pasta.resolve(nomeArquivo);
        try (BufferedWriter w = abrir(arq)) {
            w.write(cabecalhoXml());
            w.write("<" + RAIZ_WEB + ">\n");
            writeSecao(w, h2, wrapper, registro, tabela);
            w.write("</" + RAIZ_WEB + ">\n");
        }
        gerados.add(arq);
    }

    /**
     * Quebra a tabela em arquivos de {@code tamanhoLote} registros ({@code base_001.xml},
     * {@code base_002.xml}...). Um único SELECT é percorrido em streaming e o arquivo "vira"
     * a cada lote — mantém a ordem estável e evita LIMIT/OFFSET por página.
     */
    private void escreverLotesWeb(Path pasta, String nomeBase, int tamanhoLote, String wrapper,
                                  String registro, String tabela, Connection h2, List<Path> gerados)
            throws IOException, SQLException {
        Set<String> excl = EXCLUIR.getOrDefault(tabela, Collections.emptySet());
        String filtro = FILTRO_WEB.get(tabela);
        String sql = "SELECT * FROM lc_sistemas." + tabela
                   + (filtro == null ? "" : " WHERE " + filtro);
        try (Statement st = h2.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            ResultSetMetaData md = rs.getMetaData();
            List<Object[]> campos = camposDaTabela(md, tabela, excl);

            BufferedWriter w = null;
            int noLote = 0, lote = 0;
            try {
                while (rs.next()) {
                    if (noLote == 0) {
                        lote++;
                        Path arq = pasta.resolve(String.format("%s_%03d.xml", nomeBase, lote));
                        w = abrir(arq);
                        w.write(cabecalhoXml());
                        w.write("<" + RAIZ_WEB + ">\n");
                        w.write("    <" + wrapper + ">\n");
                        gerados.add(arq);
                    }
                    w.write(registroXml(registro, tabela, rs, md, campos));
                    if (++noLote == tamanhoLote) { fecharLote(w, wrapper); w = null; noLote = 0; }
                }
                if (w != null) { fecharLote(w, wrapper); w = null; }
            } finally {
                if (w != null) try { w.close(); } catch (IOException ignored) { }
            }
        }
    }

    private void fecharLote(BufferedWriter w, String wrapper) throws IOException {
        w.write("    </" + wrapper + ">\n");
        w.write("</" + RAIZ_WEB + ">\n");
        w.close();
    }

    private static BufferedWriter abrir(Path arq) throws IOException {
        return new BufferedWriter(new OutputStreamWriter(new FileOutputStream(arq.toFile()), ISO));
    }

    private static String cabecalhoXml() {
        return "<?xml version=\"1.0\" encoding=\"ISO-8859-1\" standalone=\"yes\"?>\n";
    }

    private static int contarRegistros(Connection h2, String tabela) {
        if (tabela == null || tabela.isEmpty()) return 0;
        try (Statement st = h2.createStatement();
             ResultSet r = st.executeQuery("SELECT COUNT(*) FROM lc_sistemas." + tabela)) {
            return r.next() ? r.getInt(1) : 0;
        } catch (SQLException e) {
            return 0; // tabela ausente: seção não sai (mesmo efeito de lista vazia)
        }
    }

    private void carregarRefs(Connection h2) throws SQLException {
        loadKV(h2, "SELECT id, codigocidade FROM lc_sistemas.cidades", cidadeIbge);
        loadKV(h2, "SELECT id, iduf FROM lc_sistemas.estados", estadoIduf);
        loadKV(h2, "SELECT id, codigo FROM lc_sistemas.ncm", ncmCodigo);
        loadKV(h2, "SELECT id, cest FROM lc_sistemas.cest", cestCodigo);
        loadKV2(h2, "SELECT id, codigocfop, descricao FROM lc_sistemas.cfop", cfopMap);
        loadKV2(h2, "SELECT id, codigotributario, descricao FROM lc_sistemas.cst", cstMap);
    }

    private static void loadKV(Connection h2, String sql, Map<Integer,String> dest) {
        try (Statement st = h2.createStatement(); ResultSet r = st.executeQuery(sql)) {
            while (r.next()) dest.put(r.getInt(1), r.getString(2) == null ? "" : r.getString(2));
        } catch (SQLException ignored) { /* tabela ausente: derivados saem vazios */ }
    }

    private static void loadKV2(Connection h2, String sql, Map<Integer,String[]> dest) {
        try (Statement st = h2.createStatement(); ResultSet r = st.executeQuery(sql)) {
            while (r.next()) dest.put(r.getInt(1),
                new String[]{ nz(r.getString(2)), nz(r.getString(3)) });
        } catch (SQLException ignored) { }
    }
    private static String nz(String s) { return s == null ? "" : s; }

    /** Genérico: SELECT * da tabela; para cada linha emite <registro> com colunas + extras,
     *  todos em ordem alfabética pelo NOME DE ELEMENTO (igual ao JAXB). */
    private void writeSecao(BufferedWriter w, Connection h2, String wrapper, String registro, String tabela)
            throws IOException, SQLException {
        // Caso especial: Empresa. O importador do LC WEB precisa da entidade COMPLETA (com <id>,
        // cidade/estado/localEstoque aninhados etc.) — só <cnpj> resultava em "empresa is null"
        // no LocalEstoqueService. Confirmado com 2 exportações reais que importam OK (SUPER CAR e
        // HOTLINE): a Empresa é um TEMPLATE FIXO da base do LC ERP (id=1, cidade Mae do Rio/PA,
        // codigo_revenda etc.), idêntico entre clientes — só o <cnpj> muda. Aqui emitimos esse
        // template verbatim, com cnpj (dígitos) e crt/regime_tributario derivados do config.
        if (wrapper.equals("Empresa")) {
            String cnpjRaw = cfg.getCnpjDestino() != null && !cfg.getCnpjDestino().isEmpty()
                ? cfg.getCnpjDestino() : cfg.getEmpresaCnpj();
            String cnpj = cnpjRaw == null ? "" : cnpjRaw.replaceAll("[^0-9]", "");
            boolean simples = !"NORMAL".equalsIgnoreCase(cfg.getRegimeTributario());
            String crt = simples ? "1" : "3";
            String regimeTrib = simples ? "Simples Nacional" : "Regime Normal";
            // Cidade/estado da EMPRESA = os do CLIENTE (UF/Cidade do site → ids LC resolvidos no
            // config, buscados no H2, mesmo schema do LC WEB). Defaults = base LC ERP se não resolver.
            int cId = 235; String cCod = "1504059", cIduf = "15", cNome = "Mae do Rio";
            int eId = 14; String eIduf = "15", eUf = "PA", eNome = "PARA";
            String eFcp = "0.0", eInter = "12.0", eIcmsC = "12.0", eIcmsV = "19.0";
            if (cfg.getCidadeDefaultId() > 0) {
                try (java.sql.PreparedStatement ps = h2.prepareStatement(
                        "SELECT id, codigocidade, iduf, nome FROM lc_sistemas.cidades WHERE id=?")) {
                    ps.setInt(1, cfg.getCidadeDefaultId());
                    try (ResultSet r = ps.executeQuery()) {
                        if (r.next()) { cId = r.getInt("id"); cCod = r.getString("codigocidade");
                            cIduf = r.getString("iduf"); cNome = r.getString("nome"); }
                    }
                }
            }
            if (cfg.getEstadoDefaultId() > 0) {
                try (java.sql.PreparedStatement ps = h2.prepareStatement(
                        "SELECT id, iduf, uf, nome, icmscompra, icmsvenda, aliquota_interestadual, aliquota_fcp "
                        + "FROM lc_sistemas.estados WHERE id=?")) {
                    ps.setInt(1, cfg.getEstadoDefaultId());
                    try (ResultSet r = ps.executeQuery()) {
                        if (r.next()) { eId = r.getInt("id"); eIduf = r.getString("iduf");
                            eUf = r.getString("uf"); eNome = r.getString("nome");
                            eIcmsC = String.valueOf(r.getDouble("icmscompra"));
                            eIcmsV = String.valueOf(r.getDouble("icmsvenda"));
                            eInter = String.valueOf(r.getDouble("aliquota_interestadual"));
                            eFcp = String.valueOf(r.getDouble("aliquota_fcp")); }
                    }
                }
            }
            w.write("    <Empresa>\n");
            w.write("        <empresa>\n");
            w.write("            <ativo>1</ativo>\n");
            w.write("            <bairro></bairro>\n");
            w.write("            <cep></cep>\n");
            w.write("            <cidade>\n");
            w.write("                <codigoCidade>" + esc(cCod) + "</codigoCidade>\n");
            w.write("                <id>" + cId + "</id>\n");
            w.write("                <iduf>" + esc(cIduf) + "</iduf>\n");
            w.write("                <nome>" + esc(cNome) + "</nome>\n");
            w.write("            </cidade>\n");
            w.write("            <cnae></cnae>\n");
            w.write("            <cnae_secundario></cnae_secundario>\n");
            w.write("            <cnpj>" + esc(cnpj) + "</cnpj>\n");
            w.write("            <codigo_revenda>03310103</codigo_revenda>\n");
            w.write("            <crt>" + crt + "</crt>\n");
            w.write("            <datahora_alteracao>2026-04-29 15:20:34.0</datahora_alteracao>\n");
            w.write("            <email></email>\n");
            w.write("            <endereco></endereco>\n");
            w.write("            <estado>\n");
            w.write("                <aliquota_fcp>" + esc(eFcp) + "</aliquota_fcp>\n");
            w.write("                <aliquota_interestadual>" + esc(eInter) + "</aliquota_interestadual>\n");
            w.write("                <icmscompra>" + esc(eIcmsC) + "</icmscompra>\n");
            w.write("                <icmsvenda>" + esc(eIcmsV) + "</icmsvenda>\n");
            w.write("                <id>" + eId + "</id>\n");
            w.write("                <iduf>" + esc(eIduf) + "</iduf>\n");
            w.write("                <nome>" + esc(eNome) + "</nome>\n");
            w.write("                <uf>" + esc(eUf) + "</uf>\n");
            w.write("            </estado>\n");
            w.write("            <fantasia>MIGRAÇÃO</fantasia>\n"); // "MIGRAÇÃO" via escapes (indep. da codificação do fonte)
            w.write("            <id>1</id>\n");
            w.write("            <id_cidades>" + cId + "</id_cidades>\n");
            w.write("            <id_estados>" + eId + "</id_estados>\n");
            w.write("            <id_grupoempresa>1</id_grupoempresa>\n");
            w.write("            <id_localestoquevenda>1</id_localestoquevenda>\n");
            w.write("            <ie></ie>\n");
            w.write("            <im></im>\n");
            w.write("            <juros_dia>0.0</juros_dia>\n");
            w.write("            <juros_diario>0.0</juros_diario>\n");
            w.write("            <localEstoque>\n");
            w.write("                <ativo>1</ativo>\n");
            w.write("                <id>1</id>\n");
            w.write("                <id_empresa>1</id_empresa>\n");
            w.write("                <nome>LOJA</nome>\n");
            w.write("            </localEstoque>\n");
            w.write("            <multa>0.0</multa>\n");
            w.write("            <numero></numero>\n");
            w.write("            <razao_social></razao_social>\n");
            w.write("            <regime_tributario>" + esc(regimeTrib) + "</regime_tributario>\n");
            w.write("            <telefone></telefone>\n");
            w.write("            <tipo_empresa>MATRIZ</tipo_empresa>\n");
            w.write("        </empresa>\n");
            w.write("    </Empresa>\n");
            return;
        }
        // Referência SNAPSHOT (CFOPs/Pagamento): copia o bloco verbatim da amostra em vez de
        // gerar do H2 (ver javadoc da classe — escapes de mysqldump / fixture genérica sem
        // <contaMovimento>). Se o recurso não existir por algum motivo, cai para o dump
        // genérico (nunca quebra a exportação).
        if (SNAPSHOT_WRAPPERS.contains(wrapper)) {
            String bloco = carregarSnapshots().get(wrapper);
            if (bloco != null) {
                w.write(bloco);
                return;
            }
        }
        w.write("    <" + wrapper + ">\n");
        if (!tabela.isEmpty()) {
            Set<String> excl = EXCLUIR.getOrDefault(tabela, Collections.emptySet());
            String sql = "SELECT * FROM lc_sistemas." + tabela;
            try (Statement st = h2.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                ResultSetMetaData md = rs.getMetaData();
                List<Object[]> campos = camposDaTabela(md, tabela, excl);
                while (rs.next()) w.write(registroXml(registro, tabela, rs, md, campos));
            }
        }
        w.write("    </" + wrapper + ">\n");
    }

    /** Colunas a emitir: {elemento, coluna, sqlType}, já sem as excluídas da entidade. */
    private static List<Object[]> camposDaTabela(ResultSetMetaData md, String tabela, Set<String> excl)
            throws SQLException {
        List<Object[]> campos = new ArrayList<>();
        for (int i = 1; i <= md.getColumnCount(); i++) {
            String col = md.getColumnLabel(i).toLowerCase();
            if (excl.contains(col)) continue;
            campos.add(new Object[]{ nomeEl(tabela, col), col, md.getColumnType(i) });
        }
        return campos;
    }

    /**
     * Renderiza UM {@code <registro>} da linha atual do ResultSet. Compartilhado pelo arquivo
     * único (3.1) e pelo pacote em lotes (3.2.1) — o conteúdo do registro é idêntico nos dois.
     */
    private String registroXml(String registro, String tabela, ResultSet rs,
                               ResultSetMetaData md, List<Object[]> campos) throws SQLException {
        // TreeMap = ordem natural das Strings (idêntica ao comparator antigo e ao JAXB).
        TreeMap<String,String> frags = new TreeMap<>();
        boolean balanca = temColuna(md, "pode_balanca") && "S".equals(rs.getString("pode_balanca"));
        for (Object[] f : campos) {
            String el = (String) f[0], col = (String) f[1];
            int sqlType = (Integer) f[2];
            String val = fmt(rs, col, sqlType);
            if (val == null) continue; // NULL em coluna String/Date/Clob -> omitir elemento (JAXB)
            if (tabela.equals("produto")) {
                if (col.equals("nome")) val = removerAcentos(val);
                else if (col.equals("codigo") && balanca) val = removeZeroEsquerda(val);
            }
            frags.put(el, el(el, val));
        }
        extrasDaLinha(tabela, rs, frags);
        StringBuilder sb = new StringBuilder();
        sb.append("        <").append(registro).append(">\n");
        for (String frag : frags.values()) sb.append(frag);
        sb.append("        </").append(registro).append(">\n");
        return sb.toString();
    }

    /**
     * O {@code <contaMovimento>} de uma forma de pagamento, como o LC o escreve: dois níveis de
     * aninhamento, todos os ids em zero. Copiado do {@code pagamento_001.xml} que o LC 3.2.1_17
     * gerou em 03/11/2026 e idêntico ao da amostra de 29/04/2026.
     */
    private static final String CONTA_MOVIMENTO_VAZIA =
          "            <contaMovimento>\n"
        + "                <contaBancariaLC>\n"
        + "                    <id>0</id>\n"
        + "                </contaBancariaLC>\n"
        + "                <id>0</id>\n"
        + "                <id_contabancaria>0</id_contabancaria>\n"
        + "            </contaMovimento>\n";

    /** Adiciona campos derivados (join) e objetos aninhados, por tabela, calibrados pela amostra. */
    private void extrasDaLinha(String tabela, ResultSet rs, TreeMap<String,String> frags) throws SQLException {
        switch (tabela) {
            case "receber": {
                // So no pacote web: o IEArquivo.exportar (arquivo unico) manda o receber cru.
                if (pacoteWeb) {
                    frags.put("valorAReceber", el("valorAReceber", valorAReceber(rs)));
                }
                break;
            }
            case "pagamento": {
                // A entidade Pagamento do LC tem um campo `contaMovimento` (ContaMovimento), que
                // a tabela do H2 não tem — ela só guarda `id_contamovimento`. Tanto a amostra do
                // ERP antigo quanto a exportação do LC 3.2.1_17 instalado trazem o aninhado
                // SEMPRE com zeros, inclusive em formas cujo id_contamovimento é 1: o LC WEB
                // resolve a conta pelo id, o objeto é só a forma da entidade. Por isso é fixo.
                frags.put("contaMovimento", CONTA_MOVIMENTO_VAZIA);
                break;
            }
            case "fornecedor": {
                frags.put("cidade_codigocidade", el("cidade_codigocidade", cidadeIbge.getOrDefault(rs.getInt("id_cidade"), "")));
                frags.put("estado_iduf",         el("estado_iduf",         estadoIduf.getOrDefault(rs.getInt("id_estado"), "")));
                frags.put("empresaCadastro",     el("empresaCadastro", "0"));
                frags.put("id_banco",            el("id_banco", "0"));
                break;
            }
            case "produto": {
                // derivados (join)
                frags.put("cestCodigo", el("cestCodigo", cestCodigo.getOrDefault(rs.getInt("id_cest"), "")));
                frags.put("ncmCodigo",  el("ncmCodigo",  ncmCodigo.getOrDefault(rs.getInt("id_ncm"), "")));
                // sintéticos (existem na entidade, não na tabela)
                frags.put("cmv",   el("cmv", "0.0"));
                frags.put("saldo", el("saldo", "0.0"));
                // aninhados (entidade sempre default — a amostra confirma valores fixos)
                frags.put("categoria", bloco("categoria",
                    "ativo","", "comissao","0.0", "id","0", "nome",""));
                frags.put("categoriaSub", bloco("categoriaSub",
                    "ativo","0", "id","0", "id_categoria","0", "nome",""));
                frags.put("cest", bloco("cest", "id","0"));
                frags.put("fabricante", bloco("fabricante",
                    "ativo","", "id","0", "nome",""));
                frags.put("fornecedor", bloco("fornecedor",
                    "bairro","", "empresaCadastro","0", "id","0", "id_banco","0",
                    "id_cidade","0", "id_empresa","0", "id_estado","0", "id_planocontas","0"));
                frags.put("ncm", bloco("ncm",
                    "aliquota_estadual","0.0", "aliquota_internacional","0.0",
                    "aliquota_municipal","0.0", "aliquota_nacional","0.0",
                    "ativo","", "codigo","", "descricao","", "id","0", "id_unidade","0"));
                frags.put("unidade", bloco("unidade", "fator_conversao","0.0", "id","0"));
                break;
            }
            case "ncm": {
                // sintético: a entidade Ncm tem id_unidade (FK p/ unidade de compra), campo
                // não presente na tabela ncm migrada; a amostra sempre mostra "0".
                frags.put("id_unidade", el("id_unidade", "0"));
                break;
            }
            case "cliente": {
                frags.put("cidade", bloco("cidade",
                    "codigoCidade", cidadeIbge.getOrDefault(rs.getInt("id_cidade"), ""),
                    "id","0"));
                frags.put("estado", bloco("estado",
                    "aliquota_fcp","0.0", "aliquota_interestadual","0.0",
                    "icmscompra","0.0", "icmsvenda","0.0",
                    "id","0", "iduf", estadoIduf.getOrDefault(rs.getInt("id_estado"), "")));
                frags.put("vendedor", bloco("vendedor",
                    "comissao","0.0", "desconto_permitido","0.0", "desconto_permitidocr","0.0",
                    "id","0", "id_empresa","0", "id_funcao","0",
                    "login","", "nome","", "permissoes","", "salario","0.0", "status",""));
                break;
            }
            case "grupotributacao": {
                frags.put("cest", bloco("cest",
                    "cest", cestCodigo.getOrDefault(rs.getInt("id_cest"), ""),
                    "id", String.valueOf(rs.getInt("id_cest"))));
                frags.put("cfop",              blocoCfop("cfop",              rs.getInt("id_cfop")));
                frags.put("cfopBonificacao",   blocoCfop("cfopBonificacao",   rs.getInt("id_cfop_bonificacao")));
                frags.put("cfopDevolucao",     blocoCfop("cfopDevolucao",     rs.getInt("id_cfop_devolucao")));
                frags.put("cfopTransferencia", blocoCfop("cfopTransferencia", rs.getInt("id_cfop_transferencia")));
                int idCst = rs.getInt("id_cst");
                String[] cstv = cstMap.getOrDefault(idCst, new String[]{"",""});
                frags.put("cst", bloco("cst",
                    "ativo","", "codigo_fiscal","", "codigo_tributario", cstv[0],
                    "descricao", cstv[1], "icms","0.0", "id", String.valueOf(idCst),
                    "pode_cte","", "pode_nfe","", "tabela",""));
                int idNcm = rs.getInt("id_ncm");
                frags.put("ncm1", bloco("ncm1",
                    "aliquota_estadual","0.0", "aliquota_internacional","0.0",
                    "aliquota_municipal","0.0", "aliquota_nacional","0.0",
                    "ativo","", "codigo", ncmCodigo.getOrDefault(idNcm, ""),
                    "descricao","", "id", String.valueOf(idNcm), "id_unidade","0"));
                break;
            }
            default: /* seções sem extras */ break;
        }
    }

    /** Bloco <cfop-like> populado por join (id + codigocfop + descricao; aplicacao/ativo vazios). */
    private String blocoCfop(String nome, int idCfop) {
        String[] v = cfopMap.getOrDefault(idCfop, new String[]{"",""});
        return bloco(nome,
            "aplicacao","", "ativo","", "codigocfop", v[0], "descricao", v[1],
            "id", String.valueOf(idCfop));
    }

    /** Elemento simples (indentação de 12 espaços, igual ao dump de colunas). */
    private static String el(String nome, String val) {
        return "            <" + nome + ">" + esc(val) + "</" + nome + ">\n";
    }

    /** Objeto aninhado: <nome> (12 esp.) com filhos (16 esp.). Os pares kv já vêm em ordem alfabética. */
    private static String bloco(String nome, String... kv) {
        StringBuilder sb = new StringBuilder();
        sb.append("            <").append(nome).append(">\n");
        for (int i = 0; i < kv.length; i += 2) {
            sb.append("                <").append(kv[i]).append(">")
              .append(esc(kv[i + 1])).append("</").append(kv[i]).append(">\n");
        }
        sb.append("            </").append(nome).append(">\n");
        return sb.toString();
    }

    /**
     * O saldo em aberto do titulo, como o LC ERP calcula desde a atualizacao de out/2026:
     *
     * <pre>valor_original - (valor_rec - juros_rec - multa_rec) - valor_desconto</pre>
     *
     * <p>Repare no sinal de dentro do parenteses: o que foi recebido <b>de juros e multa</b>
     * nao abate a divida, porque nao era divida - e acrescimo. Por isso os dois entram
     * SOMANDO de volta, e nao subtraindo junto com o valor_rec.
     *
     * <p>Arredondado a 2 casas, que e o {@code Funcoes.formatoReal2} do ERP. Sai com ponto
     * decimal, igual a todo numero deste XML.
     */
    static String valorAReceber(ResultSet rs) throws SQLException {
        double saldo = num(rs, "valor_original")
                     - (num(rs, "valor_rec") - num(rs, "juros_rec") - num(rs, "multa_rec"))
                     - num(rs, "valor_desconto");
        return String.valueOf(Math.round(saldo * 100.0) / 100.0);
    }

    /** O double da coluna; nulo e 0. */
    private static double num(ResultSet rs, String col) throws SQLException {
        double d = rs.getDouble(col);
        return rs.wasNull() ? 0 : d;
    }

    private static boolean temColuna(ResultSetMetaData md, String nome) throws SQLException {
        for (int i = 1; i <= md.getColumnCount(); i++) {
            if (md.getColumnLabel(i).equalsIgnoreCase(nome)) return true;
        }
        return false;
    }

    // --- transforms autoritativos do LC WEB (IEArquivo.exportar / Funcoes) ---
    // Calibrado pela amostra PRODO Super Car: varrendo TODA a seção <Produtos> do
    // exportacaoTabelas.xml oracle, o UNICO acento que sobrevive em <nome> e' O-com-acento-
    // agudo/circunflexo (SOLIDO->"SÓLIDO", OLEO->"ÓLEO", PIVO->"PIVÔ",
    // RESERVATORIO->"RESERVATÓRIO"); todo outro acento (C-cedilha, TIL, agudo em A/E/I/U
    // etc.) e' removido normalmente. Isso indica que a implementacao real de
    // Funcoes.removerAcentos (que nao temos o fonte) omite Ó/Ô/ó/ô da tabela de substituicao —
    // replicamos o comportamento observado (nao o que "deveria" ser).
    private static final char[] PROTEGIDOS = { 'Ó', 'ó', 'Ô', 'ô' };
    private static final char[] PLACEHOLDERS = { '', '', '', '' };

    static String removerAcentos(String s) {
        if (s == null) return "";
        for (int i = 0; i < PROTEGIDOS.length; i++) s = s.replace(PROTEGIDOS[i], PLACEHOLDERS[i]);
        String n = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD);
        String semAcento = n.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        for (int i = 0; i < PLACEHOLDERS.length; i++) semAcento = semAcento.replace(PLACEHOLDERS[i], PROTEGIDOS[i]);
        return semAcento;
    }
    static String removeZeroEsquerda(String s) {
        if (s == null) return "";
        String t = s.replaceFirst("^0+", "");
        return t.isEmpty() ? "0" : t;
    }

    /** Formata o valor conforme o tipo (datetime/date/decimal/inteiro/string).
     *  Retorna {@code null} como sinal de "omitir o elemento inteiro" (calibrado pela amostra:
     *  a entidade LC usa campos objeto/String/Date anuláveis — quando NULL no banco, o JAXB
     *  simplesmente não escreve a tag, ex.: ncm.chave/ex/versao/vigenciafim/vigenciainicio
     *  desaparecem quando NULL mas aparecem vazios ("") quando a string é realmente vazia).
     *  Já os campos numéricos da entidade são primitivos (int/double) — NULL no banco vira
     *  "0"/"0.0", nunca omitido (ex.: ncm.aliquota_* sempre presentes na amostra). */
    private static String fmt(ResultSet rs, String col, int sqlType) throws SQLException {
        Object v = rs.getObject(col);
        if (v == null) {
            switch (sqlType) {
                case Types.TINYINT: case Types.SMALLINT: case Types.INTEGER: case Types.BIGINT:
                    return "0";
                case Types.DOUBLE: case Types.FLOAT: case Types.REAL:
                case Types.DECIMAL: case Types.NUMERIC:
                    return "0.0";
                default:
                    return null; // String/Date/Clob/etc. NULL -> omitir elemento
            }
        }
        if (v instanceof java.sql.Clob) {
            java.sql.Clob c = (java.sql.Clob) v;
            long len = c.length();
            return len == 0 ? "" : c.getSubString(1, (int) len);
        }
        // O importador LC WEB (FuncoesMigracao.convertStringToOffsetDateTime) só aceita fração de
        // 1 dígito ".0" — millis reais (".654") são rejeitados. O LC ERP sempre emite ".0" (mesmo
        // p/ horários reais, ex.: "2026-07-31 14:14:37.0"). Formatamos até o segundo e fixamos ".0".
        if (v instanceof java.sql.Timestamp) return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((java.util.Date) v) + ".0";
        if (v instanceof java.sql.Date)      return v.toString();
        if (v instanceof Number) {
            double d = ((Number) v).doubleValue();
            if (v instanceof Integer || v instanceof Long || v instanceof Short) return String.valueOf(((Number) v).longValue());
            // decimais: "0.0" style
            if (d == Math.floor(d) && !Double.isInfinite(d)) return String.valueOf(d); // 1.0, 0.0
            return String.valueOf(d);
        }
        return String.valueOf(v);
    }

    /** Escapa para XML e, como o arquivo é escrito em ISO-8859-1 (Task 3), converte qualquer
     *  caractere fora do Latin-1 (ex.: travessão U+2013, aspas curvas U+201C/U+201D) em
     *  referência numérica de caractere (&#N;) — igual à amostra real (ex.: "LADO ESQUERDO
     *  – PARCIAL" sai como "...&#8211; PARCIAL"). Sem isso, o CharsetEncoder ISO-8859-1
     *  substitui silenciosamente por "?" na hora de gravar, corrompendo o dado. */
    private static String esc(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        s.codePoints().forEach(cp -> {
            if (cp == '&') sb.append("&amp;");
            else if (cp == '<') sb.append("&lt;");
            else if (cp == '>') sb.append("&gt;");
            else if (cp > 0xFF) sb.append("&#").append(cp).append(';');
            else sb.append((char) cp);
        });
        return sb.toString();
    }
}

package br.com.lcsistemas.syspdv.bling;

import br.com.lcsistemas.syspdv.excel.LeitorPlanilha;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * BLING - le o ZIP que o cliente exporta do site e devolve a mesma {@link
 * LeitorPlanilha.Planilha} que o caminho {@code excel} ja consome.
 *
 * <p><b>Por que nao tem pacote de steps proprio.</b> Os 16 steps de {@code syspdv/excel/step}
 * ja fazem a migracao inteira a partir de cinco listas de registros chaveados pelos campos do
 * LC. O BLING so precisa produzir essas listas - entao aqui nao ha regra de destino nenhuma,
 * so leitura e traducao de coluna.
 *
 * <p><b>Como o arquivo chega.</b> O {@code Descompactador} aceita {@code .xls}/{@code .csv} e
 * devolve o MAIOR arquivo do ZIP, que e sempre o {@code produtos.xls}. Usamos a PASTA dele e
 * lemos os irmaos pelo nome - mesmo padrao do NEXUSDB, onde a pasta e que e o banco.
 */
public final class LeitorBling {

    private static final Logger LOG = Logger.getLogger(LeitorBling.class.getName());

    private LeitorBling() {}

    private static final String ARQ_PRODUTOS = "produtos";
    private static final String ARQ_CONTATOS = "contatos";
    private static final String ARQ_RECEBER  = "contas_receber";
    private static final String ARQ_PAGAR    = "contas_pagar";

    /**
     * Colunas do {@code produtos.xls} (0-based) usadas na migracao.
     *
     * <p>MEDIDO em 16/12/2026 (1.677 produtos): a coluna 53 ("Preco de compra") e copia
     * LITERAL da 11 ("Preco de custo") nas 1.677 linhas - por isso so a 11 e lida. A coluna
     * 10 ("Estoque") e igual a "Movimentacao de Estoque" do {@code saldos_estoque.csv} nas
     * 1.677, entao aquele arquivo nao e lido (ver docs/estado/bling.md).
     */
    private static final int P_CODIGO = 1,  P_NOME = 2,  P_UNIDADE = 3, P_NCM = 4, P_ORIGEM = 5,
                             P_PRECO = 6,   P_ESTOQUE = 10, P_CUSTO = 11, P_COD_FORN = 12,
                             P_FORNECEDOR = 13, P_EST_MAX = 15, P_EST_MIN = 16, P_GTIN = 19,
                             P_DESC_COMPL = 26, P_MARCA = 38, P_CEST = 39, P_CATEGORIA = 57;

    public static LeitorPlanilha.Planilha ler(String caminhoArquivo) throws IOException {
        File alvo = new File(caminhoArquivo);
        File pasta = alvo.isDirectory() ? alvo : alvo.getParentFile();
        if (pasta == null || !pasta.isDirectory()) {
            throw new IOException("BLING: nao achei a pasta do export a partir de " + caminhoArquivo);
        }

        List<Map<String, String>> produtos = lerProdutos(achar(pasta, ARQ_PRODUTOS, ".xls", ".xlsx"));
        List<Map<String, String>> receber  = lerContas(achar(pasta, ARQ_RECEBER, ".csv"), true);
        List<Map<String, String>> pagar    = lerContas(achar(pasta, ARQ_PAGAR, ".csv"), false);

        // Quem e fornecedor: a etiqueta do Bling erra (ver docs/estado/bling.md), entao o uso
        // real tambem conta - o nome que aparece como fornecedor de produto ou de conta a pagar.
        Set<String> usadosComoFornecedor = new HashSet<>();
        for (Map<String, String> p : produtos) addSeTiver(usadosComoFornecedor, p.get("fornecedor"));
        for (Map<String, String> c : pagar)    addSeTiver(usadosComoFornecedor, c.get("fornecedor_nome"));

        List<Map<String, String>> clientes     = new ArrayList<>();
        List<Map<String, String>> fornecedores = new ArrayList<>();
        lerContatos(achar(pasta, ARQ_CONTATOS, ".csv"), usadosComoFornecedor, clientes, fornecedores);

        LOG.info("[BLING] pasta=" + pasta.getName() + " produtos=" + produtos.size()
            + " clientes=" + clientes.size() + " fornecedores=" + fornecedores.size()
            + " receber=" + receber.size() + " pagar=" + pagar.size());

        return new LeitorPlanilha.Planilha(produtos, clientes, fornecedores, receber, pagar);
    }

    // -- produtos.xls -----------------------------------------------------------

    private static List<Map<String, String>> lerProdutos(File xls) throws IOException {
        List<Map<String, String>> out = new ArrayList<>();
        if (xls == null) return out;

        // DataFormatter e obrigatorio: setCellType(STRING) apaga celula que ja e texto, e
        // getNumericCellValue devolve 1.4076E2 no lugar de "140,76" (ver reference_poi_dataformatter).
        DataFormatter df = new DataFormatter(new Locale("pt", "BR"));
        Workbook wb = null;
        try {
            wb = WorkbookFactory.create(xls);
            Sheet sh = wb.getSheetAt(0);
            for (int i = 1; i <= sh.getLastRowNum(); i++) {   // linha 0 e o cabecalho
                Row row = sh.getRow(i);
                if (row == null) continue;

                String nome = cel(df, row, P_NOME);
                if (nome.isEmpty()) continue;

                Map<String, String> p = new LinkedHashMap<>();
                p.put("nome", nome);
                p.put("codigo", cel(df, row, P_CODIGO));
                p.put("codigo_barras", cel(df, row, P_GTIN));
                p.put("referencia", cel(df, row, P_COD_FORN));
                p.put("descricao", cel(df, row, P_DESC_COMPL));
                p.put("ncm", soDigitos(cel(df, row, P_NCM)));     // vem com ponto: 4202.22.10
                p.put("cest", soDigitos(cel(df, row, P_CEST)));   // idem: 28.059.00
                p.put("origem", cel(df, row, P_ORIGEM));
                p.put("preco_venda", cel(df, row, P_PRECO));
                p.put("preco_custo", cel(df, row, P_CUSTO));
                p.put("estoque", cel(df, row, P_ESTOQUE));
                p.put("estoque_minimo", cel(df, row, P_EST_MIN));
                p.put("estoque_max", cel(df, row, P_EST_MAX));
                p.put("unidade", cel(df, row, P_UNIDADE));
                p.put("categoria", cel(df, row, P_CATEGORIA));
                p.put("fabricante", cel(df, row, P_MARCA));
                p.put("fornecedor", cel(df, row, P_FORNECEDOR));
                out.add(p);
            }
        } finally {
            if (wb != null) try { wb.close(); } catch (IOException ignored) {}
        }
        return out;
    }

    /** Celula como texto, sem o TAB que o Bling usa para forcar texto no Codigo e no GTIN. */
    private static String cel(DataFormatter df, Row row, int col) {
        Cell c = row.getCell(col);
        if (c == null) return "";
        return limpar(df.formatCellValue(c));
    }

    // -- contatos.csv -> cliente e/ou fornecedor --------------------------------

    private static void lerContatos(File csv, Set<String> usadosComoFornecedor,
                                    List<Map<String, String>> clientes,
                                    List<Map<String, String>> fornecedores) throws IOException {
        if (csv == null) return;
        for (Map<String, String> l : lerCsv(csv)) {
            String nome = v(l, "Nome");
            if (nome.isEmpty()) continue;

            Map<String, String> c = new LinkedHashMap<>();
            c.put("codigo", primeiroNaoVazio(v(l, "Código"), v(l, "ID")));
            c.put("nome", nome);
            c.put("apelido", v(l, "Fantasia"));
            c.put("cpf_cnpj", v(l, "CNPJ / CPF"));
            c.put("ie", v(l, "IE / RG"));
            c.put("logradouro", v(l, "Endereço"));
            c.put("numero", v(l, "Número"));
            c.put("complemento", v(l, "Complemento"));
            c.put("bairro", v(l, "Bairro"));
            c.put("cep", v(l, "CEP"));
            c.put("cidade", v(l, "Cidade"));
            c.put("estado", v(l, "UF"));
            c.put("telefone", v(l, "Fone"));
            c.put("celular", v(l, "Celular"));
            c.put("email", v(l, "E-mail"));
            c.put("ativo", v(l, "Situação"));
            c.put("tipo", v(l, "Tipo pessoa"));

            // Decisao do Ruan (16/12/2026): TODO contato vira cliente; fornecedor e quem esta
            // marcado OU e usado como fornecedor de verdade. Quem e os dois entra nas duas.
            clientes.add(c);
            if ("Fornecedor".equalsIgnoreCase(v(l, "Tipo contato"))
                || usadosComoFornecedor.contains(chave(nome))) {
                fornecedores.add(new LinkedHashMap<>(c));
            }
        }
    }

    // -- contas_receber.csv / contas_pagar.csv ----------------------------------

    /**
     * Titulo em aberto. O export do Bling traz {@code Valor pago}/{@code Valor recebido} = 0,00
     * e {@code Data liquidacao} vazia em TODAS as linhas (medido: 38 do pagar, 182 do receber),
     * mas o saldo e calculado assim mesmo - o arquivo e do cliente e a proxima conta pode vir
     * parcialmente baixada. So entra o que sobra a pagar/receber, como manda o contrato secao 5.
     */
    private static List<Map<String, String>> lerContas(File csv, boolean ehReceber) throws IOException {
        List<Map<String, String>> out = new ArrayList<>();
        if (csv == null) return out;

        String colContraparte = ehReceber ? "Cliente" : "Fornecedor";
        String colBaixado     = ehReceber ? "Valor recebido" : "Valor pago";

        for (Map<String, String> l : lerCsv(csv)) {
            String nome  = v(l, colContraparte);
            double doc   = numBR(v(l, "Valor documento"));
            double baixa = numBR(v(l, colBaixado));
            double saldo = Math.round((doc - baixa) * 100.0) / 100.0;
            if (saldo <= 0) continue;

            String situacao = v(l, "Situação").toLowerCase(Locale.ROOT);
            if (!situacao.isEmpty() && !situacao.contains("aberto") && !situacao.contains("parcial")) continue;

            Map<String, String> t = new LinkedHashMap<>();
            t.put(ehReceber ? "cliente_nome"   : "fornecedor_nome",   nome);
            t.put(ehReceber ? "cliente_codigo" : "fornecedor_codigo", "");
            t.put("documento", v(l, "Número documento"));
            t.put("emissao", data(v(l, "Data emissão")));
            t.put("lancamento", data(v(l, "Data emissão")));
            t.put("vencimento", data(v(l, "Data vencimento")));
            t.put("competencia", data(v(l, "Data competência")));
            t.put("parcela", "1/1");
            t.put("valor", String.valueOf(saldo));
            t.put("obs", obs(l));
            out.add(t);
        }
        return out;
    }

    private static String obs(Map<String, String> l) {
        StringBuilder sb = new StringBuilder();
        if (!v(l, "Histórico").isEmpty())   sb.append(v(l, "Histórico"));
        if (!v(l, "Categoria").isEmpty())        sb.append(sb.length() > 0 ? "\n" : "").append("Categoria: ").append(v(l, "Categoria"));
        if (!v(l, "Forma pagamento").isEmpty())  sb.append(sb.length() > 0 ? "\n" : "").append("Forma: ").append(v(l, "Forma pagamento"));
        return sb.toString();
    }

    // -- CSV do Bling: UTF-8 com BOM, separador ';', campos entre aspas ---------

    static List<Map<String, String>> lerCsv(File csv) throws IOException {
        List<Map<String, String>> out = new ArrayList<>();
        InputStream in = Files.newInputStream(csv.toPath());
        try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            List<List<String>> linhas = parse(r);
            if (linhas.isEmpty()) return out;
            List<String> cab = linhas.get(0);
            if (!cab.isEmpty()) cab.set(0, cab.get(0).replace("﻿", ""));   // BOM
            for (int i = 1; i < linhas.size(); i++) {
                List<String> l = linhas.get(i);
                Map<String, String> m = new LinkedHashMap<>();
                for (int c = 0; c < cab.size(); c++) {
                    m.put(cab.get(c), c < l.size() ? l.get(c) : "");
                }
                out.add(m);
            }
        }
        return out;
    }

    /** Leitor de CSV com aspas: "" dentro de campo entre aspas e uma aspa literal. */
    private static List<List<String>> parse(Reader r) throws IOException {
        List<List<String>> linhas = new ArrayList<>();
        List<String> linha = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean aspas = false;
        int ch;
        while ((ch = r.read()) != -1) {
            char c = (char) ch;
            if (aspas) {
                if (c == '"') {
                    int prox = r.read();
                    if (prox == '"') campo.append('"');
                    else { aspas = false; if (prox != -1) empurrar(linhas, linha, campo, (char) prox); }
                } else campo.append(c);
            } else if (c == '"') {
                aspas = true;
            } else {
                empurrar(linhas, linha, campo, c);
            }
        }
        if (campo.length() > 0 || !linha.isEmpty()) { linha.add(limpar(campo.toString())); linhas.add(linha); }
        return linhas;
    }

    private static void empurrar(List<List<String>> linhas, List<String> linha, StringBuilder campo, char c) {
        if (c == ';') {
            linha.add(limpar(campo.toString())); campo.setLength(0);
        } else if (c == '\n') {
            linha.add(limpar(campo.toString())); campo.setLength(0);
            linhas.add(new ArrayList<>(linha)); linha.clear();
        } else if (c != '\r') {
            campo.append(c);
        }
    }

    // -- helpers ----------------------------------------------------------------

    /** Acha o arquivo pelo nome, sem diferenciar maiuscula, com qualquer uma das extensoes. */
    private static File achar(File pasta, String base, String... exts) {
        File[] fs = pasta.listFiles();
        if (fs == null) return null;
        for (String ext : exts) {
            for (File f : fs) {
                String n = f.getName().toLowerCase(Locale.ROOT);
                if (f.isFile() && n.equals(base + ext)) return f;
            }
        }
        for (String ext : exts) {                       // 2a passada: nome com prefixo/sufixo
            for (File f : fs) {
                String n = f.getName().toLowerCase(Locale.ROOT);
                if (f.isFile() && n.endsWith(ext) && n.contains(base)) return f;
            }
        }
        LOG.warning("[BLING] arquivo '" + base + "' nao encontrado em " + pasta.getAbsolutePath());
        return null;
    }

    /** O Bling termina Codigo e GTIN com TAB para o Excel nao comer o zero a esquerda. */
    static String limpar(String s) {
        if (s == null) return "";
        return s.replace(' ', ' ').replace("\t", "").trim();
    }

    static String soDigitos(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) if (c >= '0' && c <= '9') sb.append(c);
        return sb.toString();
    }

    /** dd/mm/aaaa (100% do export) -> aaaa-mm-dd, que e o que os steps do Excel esperam. */
    static String data(String s) {
        String t = limpar(s);
        if (t.length() == 10 && t.charAt(2) == '/' && t.charAt(5) == '/') {
            return t.substring(6) + "-" + t.substring(3, 5) + "-" + t.substring(0, 2);
        }
        return t;
    }

    /** Valor pt-BR do Bling: "2.264,30" -> 2264.30. */
    static double numBR(String s) {
        String t = limpar(s);
        if (t.isEmpty()) return 0;
        t = t.replace(".", "").replace(",", ".");
        try { return Double.parseDouble(t); } catch (NumberFormatException e) { return 0; }
    }

    private static String v(Map<String, String> l, String coluna) {
        String s = l.get(coluna);
        return s == null ? "" : limpar(s);
    }

    private static String primeiroNaoVazio(String a, String b) { return a.isEmpty() ? b : a; }

    private static String chave(String nome) { return limpar(nome).toUpperCase(Locale.ROOT); }

    private static void addSeTiver(Set<String> set, String nome) {
        if (nome != null && !limpar(nome).isEmpty()) set.add(chave(nome));
    }
}

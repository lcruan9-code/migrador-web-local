package br.com.lcsistemas.syspdv.relatorio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Date;
import java.util.List;

/**
 * Fixa o contrato dos relatórios: o que o parser tira de um log, o que o resumo soma, o que sai no
 * Excel/CSV e como o token de API se comporta.
 *
 * <p>Roda sem banco e sem servidor: os logs são sintetizados numa pasta temporária com valores
 * conhecidos, então as asserções são sobre números exatos, não sobre "não explodiu". No fim, se a
 * pasta de produção existir na máquina, o smoke também lê os logs reais — não para conferir
 * valores (mudam a cada job), mas para garantir que nenhum arquivo real deixa de ser lido.
 */
public class RelatorioSmoke {

    private static int falhas = 0;
    private static final long DIA = 86400000L;

    public static void main(String[] args) throws Exception {
        File pasta = Files.createTempDirectory("smoke-relatorio").toFile();
        try {
            parserLeUmLogCompleto(pasta);
            parserIgnoraArquivoQueNaoEhJob(pasta);
            cacheAcompanhaAPasta(pasta);
            filtroCortaPorSistemaStatusEData(pasta);
            resumoSomaOQueOPainelMostra(pasta);
            exportacaoExcelECsv(pasta);
            tokenDaApi();
            logsDeProducaoSeExistirem();
        } finally {
            apagar(pasta);
        }
        System.out.println(falhas == 0 ? "\nSMOKE OK — relatórios batem com os logs.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    // ── 1) parser ────────────────────────────────────────────────────────────

    private static void parserLeUmLogCompleto(File pasta) throws Exception {
        System.out.println("=== 1) o parser extrai tudo que o relatório precisa ===");
        long inicio = marco(3);                       // 3 dias atrás
        File log = escreverLog(pasta, "clippro", "7b9c75f3", "CONCLUIDO", inicio, inicio + 95000,
            corpoCompleto());

        RegistroMigracao r = RegistroMigracao.deLog(log);
        check(r != null, "log reconhecido como job");
        if (r == null) return;
        check("clippro".equals(r.sistema()), "sistema = clippro");
        check("CONCLUIDO".equals(r.status()), "status = CONCLUIDO");
        check("7b9c75f3-b073-4cc5-82bb-fc1c3b4eac17".equals(r.jobId()),
              "job completo vem da linha Job:, não dos 8 do nome — " + r.jobId());
        check("CLIPP.FDB".equals(r.arquivoOrigem()), "arquivo de origem");
        check("MG".equals(r.uf()) && "Pirauba".equals(r.cidade()) && "SIMPLES".equals(r.regime()),
              "UF/cidade/regime da linha [Config]: " + r.uf() + "/" + r.cidade() + "/" + r.regime());
        check(r.tabelas().size() == 4, "4 tabelas selecionadas, deu " + r.tabelas().size());
        check(r.tabelas().contains("RECEBER"), "RECEBER está entre as tabelas");
        check(r.tamanhoMB() == 121, "tamanho do upload = 121 MB (a parte de 50 MB não conta), deu " + r.tamanhoMB());
        check(r.duracaoSeg() == 95, "duração = 95s (fila → Quando:), deu " + r.duracaoSeg());
        check(r.porStep().size() == 4, "4 steps lidos, deu " + r.porStep().size());
        check(r.totalInseridos() == 3092, "inseridos = 2+287+62+2741 = 3092, deu " + r.totalInseridos());
        check(r.totalIgnorados() == 5, "ignorados = 5, deu " + r.totalIgnorados());
        check(r.totalErros() == 0, "erros = 0, deu " + r.totalErros());
        check(r.erro() == null, "sem mensagem de erro num job concluído");
        check(!r.lcWeb(), "não é saída LC WEB");
        check(r.porGrupo().get("produto") != null && r.porGrupo().get("produto").intValue() == 3030,
              "grupo produto agrega unidade+ncm+produto = 3030, deu " + r.porGrupo().get("produto"));
        check(r.porGrupo().get("fornecedores").intValue() == 62, "grupo fornecedores = 62");

        // job que falhou: a mensagem tem de chegar ao relatório
        File ruim = escreverLog(pasta, "clipp", "ae97e643", "ERRO", marco(2), marco(2) + 5000,
            "[ProdutoStep] \u2713 ins=0 ign=0 err=2741\n"
          + "[ExecutorMigracao] ERRO FATAL: Todas as 1 estratégia(s) falharam.\n"
          + "ERRO NA MIGRAÇÃO: Index 5 out of bounds for length 5\n");
        RegistroMigracao rr = RegistroMigracao.deLog(ruim);
        check(rr != null && rr.falhou(), "status ERRO reconhecido");
        check(rr != null && "Index 5 out of bounds for length 5".equals(rr.erro()),
              "mensagem de erro capturada: " + (rr == null ? "null" : rr.erro()));
        check(rr != null && rr.totalErros() == 2741, "2741 registros com erro contabilizados");
    }

    private static String corpoCompleto() {
        return "[Upload] Parte 1 recebida — 50 MB.\n"
             + "[Upload] Upload concluído (3 parte(s), 121 MB). Arquivo montado: CLIPP.FDB\n"
             + "[Fila] Enfileirada (posição 1 · 0 em andamento). Aguardando vaga...\n"
             + "[Config] UF=MG | Cidade=Pirauba | Regime=SIMPLES | id_estado=11 | id_cidade=3039\n"
             + "[Config] Tabelas selecionadas=PRODUTO,FORNECEDORES,CLIENTE,RECEBER\n"
             + "[Step 1/4] UnidadeStep — OK. ins=2 ign=0 err=0\n"
             + "[UnidadeStep] \u2713 ins=2 ign=0 err=0\n"
             + "[NcmStep] \u2713 ins=287 ign=0 err=0\n"
             + "[FornecedorStep] \u2713 ins=62 ign=5 err=0\n"
             + "[ProdutoStep] \u2713 ins=2741 ign=0 err=0\n";
    }

    private static void parserIgnoraArquivoQueNaoEhJob(File pasta) throws Exception {
        System.out.println("\n=== 2) arquivo solto na pasta não entra no relatório ===");
        File avulso = new File(pasta, "anotacoes.log");
        Files.write(avulso.toPath(), "rascunho\n".getBytes(StandardCharsets.UTF_8));
        check(RegistroMigracao.deLog(avulso) == null, "log fora do padrão de nome devolve null");
        IndiceRelatorio idx = new IndiceRelatorio(pasta);
        check(idx.tamanho() == 2, "índice vê só os 2 jobs, deu " + idx.tamanho());
    }

    // ── 3) cache ─────────────────────────────────────────────────────────────

    private static void cacheAcompanhaAPasta(File pasta) throws Exception {
        System.out.println("\n=== 3) cache reflete a pasta (novo, alterado, apagado) ===");
        IndiceRelatorio idx = new IndiceRelatorio(pasta);
        int antes = idx.tamanho();

        File novo = escreverLog(pasta, "galago", "0c0494fa", "CONCLUIDO", marco(1), marco(1) + 30000,
            "[Upload] Upload concluído (1 parte(s), 266 MB). Arquivo montado: SIACO.rar\n"
          + "[ClienteStep] \u2713 ins=100 ign=0 err=0\n");
        check(idx.tamanho() == antes + 1, "log novo aparece sem reiniciar nada");

        // altera o conteúdo: o valor lido tem de mudar
        String txt = new String(Files.readAllBytes(novo.toPath()), StandardCharsets.UTF_8);
        Files.write(novo.toPath(), txt.replace("ins=100", "ins=250").getBytes(StandardCharsets.UTF_8));
        novo.setLastModified(System.currentTimeMillis() + 1000);   // garante assinatura diferente
        RegistroMigracao rel = idx.porJob("0c0494fa");
        check(rel != null && rel.totalInseridos() == 250,
              "log editado é relido: esperado 250, deu " + (rel == null ? "null" : rel.totalInseridos()));

        check(novo.delete(), "apaga o log (simula a limpeza por retenção)");
        check(idx.tamanho() == antes, "log apagado sai do relatório, deu " + idx.tamanho());
        check(idx.porJob("0c0494fa") == null, "consulta por job apagado devolve null");
    }

    // ── 4) filtro ────────────────────────────────────────────────────────────

    private static void filtroCortaPorSistemaStatusEData(File pasta) {
        System.out.println("\n=== 4) filtros ===");
        IndiceRelatorio idx = new IndiceRelatorio(pasta);
        check(idx.filtrar(query("sistema", "clippro")).size() == 1, "filtro por sistema");
        check(idx.filtrar(query("status", "ERRO")).size() == 1, "filtro por status");
        check(idx.filtrar(query("uf", "MG")).size() == 1, "filtro por UF");
        check(idx.filtrar(query("sistema", "nao-existe")).isEmpty(), "sistema inexistente devolve vazio");
        check(idx.filtrar(query("sistema", "todos")).size() == 2, "\"todos\" não filtra nada");
        check(idx.filtrar(query("dias", "1")).isEmpty(), "só hoje: nenhum dos logs é de hoje");
        check(idx.filtrar(query("dias", "30")).size() == 2, "últimos 30 dias: os 2");
        check(idx.filtrar(query("de", "banana")).size() == 2,
              "data ilegível NÃO esconde linhas — filtro inválido é filtro nenhum");
        check(idx.sistemas().size() == 2, "lista de sistemas para o combo da tela");
    }

    private static FiltroRelatorio query(final String chave, final String valor) {
        return FiltroRelatorio.daQuery(new FiltroRelatorio.Leitor() {
            @Override public String valor(String c) { return chave.equals(c) ? valor : null; }
        });
    }

    // ── 5) resumo ────────────────────────────────────────────────────────────

    private static void resumoSomaOQueOPainelMostra(File pasta) {
        System.out.println("\n=== 5) resumo do dashboard ===");
        IndiceRelatorio idx = new IndiceRelatorio(pasta);
        List<RegistroMigracao> regs = idx.todos();
        ObjectNode r = ResumoRelatorio.calcular(regs, FiltroRelatorio.tudo());
        JsonNode t = r.get("totais");
        check(t.get("migracoes").asInt() == 2, "2 migrações");
        check(t.get("concluidas").asInt() == 1 && t.get("comErro").asInt() == 1, "1 concluída, 1 com erro");
        check(t.get("taxaSucessoPct").asDouble() == 50.0, "taxa de sucesso 50%, deu " + t.get("taxaSucessoPct"));
        check(t.get("registros").asInt() == 3092, "registros só do que inseriu, deu " + t.get("registros"));
        check(t.get("registrosComErro").asInt() == 2741, "registros com erro somados");
        check(t.get("volumeMB").asInt() == 121, "volume = 121 MB");

        JsonNode tp = r.get("tempos");
        check(tp.get("amostras").asInt() == 1,
              "tempo médio usa só as CONCLUÍDAS — a que quebrou em 5s não entra, amostras=" + tp.get("amostras"));
        check(tp.get("mediaSeg").asInt() == 95, "média = 95s, deu " + tp.get("mediaSeg"));

        check(r.get("porSistema").size() == 2, "ranking com 2 sistemas");
        check(r.get("porDia").size() == 2, "série diária com 2 dias");
        check(r.get("porHora").size() == 24, "24 faixas de hora");
        check(r.get("errosFrequentes").size() == 1, "1 erro agrupado");
        check(r.get("errosFrequentes").get(0).get("erro").asText().contains("out of bounds"),
              "o erro agrupado é o do job que falhou");
        check("Index N out of bounds for length N".equals(
                  ResumoRelatorio.resumirErro("Index 5 out of bounds for length 5")),
              "números viram N para agrupar a mesma falha de jobs diferentes");
    }

    // ── 6) exportação ────────────────────────────────────────────────────────

    private static void exportacaoExcelECsv(File pasta) throws Exception {
        System.out.println("\n=== 6) Excel e CSV ===");
        IndiceRelatorio idx = new IndiceRelatorio(pasta);
        List<RegistroMigracao> regs = idx.todos();
        ObjectNode resumo = ResumoRelatorio.calcular(regs, FiltroRelatorio.tudo());

        String csv = new String(ExportadorRelatorio.csv(regs), StandardCharsets.UTF_8);
        check(csv.charAt(0) == '\uFEFF', "CSV começa com BOM (Excel abre em UTF-8 sem assistente)");
        check(csv.contains("Início;Fim;Sistema"), "cabeçalho separado por ponto e vírgula");
        String[] linhas = csv.split("\r\n");
        check(linhas.length == 3, "1 cabeçalho + 2 linhas, deu " + linhas.length);
        check(csv.contains("clippro"), "a migração aparece no CSV");
        check(!csv.contains(";false;") && !csv.contains(";true;"),
              "coluna LC WEB sai como sim/não, não como true/false");
        check(linhas[1].endsWith(";não;") || linhas[1].contains(";não;"), "LC WEB = não no CSV");

        byte[] xlsx = ExportadorRelatorio.xlsx(regs, resumo);
        check(xlsx.length > 3000, "planilha gerada (" + xlsx.length + " bytes)");
        Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(xlsx));
        try {
            check(wb.getNumberOfSheets() == 3, "3 abas, deu " + wb.getNumberOfSheets());
            Sheet mig = wb.getSheet("Migrações");
            check(mig != null, "aba Migrações existe");
            check(mig != null && mig.getLastRowNum() == 2, "2 linhas de dados na aba Migrações");
            check(wb.getSheet("Por sistema") != null, "aba Por sistema existe");
            check(wb.getSheet("Resumo") != null, "aba Resumo existe");
            if (mig != null) {
                // coluna 12 = Registros; tem de ser NÚMERO, senão a planilha não soma
                org.apache.poi.ss.usermodel.Cell cel = mig.getRow(1).getCell(12);
                check(cel.getCellType() == org.apache.poi.ss.usermodel.CellType.NUMERIC,
                      "Registros é número na planilha (dá para somar/filtrar)");
            }
        } finally { wb.close(); }
        check("1m 35s".equals(ExportadorRelatorio.duracaoHumana(95)), "duração legível: 1m 35s");
        check("2h 0m".equals(ExportadorRelatorio.duracaoHumana(7200)), "duração longa em horas");
    }

    // ── 7) token da API ──────────────────────────────────────────────────────

    private static void tokenDaApi() throws Exception {
        System.out.println("\n=== 7) token do portal de API ===");
        File arq = new File(System.getProperty("user.dir"), "api-tokens.json");
        boolean existia = arq.exists();
        byte[] antes = existia ? Files.readAllBytes(arq.toPath()) : null;
        try {
            TokensApi.Criado c = TokensApi.criar("smoke");
            check(c.token.startsWith("lcmig_"), "token nasce com prefixo reconhecível: " + c.token.substring(0, 6));
            check(c.token.length() > 30, "token longo o suficiente para não ser adivinhado");
            check(TokensApi.valido(c.token), "token recém-criado é aceito");
            check(!TokensApi.valido(c.token + "x"), "token alterado é rejeitado");
            check(!TokensApi.valido(""), "token vazio é rejeitado");
            check(!TokensApi.valido(null), "token nulo é rejeitado");

            String lista = TokensApi.listar().toString();
            check(!lista.contains(c.token), "a lista do painel NÃO contém o segredo");
            check(lista.contains("smoke"), "a lista mostra o nome");
            if (arq.exists()) {
                String salvo = new String(Files.readAllBytes(arq.toPath()), StandardCharsets.UTF_8);
                check(!salvo.contains(c.token), "o arquivo em disco guarda o hash, não o token");
            }
            check(TokensApi.revogar(c.id), "revoga pelo id");
            check(!TokensApi.valido(c.token), "token revogado deixa de valer");
            check(!TokensApi.revogar(c.id), "revogar duas vezes devolve false");
        } finally {
            // devolve o arquivo ao estado anterior: o smoke não pode mexer nas credenciais reais
            if (antes != null) Files.write(arq.toPath(), antes);
            else if (arq.exists()) arq.delete();
        }
    }

    // ── 8) logs reais, quando a máquina os tem ───────────────────────────────

    private static void logsDeProducaoSeExistirem() {
        System.out.println("\n=== 8) logs de produção (se existirem nesta máquina) ===");
        File prod = new File("C:\\migrador-worker\\logs-migracoes");
        if (!prod.isDirectory()) {
            System.out.println("  --   pasta de produção ausente (normal no runner) — etapa pulada");
            return;
        }
        File[] fs = prod.listFiles(new java.io.FilenameFilter() {
            @Override public boolean accept(File d, String n) { return n.endsWith(".log"); }
        });
        int esperados = 0;
        if (fs != null) for (File f : fs) if (RegistroMigracao.deLog(f) != null) esperados++;

        IndiceRelatorio idx = new IndiceRelatorio(prod);
        List<RegistroMigracao> regs = idx.todos();
        check(regs.size() == esperados, "todos os " + esperados + " logs reais foram lidos, deu " + regs.size());
        int semSistema = 0, semStatus = 0;
        for (RegistroMigracao r : regs) {
            if (r.sistema() == null || r.sistema().isEmpty()) semSistema++;
            if (r.status() == null || r.status().isEmpty()) semStatus++;
        }
        check(semSistema == 0, "nenhum log real ficou sem sistema");
        check(semStatus == 0, "nenhum log real ficou sem status");
        ObjectNode r = ResumoRelatorio.calcular(regs, FiltroRelatorio.tudo());
        System.out.println("  info  " + regs.size() + " migrações · "
            + r.get("totais").get("registros").asLong() + " registros · "
            + r.get("totais").get("taxaSucessoPct").asDouble() + "% de sucesso");
    }

    // ── apoio ────────────────────────────────────────────────────────────────

    /** Escreve um log no formato exato do {@code AppWorker.salvarLogMigracao}. */
    private static File escreverLog(File pasta, String sistema, String id8, String status,
                                    long inicioMs, long fimMs, String corpo) throws Exception {
        String ts = new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date(inicioMs));
        File f = new File(pasta, ts + "_" + sistema + "_" + id8 + "_" + status + ".log");
        StringBuilder sb = new StringBuilder();
        sb.append("Sistema: ").append(sistema).append('\n');
        sb.append("Arquivo: ").append("CLIPP.FDB").append('\n');
        sb.append("Status:  ").append(status).append('\n');
        sb.append("Job:     ").append(id8).append("-b073-4cc5-82bb-fc1c3b4eac17").append('\n');
        sb.append("Quando:  ").append(new Date(fimMs)).append('\n');
        sb.append("=========================================================\n");
        sb.append(corpo);
        Files.write(f.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
        return f;
    }

    /** Meia-noite de N dias atrás mais 10h — data estável e no passado. */
    private static long marco(int diasAtras) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.set(java.util.Calendar.HOUR_OF_DAY, 10);
        c.set(java.util.Calendar.MINUTE, 0);
        c.set(java.util.Calendar.SECOND, 0);
        c.set(java.util.Calendar.MILLISECOND, 0);
        return c.getTimeInMillis() - diasAtras * DIA;
    }

    private static void apagar(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] fs = f.listFiles();
            if (fs != null) for (File x : fs) apagar(x);
        }
        f.delete();
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }
}

package br.com.lcsistemas.syspdv.bling;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.excel.LeitorPlanilha;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Prova o {@link LeitorBling} contra o export real de um cliente, fora do portal.
 *
 * <pre>
 *   java -cp "bin;lib/*" br.com.lcsistemas.syspdv.bling.BlingMigracaoRealSmoke "&lt;pasta do export&gt;"
 * </pre>
 *
 * <p><b>Sem argumento ele PULA e sai 0.</b> O runner do deploy executa todo {@code *Smoke}
 * sem argumento; um smoke que depende da base do cliente derrubaria o deploy inteiro.
 */
public final class BlingMigracaoRealSmoke {

    /**
     * Step que NAO pode inserir zero. Entidade perdida reprova a migracao, mesmo que o
     * engine diga "concluido" (ver docs/CONTRATO_MIGRACAO.md).
     */
    private static final String[] OBRIGATORIOS = {
        "ProdutoStep", "ClienteStep", "FornecedorStep", "ReceberStep", "PagarStep"
    };

    private static int falhas = 0;

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.out.println("SMOKE PULADO — precisa da pasta do export do BLING como argumento.");
            System.exit(0);
        }

        LeitorPlanilha.Planilha pl = LeitorBling.ler(args[0]);

        System.out.println("=== LeitorBling: o que saiu do ZIP ===");
        System.out.println("produtos     = " + pl.produtos.size());
        System.out.println("clientes     = " + pl.clientes.size());
        System.out.println("fornecedores = " + pl.fornecedores.size());
        System.out.println("receber      = " + pl.receber.size());
        System.out.println("pagar        = " + pl.pagar.size());

        System.out.println("\n=== conferências ===");
        check(!pl.produtos.isEmpty(), "leu produtos");
        check(!pl.clientes.isEmpty(), "leu clientes");

        // O Bling termina Codigo e GTIN com TAB para forcar texto: se sobrar um, o codigo
        // entra no LC com lixo e nao casa com nada.
        check(contar(pl.produtos, "codigo", v -> v.contains("\t")) == 0, "nenhum codigo com TAB");
        check(contar(pl.produtos, "codigo_barras", v -> v.contains("\t")) == 0, "nenhum GTIN com TAB");

        // NCM vem "4202.22.10" e CEST "28.059.00": se o ponto sobrar, o lookup nao acha.
        check(contar(pl.produtos, "ncm", v -> v.contains(".")) == 0, "nenhum NCM com ponto");
        check(contar(pl.produtos, "cest", v -> v.contains(".")) == 0, "nenhum CEST com ponto");
        int ncm8 = contar(pl.produtos, "ncm", v -> v.length() == 8);
        System.out.println("    (NCM com 8 digitos: " + ncm8 + " de " + pl.produtos.size() + ")");

        // Datas: os steps do Excel esperam aaaa-mm-dd; o Bling manda dd/mm/aaaa.
        check(contar(pl.receber, "vencimento", v -> v.contains("/")) == 0, "receber sem data dd/mm/aaaa crua");
        check(contar(pl.pagar, "vencimento", v -> v.contains("/")) == 0, "pagar sem data dd/mm/aaaa crua");
        check(contar(pl.receber, "vencimento", v -> v.length() == 10 && v.charAt(4) == '-') == pl.receber.size(),
              "todo vencimento do receber em aaaa-mm-dd");

        // Financeiro: so' entra o que esta em aberto, e o valor e' o SALDO.
        check(contar(pl.receber, "valor", v -> numOuZero(v) <= 0) == 0, "nenhum titulo a receber com saldo <= 0");
        check(contar(pl.pagar, "valor", v -> numOuZero(v) <= 0) == 0, "nenhum titulo a pagar com saldo <= 0");
        System.out.printf("    (soma receber = %.2f | soma pagar = %.2f)%n",
                          somar(pl.receber), somar(pl.pagar));

        // Contraparte: sem nome o step do Excel nao liga o titulo a ninguem.
        check(contar(pl.receber, "cliente_nome", String::isEmpty) == 0, "todo titulo a receber tem nome de cliente");
        check(contar(pl.pagar, "fornecedor_nome", String::isEmpty) == 0, "todo titulo a pagar tem nome de fornecedor");

        // Fornecedor pelo USO, nao so' pela etiqueta (ver docs/estado/bling.md).
        check(!pl.fornecedores.isEmpty(), "achou fornecedores");
        check(pl.fornecedores.size() <= pl.clientes.size(), "fornecedor e' subconjunto dos contatos");

        // Telefone em campo proprio: o celular nao pode sumir.
        int comCel = contar(pl.clientes, "celular", v -> !v.isEmpty());
        int comFone = contar(pl.clientes, "telefone", v -> !v.isEmpty());
        System.out.println("    (clientes com fone: " + comFone + " | com celular: " + comCel + ")");
        check(comCel > 0, "celular foi lido (vai em cliente.tel_comercial)");

        if (falhas > 0) {
            System.out.println("\nSMOKE FALHOU na leitura: " + falhas + " problema(s).\n");
            System.exit(1);
        }

        // ── 2a parte: a migracao INTEIRA, com os 16 steps do caminho excel ──────────
        String uf     = args.length > 1 ? args[1] : "RS";
        int    idCid  = args.length > 2 ? Integer.parseInt(args[2]) : 0;
        int    idEst  = args.length > 3 ? Integer.parseInt(args[3]) : 0;
        String regime = args.length > 4 ? args[4] : "SIMPLES";

        File saida = File.createTempFile("bling-smoke-", ".sql");

        MigracaoConfig c = new MigracaoConfig();
        c.setSistema("bling");
        c.setTipoOrigem("bling");
        c.setFbArquivo(new File(args[0], "produtos.xls").getAbsolutePath());
        c.setMyHost("localhost");
        c.setMyPorta("3306");
        c.setMyDatabase("lc_sistemas");
        c.setMyUsuario("root");
        c.setMySenha("");
        c.setClienteUf(uf);
        c.setCidadeDefaultId(idCid);
        c.setEstadoDefaultId(idEst);
        c.setRegimeTributario(regime);
        c.setSqlOutputPath(saida.getAbsolutePath());
        c.setPastaFirebird(new File("FIREBIRD").getAbsolutePath());

        final CountDownLatch fim = new CountDownLatch(1);
        final boolean[] ok = { false };
        final StringBuilder recado = new StringBuilder();
        final java.util.Map<String, int[]> stats = new java.util.LinkedHashMap<String, int[]>();

        MigracaoEngine engine = new MigracaoEngine(c);
        engine.setListener(new MigracaoEngine.ProgressListener() {
            @Override public void onLog(String msg) { System.out.println(msg); }
            @Override public void onStepInicio(String nome, int atual, int total) { }
            @Override public void onStepConcluido(String nome, int ins, int ign, int err, boolean bom) {
                stats.put(nome, new int[] { ins, ign, err, bom ? 1 : 0 });
            }
            @Override public void onConcluido(boolean bom, String msg) {
                ok[0] = bom; recado.append(msg == null ? "" : msg); fim.countDown();
            }
        });
        engine.executar();

        if (!fim.await(30, TimeUnit.MINUTES)) {
            System.out.println("SMOKE FALHOU — estourou 30 min sem concluir.");
            System.exit(1);
        }

        System.out.println();
        System.out.println("================ RESUMO ================");
        for (java.util.Map.Entry<String, int[]> e : stats.entrySet()) {
            int[] v = e.getValue();
            System.out.printf("%-24s ins=%-6d ign=%-6d err=%-6d %s%n",
                e.getKey(), v[0], v[1], v[2], v[3] == 1 ? "OK" : "FALHOU");
        }
        System.out.println("saida: " + saida.getAbsolutePath() + " (" + (saida.length() / 1024) + " KB)");
        System.out.println("migracao: " + (ok[0] ? "OK" : "ERRO") + " — " + recado);

        boolean reprovou = !ok[0];
        for (String nome : OBRIGATORIOS) {
            int[] v = stats.get(nome);
            if (v == null)            { System.out.println("REPROVA: step " + nome + " nem rodou."); reprovou = true; }
            else if (v[3] != 1)       { System.out.println("REPROVA: step " + nome + " falhou.");    reprovou = true; }
            else if (v[0] == 0)       { System.out.println("REPROVA: step " + nome + " inseriu ZERO."); reprovou = true; }
        }

        System.out.println(reprovou ? "SMOKE FALHOU" : "SMOKE OK");
        System.exit(reprovou ? 1 : 0);
    }

    private interface Teste { boolean vale(String v); }

    private static int contar(List<Map<String, String>> regs, String chave, Teste t) {
        int n = 0;
        for (Map<String, String> r : regs) {
            String v = r.get(chave);
            if (t.vale(v == null ? "" : v)) n++;
        }
        return n;
    }

    private static double somar(List<Map<String, String>> regs) {
        double s = 0;
        for (Map<String, String> r : regs) s += numOuZero(r.get("valor"));
        return s;
    }

    private static double numOuZero(String v) {
        if (v == null || v.isEmpty()) return 0;
        try { return Double.parseDouble(v); } catch (NumberFormatException e) { return 0; }
    }

    private static void check(boolean ok, String desc) {
        System.out.println((ok ? "  [OK]   " : "  [FALHA]") + " " + desc);
        if (!ok) falhas++;
    }
}

package br.com.lcsistemas.syspdv.torontoweb;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;

import java.io.File;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Roda a migracao do TORONTO WEB de ponta a ponta contra um dump de verdade, fora do
 * portal — o mesmo caminho do worker (sobe o container, restaura, roda os steps, gera o
 * .sql), so' que sem gastar uma rodada do operador.
 *
 * <p>NAO entra no {@code run-tests.bat}: depende de um arquivo que nao mora no repo e do
 * Docker. Rode a mao:
 *
 * <pre>
 *   java -cp "bin;lib/*" br.com.lcsistemas.syspdv.torontoweb.TorontoMigracaoRealSmoke \
 *        "C:\caminho\vagner_bo_2026-12-15_painel_v3.sql" MG 2686 11 SIMPLES
 * </pre>
 *
 * <p>Sai com codigo 1 se algum step falhar ou se um step que devia inserir vier com zero
 * — entidade perdida reprova a migracao.
 */
public final class TorontoMigracaoRealSmoke {

    private TorontoMigracaoRealSmoke() { }

    /** Steps que NAO podem terminar com zero inserido nesta base. */
    private static final String[] OBRIGATORIOS = {
        "UnidadeStep", "NcmStep", "CestStep", "FornecedorStep", "ProdutoStep", "ClienteStep"
    };

    public static void main(String[] args) throws Exception {
        // O runner do deploy varre e executa TODO *Smoke sem argumento. Este precisa do
        // dump do cliente, que nao mora no repo — sem ele, PULA (sai 0). Sair != 0 aqui
        // reprovou o deploy inteiro em 16/12/2026.
        if (args.length < 1) {
            System.out.println("SMOKE PULADO — precisa do dump do cliente."
                + " uso: TorontoMigracaoRealSmoke <dump.sql> [UF] [idCidade] [idEstado] [REGIME]");
            return;
        }
        File dump = new File(args[0]);
        if (!dump.isFile()) {
            System.out.println("SMOKE PULADO — dump nao encontrado: " + dump);
            return;                       // sem o arquivo do cliente nao da' para rodar
        }
        String uf      = args.length > 1 ? args[1] : "MG";
        int    idCid   = args.length > 2 ? Integer.parseInt(args[2]) : 2686;
        int    idEst   = args.length > 3 ? Integer.parseInt(args[3]) : 11;
        String regime  = args.length > 4 ? args[4] : "SIMPLES";

        File saida = File.createTempFile("toronto-smoke-", ".sql");

        MigracaoConfig c = new MigracaoConfig();
        c.setSistema("torontoweb");
        c.setTipoOrigem("mysqldump");
        c.setMysqlBackupPath(dump.getAbsolutePath());
        c.setMysqlOrigemDatabase("nfce");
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

        if (!fim.await(40, TimeUnit.MINUTES)) {
            System.out.println("SMOKE FALHOU — estourou 40 min sem concluir.");
            System.exit(1);
        }

        System.out.println();
        System.out.println("================ RESUMO ================");
        for (java.util.Map.Entry<String, int[]> e : stats.entrySet()) {
            int[] v = e.getValue();
            System.out.printf("%-24s ins=%-6d ign=%-6d err=%-6d %s%n",
                e.getKey(), v[0], v[1], v[2], v[3] == 1 ? "OK" : "FALHOU");
        }
        System.out.println("saida: " + saida.getAbsolutePath()
            + " (" + (saida.length() / 1024) + " KB)");
        System.out.println("migracao: " + (ok[0] ? "OK" : "ERRO") + " — " + recado);

        boolean reprovou = !ok[0];
        for (String nome : OBRIGATORIOS) {
            int[] v = stats.get(nome);
            if (v == null) {
                System.out.println("REPROVA: step " + nome + " nem rodou.");
                reprovou = true;
            } else if (v[3] != 1) {
                System.out.println("REPROVA: step " + nome + " falhou.");
                reprovou = true;
            } else if (v[0] == 0) {
                // Entidade perdida reprova a migracao, mesmo que o engine diga "concluido".
                System.out.println("REPROVA: step " + nome + " inseriu ZERO.");
                reprovou = true;
            }
        }
        // O System.exit abaixo corta a limpeza do engine e deixa o container de pe'
        // (visto na 1a execucao: migrador-mysqldump-86fca14a8cf4 sobrou). Limpa antes.
        br.com.lcsistemas.syspdv.mysqldump.GerenciadorMysqlDump.limparOrfaos(
            msg -> System.out.println(msg));

        System.out.println(reprovou ? "SMOKE FALHOU" : "SMOKE OK");
        System.exit(reprovou ? 1 : 0);
    }
}

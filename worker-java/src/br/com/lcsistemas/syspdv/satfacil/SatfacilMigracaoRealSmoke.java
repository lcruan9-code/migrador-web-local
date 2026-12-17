package br.com.lcsistemas.syspdv.satfacil;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Prova a migração do SAT FÁCIL contra o .FDB real de um cliente, fora do portal.
 *
 * <pre>
 *   java -cp "bin;lib/*" br.com.lcsistemas.syspdv.satfacil.SatfacilMigracaoRealSmoke \
 *        "C:\tmp\satfacil\SATFACIL.FDB" [UF] [idCidade] [idEstado] [REGIME] [porta]
 * </pre>
 *
 * <p><b>Sem argumento ele PULA e sai 0.</b> O runner do deploy executa todo {@code *Smoke}
 * sem argumento; um smoke que depende da base do cliente derrubaria o deploy inteiro.
 *
 * <p>A porta padrão aqui é <b>3053</b>, não 3050: a 3050 é do worker de produção desta
 * máquina e não se mexe nela.
 */
public final class SatfacilMigracaoRealSmoke {

    /**
     * Step que NÃO pode inserir zero nesta base. Entidade perdida reprova a migração
     * (CONTRATO_MIGRACAO.md §8).
     *
     * <p>Só o produto está aqui: MEDIDO em 17/12/2026, a base tem 114 produtos, 1 cliente
     * (o CONSUMIDOR do balcão, que não se migra), 0 fornecedor, 0 a receber e 0 a pagar.
     * Exigir cliente ou financeiro reprovaria uma migração correta.
     */
    private static final String[] OBRIGATORIOS = { "ProdutoStep" };

    /**
     * MEDIDO na base do cliente em 17/12/2026, e conferido no .sql gerado no mesmo dia.
     * Step → quantos registros ele TEM de inserir nesta base.
     */
    private static final Object[][] ESPERADO = {
        { "CategoriaStep",  Integer.valueOf(5)   },  // SECAO
        { "FabricanteStep", Integer.valueOf(1)   },  // FABRICANTES
        { "NcmStep",        Integer.valueOf(11)  },  // NCMs distintos dos produtos
        { "CestStep",       Integer.valueOf(14)  },  // CESTs distintos dos produtos
        { "ProdutoStep",    Integer.valueOf(114) },
        { "UnidadeStep",    Integer.valueOf(0)   },  // KG e UN ja' estao entre as 36 de fabrica
        { "FornecedorStep", Integer.valueOf(0)   },  // FORNECEDORES vazia
        { "ClienteStep",    Integer.valueOf(0)   },  // so' o CONSUMIDOR do balcao, que nao migra
        { "ReceberStep",    Integer.valueOf(0)   },  // CONTAS_RECEBER vazia
        { "PagarStep",      Integer.valueOf(0)   },  // CONTAS_PAGAR vazia
    };

    /** 86 dos 114 saldos são negativos e o AjusteGeralStep zera; sobram 9 com saldo. */
    private static final int PRODUTOS_COM_ESTOQUE = 9;

    private static int falhas = 0;

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.out.println("SMOKE PULADO - precisa do .FDB do SAT FACIL como argumento.");
            System.exit(0);
        }

        File fdb = new File(args[0]);
        if (!fdb.isFile()) {
            System.out.println("SMOKE FALHOU - arquivo nao encontrado: " + fdb);
            System.exit(1);
        }

        String uf     = args.length > 1 ? args[1] : "PA";
        int    idCid  = args.length > 2 ? Integer.parseInt(args[2]) : 0;
        int    idEst  = args.length > 3 ? Integer.parseInt(args[3]) : 0;
        String regime = args.length > 4 ? args[4] : "SIMPLES";
        String porta  = args.length > 5 ? args[5] : "3053";

        File saida = File.createTempFile("satfacil-smoke-", ".sql");

        MigracaoConfig c = new MigracaoConfig();
        c.setSistema("satfacil");
        c.setFbArquivo(fdb.getAbsolutePath());
        c.setFbPorta(porta);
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
        final Map<String, int[]> stats = new LinkedHashMap<String, int[]>();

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
            System.out.println("SMOKE FALHOU - estourou 30 min sem concluir.");
            System.exit(1);
        }

        System.out.println("\n=== o que cada step entregou ===");
        for (Map.Entry<String, int[]> e : stats.entrySet()) {
            int[] v = e.getValue();
            System.out.printf("%-22s ins=%-7d ign=%-7d err=%-5d %s%n",
                              e.getKey(), v[0], v[1], v[2], v[3] == 1 ? "OK" : "FALHOU");
        }

        System.out.println("\n=== conferencias ===");
        check(ok[0], "engine concluiu: " + recado);
        for (String nome : OBRIGATORIOS) {
            int[] v = stats.get(nome);
            check(v != null && v[0] > 0, nome + " inseriu alguma coisa");
        }
        for (Object[] e : ESPERADO) {
            String nome = (String) e[0];
            int    alvo = ((Integer) e[1]).intValue();
            int[]  v    = stats.get(nome);
            int    veio = v == null ? -1 : v[0];
            check(veio == alvo, nome + " inseriu " + alvo + " (veio " + veio + ")");
            check(v == null || v[2] == 0, nome + " sem erro");
        }

        check(saida.isFile() && saida.length() > 0, "gerou o .sql");
        conferirSql(saida);

        if (falhas > 0) {
            System.out.println("\nSMOKE FALHOU: " + falhas + " problema(s). SQL em " + saida);
            System.exit(1);
        }
        System.out.println("\nSMOKE OK. SQL em " + saida);
    }

    /**
     * Lê o .sql gerado e confere o que só se vê no texto final.
     *
     * <p>O dump escreve <b>um</b> INSERT por tabela, com todas as tuplas numa linha só —
     * contar linhas que começam com INSERT não mede nada (o primeiro corte deste smoke
     * dizia "1 produto" com 114 migrados).
     */
    private static void conferirSql(File sql) throws Exception {
        String txt = lerTudo(sql);

        check(txt.indexOf("INSERT INTO `produto` VALUES ") >= 0, ".sql tem o INSERT de produto");

        // estoquesaldo so' recebe quem ficou com saldo. Os 86 negativos foram zerados pelo
        // AjusteGeralStep (CONTRATO_MIGRACAO.md §5), entao tem de sobrar exatamente 9.
        int saldos = contarTuplas(txt, "estoquesaldo");
        check(saldos == PRODUTOS_COM_ESTOQUE,
              "estoquesaldo com os " + PRODUTOS_COM_ESTOQUE + " produtos com saldo (veio " + saldos + ")");

        // Cliente e fornecedor ficam so' com as 2 linhas de fabrica cada (§2).
        check(contarTuplas(txt, "cliente") == 2, "cliente so' com as 2 linhas de fabrica");
        check(contarTuplas(txt, "fornecedor") == 2, "fornecedor so' com as 2 linhas de fabrica");
    }

    /**
     * Quantas tuplas o INSERT daquela tabela traz. Só serve para tabela de valores
     * numéricos: conta {@code "),("}, que dentro de um texto daria falso positivo.
     */
    private static int contarTuplas(String txt, String tabela) {
        String marca = "INSERT INTO `" + tabela + "` VALUES ";
        int i = txt.indexOf(marca);
        if (i < 0) return 0;
        int fim = txt.indexOf(";\n", i);
        if (fim < 0) fim = txt.length();
        String corpo = txt.substring(i + marca.length(), fim);
        int n = 1, p = 0;
        while ((p = corpo.indexOf("),(", p)) >= 0) { n++; p += 3; }
        return n;
    }

    private static String lerTudo(File f) throws Exception {
        java.io.InputStream in = new java.io.FileInputStream(f);
        try {
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), "UTF-8");
        } finally { in.close(); }
    }

    private static void check(boolean cond, String oque) {
        System.out.println((cond ? "  [ok] " : "  [FALHOU] ") + oque);
        if (!cond) falhas++;
    }
}

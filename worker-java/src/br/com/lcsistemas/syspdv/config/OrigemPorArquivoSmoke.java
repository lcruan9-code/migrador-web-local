package br.com.lcsistemas.syspdv.config;

/**
 * Fixa a escolha da origem quando um sistema existe em mais de um banco.
 *
 * <p>Caso que motivou: o SYSPDV ganhou versão em SQL Server e <b>não</b> deixou de vender a de
 * Firebird. Antes, o tipo de origem era amarrado ao nome do sistema, então o mesmo "syspdv" só
 * podia ter um banco — e o cliente que chegasse com {@code .BAK} seria tratado como Firebird.
 * Agora quem decide é a extensão do arquivo que o operador enviou.
 *
 * <p>Roda sem banco e sem Docker.
 */
public class OrigemPorArquivoSmoke {

    private static int falhas = 0;

    public static void main(String[] args) {
        syspdvAceitaOsDoisBancos();
        sistemaSemVarianteIgnoraExtensao();
        familiaPelaExtensao();

        System.out.println(falhas == 0
            ? "\nSMOKE OK — origem escolhida pelo arquivo conforme.\n"
            : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void syspdvAceitaOsDoisBancos() {
        System.out.println("=== SYSPDV: Firebird e SQL Server no mesmo sistema ===");
        check("firebird".equals(RegistroSistemas.origem("syspdv", "C:/tmp/SYSPDV.FDB").tipo),
              ".FDB → firebird");
        check("firebird".equals(RegistroSistemas.origem("syspdv", "C:/tmp/backup.fbk").tipo),
              ".fbk → firebird");
        RegistroSistemas.Origem ms = RegistroSistemas.origem(
            "syspdv", "C:/tmp/Syspdv_Diario-Wednesday-full.BAK");
        check("sqlserver".equals(ms.tipo), ".BAK → sqlserver");
        check("dbo".equals(ms.schema), "schema do SYSPDV em SQL Server é dbo, deu '" + ms.schema + "'");
        check("syspdv".equals(ms.database), "banco restaurado se chama syspdv, deu '" + ms.database + "'");
        check("sqlserver".equals(RegistroSistemas.origem("syspdv", "C:/tmp/dados.mdf").tipo),
              ".mdf → sqlserver");

        // Sem arquivo (ou compactado, que só se resolve depois de extrair): fica no default.
        check("firebird".equals(RegistroSistemas.origem("syspdv", null).tipo),
              "sem arquivo → o default do sistema (firebird)");
        check("firebird".equals(RegistroSistemas.origem("syspdv", "C:/tmp/tudo.rar").tipo),
              ".rar não decide nada — o que vale é o arquivo de dentro");
    }

    private static void sistemaSemVarianteIgnoraExtensao() {
        System.out.println("\n=== sistema sem variante não muda de banco por causa da extensão ===");
        // arpa é PostgreSQL e só; um .bak ali é erro do operador, e quem reclama é a conexão,
        // com mensagem melhor do que um chute de tipo no registro.
        check("postgres".equals(RegistroSistemas.origem("arpa", "C:/tmp/qualquer.bak").tipo),
              "arpa continua postgres mesmo recebendo .bak");
        check("firebird".equals(RegistroSistemas.origem("galago", "C:/tmp/x.bak").tipo),
              "galago continua firebird mesmo recebendo .bak");
        check(RegistroSistemas.origem("galago", "C:/tmp/x.FDB").tipo
                  .equals(RegistroSistemas.origem("galago").tipo),
              "com uma origem só, a versão com arquivo devolve o mesmo que a sem");
    }

    private static void familiaPelaExtensao() {
        System.out.println("\n=== família de banco pela extensão ===");
        check("firebird".equals(RegistroSistemas.familiaDoArquivo("a.FDB")), "FDB");
        check("firebird".equals(RegistroSistemas.familiaDoArquivo("a.gdb")), "gdb");
        check("sqlserver".equals(RegistroSistemas.familiaDoArquivo("a.bak")), "bak");
        check("sqlserver".equals(RegistroSistemas.familiaDoArquivo("a.TRN")), "TRN");
        check("postgres".equals(RegistroSistemas.familiaDoArquivo("a.backup")), "backup");
        check("excel".equals(RegistroSistemas.familiaDoArquivo("a.xlsx")), "xlsx");
        check(RegistroSistemas.familiaDoArquivo("a.rar") == null, "rar não afirma nada");
        check(RegistroSistemas.familiaDoArquivo(null) == null, "null não afirma nada");
        check("sqlserver".equals(RegistroSistemas.familiaDoArquivo("C:\\um caminho\\com espaco\\x.BAK")),
              "caminho completo do Windows");
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }
}

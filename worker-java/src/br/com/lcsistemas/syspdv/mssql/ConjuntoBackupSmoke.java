package br.com.lcsistemas.syspdv.mssql;

/**
 * Fixa a leitura da data do cabecalho do .BAK.
 *
 * <p>O caso que isto trava: em 18/09/2026 o aviso ao operador saiu como "restaurando o de
 * 7296-01-08". O RESTORE HEADERONLY devolve ~50 colunas e varias parecem data — ha' campos de
 * expiracao e checkpoint com valores fora de calendario. Um aviso com data errada e' pior que
 * um sem data: ele parece conferido.
 */
public class ConjuntoBackupSmoke {

    private static int falhas = 0;

    public static void main(String[] args) {
        System.out.println("=== datas de backup de verdade ===");
        eq("2026-09-15 17:49:05", GerenciadorSqlServer.dataPlausivel("2026-09-15 17:49:05.000"),
           "data real passa, sem os milissegundos");
        eq("2026-05-16 08:39:46", GerenciadorSqlServer.dataPlausivel(" 2026-05-16 08:39:46.000 "),
           "espacos em volta nao atrapalham");
        eq("1999-12-31", GerenciadorSqlServer.dataPlausivel("1999-12-31"),
           "data sem hora tambem vale");

        System.out.println("");
        System.out.println("=== o que NAO pode virar data de backup ===");
        eq(null, GerenciadorSqlServer.dataPlausivel("7296-01-08 00:01:03.000"),
           "7296 e' lixo de checkpoint — foi o que vazou para o operador");
        eq(null, GerenciadorSqlServer.dataPlausivel("9999-12-31 23:59:59.000"),
           "9999 e' expiracao, nao inicio de backup");
        eq(null, GerenciadorSqlServer.dataPlausivel("1900-01-01 00:00:00.000"),
           "1900 e' o zero do SQL Server, nao uma data");
        eq(null, GerenciadorSqlServer.dataPlausivel("Hiper - Full"), "texto nao e' data");
        eq(null, GerenciadorSqlServer.dataPlausivel("12345"), "numero solto nao e' data");
        eq(null, GerenciadorSqlServer.dataPlausivel(""), "vazio nao quebra");

        System.out.println(falhas == 0 ? "\nSMOKE OK — leitura do cabecalho do .BAK conforme.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void eq(String esperado, String obtido, String msg) {
        boolean ok = (esperado == null) ? (obtido == null) : esperado.equals(obtido);
        System.out.println((ok ? "  ok    " : "  FALHA ") + msg
            + (ok ? "" : "  (esperava " + esperado + ", veio " + obtido + ")"));
        if (!ok) falhas++;
    }
}

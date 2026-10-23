package br.com.lcsistemas.syspdv.mysqldump;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * O arquivo de entrega não pode prender o banco de destino.
 *
 * <p>O cabeçalho do dump do LC trazia {@code CREATE DATABASE IF NOT EXISTS lc_sistemas;} e
 * {@code USE lc_sistemas;}, para imitar o dump original ao pé da letra. O efeito colateral
 * só apareceu no uso: na <b>exportação para um CNPJ novo</b> — e em qualquer restauração
 * num banco de outro nome — o operador não tinha como escolher o destino, porque o próprio
 * arquivo já mandava. Tinha que editar o {@code .sql} à mão antes de importar.
 *
 * <p>Isto aqui existe para a conveniência de imitar o dump não voltar por descuido: é uma
 * linha fácil de reintroduzir e o estrago só aparece na mão de quem restaura.
 */
public class CabecalhoEntregaSmoke {

    public static void main(String[] args) throws Exception {
        File tmp = File.createTempFile("cabecalho-entrega", ".sql");
        tmp.deleteOnExit();

        Method m = GerenciadorMysqlDump.class
                .getDeclaredMethod("escreverCabecalhoLc", File.class);
        m.setAccessible(true);
        m.invoke(null, tmp);

        String cab = new String(Files.readAllBytes(tmp.toPath()), StandardCharsets.UTF_8);
        String semAcento = cab.toUpperCase();
        int falhas = 0;

        falhas += check(!semAcento.contains("CREATE DATABASE"),
                "o cabecalho NAO cria banco (quem restaura escolhe onde)");
        falhas += check(!semAcento.contains("USE " + GerenciadorMysqlDump.BANCO_LC.toUpperCase()),
                "o cabecalho NAO faz USE (idem)");
        // O que o cabecalho PRECISA continuar trazendo, senao acento vira lixo na restauracao.
        falhas += check(cab.contains("SET NAMES utf8"),
                "o cabecalho mantem o SET NAMES utf8");
        falhas += check(cab.contains("FOREIGN_KEY_CHECKS=0"),
                "o cabecalho mantem FOREIGN_KEY_CHECKS=0");

        System.out.println(falhas == 0
                ? "\nSMOKE OK - o arquivo de entrega nao prende o banco de destino.\n"
                : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static int check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "FALHA ") + msg);
        return ok ? 0 : 1;
    }
}

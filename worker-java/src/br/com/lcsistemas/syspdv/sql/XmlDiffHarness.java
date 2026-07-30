package br.com.lcsistemas.syspdv.sql;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;

/**
 * Teste closed-loop de fidelidade do XmlFileWriter contra a amostra da PRODO Super Car.
 *
 * Passos (mesma URL de flags da produção):
 *  1) H2 in-memory + CREATE SCHEMA lc_sistemas + SET SCHEMA;
 *  2) bootstrap banco_novo.sql (todas as tabelas + referências: cidades/estados/cfop/cst);
 *  3) carrega o .sql da amostra (drop/recreate/populate das 16 tabelas migradas);
 *  4) roda XmlFileWriter -> nosso XML.
 *
 * Uso:
 *   java -cp "bin;lib/*" br.com.lcsistemas.syspdv.sql.XmlDiffHarness <amostra.sql> <saida.xml>
 */
public class XmlDiffHarness {
    public static void main(String[] a) throws Exception {
        if (a.length < 2) {
            System.err.println("Uso: XmlDiffHarness <amostra.sql> <saida.xml>");
            System.exit(2);
        }
        String sampleSql = a[0];
        String outXml = a[1];
        String url = "jdbc:h2:mem:xmldiff;MODE=MySQL;DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1";
        try (Connection c = DriverManager.getConnection(url, "sa", "")) {
            c.createStatement().execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            c.createStatement().execute("SET SCHEMA lc_sistemas");
            SqlFileRunner.runFromResource(c, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", null);
            try (InputStream is = new FileInputStream(sampleSql)) {
                SqlFileRunner.run(c, is, null);
            }
            Path out = Paths.get(outXml);
            new XmlFileWriter(out, new MigracaoConfig()).writeFromConnection(c);
            System.out.println("XML gerado: " + out.toAbsolutePath());
        }
    }
}

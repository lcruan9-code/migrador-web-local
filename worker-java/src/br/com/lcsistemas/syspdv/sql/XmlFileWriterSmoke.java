package br.com.lcsistemas.syspdv.sql;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import java.nio.file.*;
import java.sql.*;

public class XmlFileWriterSmoke {
    public static void main(String[] a) throws Exception {
        String url = "jdbc:h2:mem:xmlsmoke;MODE=MySQL;DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1";
        try (Connection c = DriverManager.getConnection(url, "sa", "")) {
            // Igual ao bootstrap real (MigracaoEngine): o script banco_novo.sql tem
            // "CREATE DATABASE IF NOT EXISTS lc_sistemas;" / "USE lc_sistemas;", mas o
            // SqlFileRunner ignora esses comandos (H2 não suporta CREATE DATABASE/USE).
            // O schema precisa existir antes de rodar o script.
            c.createStatement().execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            c.createStatement().execute("SET SCHEMA lc_sistemas");
            SqlFileRunner.runFromResource(c, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", null);
            c.createStatement().execute(
                "INSERT INTO lc_sistemas.categoria(id,nome,comissao,pode_gourmet,datahora_alteracao,ativo) " +
                "VALUES (99,'TESTE',0.0,'SIM','2026-01-01 00:00:00',1)");
            c.createStatement().execute("DELETE FROM lc_sistemas.cst");
            c.createStatement().execute(
                "INSERT INTO lc_sistemas.cst(id,codigotributario,codigofiscal,descricao,icms,tabela,pode_nfe,pode_cte,ativo) " +
                "VALUES (1,'00','0','Tributada',0.0,'A','SIM','NAO',1)");
            Path out = Files.createTempFile("exportacaoTabelas", ".xml");
            new XmlFileWriter(out, new MigracaoConfig()).writeFromConnection(c);
            String xml = new String(Files.readAllBytes(out), "ISO-8859-1");
            boolean ok = xml.contains("<Categorias>") && xml.contains("<categoria>")
                && xml.indexOf("<ativo>") < xml.indexOf("<comissao>"); // ordem alfabética
            System.out.println(ok ? "SMOKE OK" : "SMOKE FALHOU");
            boolean cstOk = xml.contains("<codigo_tributario>00</codigo_tributario>") && !xml.contains("<codigotributario>");
            System.out.println(cstOk ? "CST RENOME OK" : "CST RENOME FALHOU");
            System.out.println(xml.substring(0, Math.min(600, xml.length())));
        }
    }
}

package br.com.lcsistemas.syspdv.sql;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import java.nio.file.*;
import java.sql.*;
import java.util.List;

/**
 * Smoke do pacote LC WEB 3.2.1: monta um H2 com o schema real, insere registros
 * suficientes para forçar LOTE (mais de um arquivo) e valida a estrutura gerada.
 */
public class PacoteWebSmoke {

    public static void main(String[] a) throws Exception {
        String url = "jdbc:h2:mem:pacoteweb;MODE=MySQL;DATABASE_TO_UPPER=FALSE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1";
        try (Connection c = DriverManager.getConnection(url, "sa", "")) {
            c.createStatement().execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
            c.createStatement().execute("SET SCHEMA lc_sistemas");
            SqlFileRunner.runFromResource(c, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", null);

            // categoria: 1 registro -> deve gerar categorias_001.xml
            c.createStatement().execute(
                "INSERT INTO lc_sistemas.categoria(id,nome,comissao,pode_gourmet,datahora_alteracao,ativo) "
                + "VALUES (99,'MERCEARIA',0.0,'SIM','2026-01-01 00:00:00',1)");

            // cliente: 2500 registros com lote de 2000 -> cliente_001 e cliente_002
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO lc_sistemas.cliente(id,nome,tipo,id_pais,id_estado,id_cidade," + "id_estado2,id_cidade2,id_empresa,id_clientecanal,ativo) " + "VALUES (?,?,'F',34,1,1,1,1,1,0,1)")) {
                for (int i = 1; i <= 2500; i++) {
                    ps.setInt(1, 1000 + i);
                    ps.setString(2, "CLIENTE TESTE " + i);
                    ps.addBatch();
                    if (i % 500 == 0) ps.executeBatch();
                }
                ps.executeBatch();
            }
            c.commit();

            Path pasta = Files.createTempDirectory("lcweb321");
            MigracaoConfig cfg = new MigracaoConfig();
            cfg.setCnpjDestino("14988683000141");
            List<Path> gerados = new XmlFileWriter(pasta.resolve("dummy.xml"), cfg)
                .escreverPacoteWeb(pasta, c);

            System.out.println("=== arquivos gerados (" + gerados.size() + ") ===");
            for (Path p : gerados) {
                System.out.println("  " + p.getFileName() + "  (" + Files.size(p) + " bytes)");
            }

            // Validações objetivas
            String empresa = ler(pasta.resolve("empresa_001.xml"));
            check(empresa.startsWith("<?xml version=\"1.0\" encoding=\"ISO-8859-1\""), "cabecalho ISO-8859-1");
            check(empresa.contains("<TabelasWeb>"), "raiz <TabelasWeb>");
            check(!empresa.contains("<Tabelas>"), "NAO usa a raiz antiga <Tabelas>");
            check(empresa.contains("<cnpj>14988683000141</cnpj>"), "cnpj do config na Empresa");

            String config = ler(pasta.resolve("config_001.xml"));
            check(config.contains("<Config>") && config.contains("<timezone>"), "config_001 com <Config><timezone>");

            check(Files.exists(pasta.resolve("cliente_001.xml")), "cliente_001 existe");
            check(Files.exists(pasta.resolve("cliente_002.xml")), "cliente_002 existe (lote de 2000)");
            check(!Files.exists(pasta.resolve("cliente_003.xml")), "nao gerou lote extra");
            int totalCli;
            try (Statement st = c.createStatement();
                 ResultSet r = st.executeQuery("SELECT COUNT(*) FROM lc_sistemas.cliente")) {
                r.next(); totalCli = r.getInt(1);   // 2500 inseridos + os fixos do banco_novo
            }
            check(contar(ler(pasta.resolve("cliente_001.xml")), "<cliente>") == 2000, "lote 1 com 2000 registros");
            check(contar(ler(pasta.resolve("cliente_002.xml")), "<cliente>") == totalCli - 2000,
                  "lote 2 com o resto (" + (totalCli - 2000) + " de " + totalCli + ")");
            String cli2 = ler(pasta.resolve("cliente_002.xml"));
            check(cli2.contains("<TabelasWeb>") && cli2.contains("<Cliente>"), "lote fecha wrapper e raiz");
            check(cli2.trim().endsWith("</TabelasWeb>"), "lote termina em </TabelasWeb>");

            check(Files.exists(pasta.resolve("categorias_001.xml")), "categorias_001 existe (1 registro)");
            check(!Files.exists(pasta.resolve("produtos_001.xml")), "produto vazio -> sem arquivo");
            check(!Files.exists(pasta.resolve("receber_001.xml")), "receber vazio -> sem arquivo");
            for (String proibido : new String[]{"ncm_001.xml","cest_001.xml","cfop_001.xml","cst_001.xml"}) {
                check(!Files.exists(pasta.resolve(proibido)), "nao exporta " + proibido);
            }

            // zip com tudo na raiz
            Path zip = pasta.resolve("MIGRACAO_TESTE_lcweb.zip");
            ArquivoEmpacotador.ziparPasta(pasta, zip);
            check(Files.size(zip) > 0, "zip gerado");

            System.out.println(falhas == 0 ? "\nSMOKE OK — pacote 3.2.1 conforme.\n"
                                           : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
            System.exit(falhas == 0 ? 0 : 1);
        }
    }

    static int falhas = 0;
    static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }
    static String ler(Path p) throws Exception {
        return new String(Files.readAllBytes(p), "ISO-8859-1");
    }
    static int contar(String s, String tag) {
        int n = 0, i = 0;
        while ((i = s.indexOf(tag, i)) >= 0) { n++; i += tag.length(); }
        return n;
    }
}

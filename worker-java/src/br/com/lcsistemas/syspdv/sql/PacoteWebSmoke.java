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
            // receber: seis titulos que cobrem o filtro e a conta do saldo (ver abaixo).
            inserirTitulos(c);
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
            conferirReceber(pasta);
            conferirPagamento(pasta, c);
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

    /**
     * Os titulos do smoke do receber: tres que entram e tres que o filtro do LC WEB barra.
     *
     * <p>Colunas: id, id_cliente, tipo, status, valor_original, valor_rec, juros_rec,
     * multa_rec, valor_desconto.
     */
    private static void inserirTitulos(Connection c) throws SQLException {
        Object[][] linhas = {
            // ENTRAM
            { 1, 10, "FD", "CA", 1000.00,   0.00,  0.00, 0.00,  0.00 }, // nada recebido
            { 2, 11, "FV", "CA", 1000.00, 300.00,  0.00, 0.00, 50.00 }, // parcial + desconto
            { 3, 12, "FD", "CA", 1000.00, 120.00, 15.00, 5.00,  0.00 }, // com juros e multa
            // FICAM DE FORA
            { 4, 13, "FD", "CB",  900.00,   0.00,  0.00, 0.00,  0.00 }, // status != CA (baixado)
            { 5,  2, "FD", "CA",  700.00,   0.00,  0.00, 0.00,  0.00 }, // id_cliente <= 2
            { 6, 14, "FP", "CA",  600.00,   0.00,  0.00, 0.00,  0.00 }, // tipo fora de FD/FV
        };
        String sql = "INSERT INTO lc_sistemas.receber(id,id_cliente,id_empresa,id_usuario,"
            + "id_cobrador,id_vendedor,id_operador,id_pagamento,id_planocontas,id_contamovimento,"
            + "id_convenio,tipo,status,documento,n_documento,lancamento,emissao,vencimento,"
            + "parcela,valor_original,valor_rec,juros_rec,multa_rec,valor_desconto) "
            + "VALUES (?,?,1,1,1,1,1,6,29,1,1,?,?,'00','1','2026-01-10','2026-01-10 00:00:00',"
            + "'2026-02-10','1/1',?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (Object[] l : linhas) {
                ps.setInt(1, (Integer) l[0]);
                ps.setInt(2, (Integer) l[1]);
                ps.setString(3, (String) l[2]);
                ps.setString(4, (String) l[3]);
                for (int i = 4; i < 9; i++) ps.setDouble(i + 1, (Double) l[i]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /**
     * O receber do pacote web, como o LC ERP passou a mandar (atualizacao de out/2026).
     *
     * <p>Duas regras, as duas do {@code IEArquivo.exportarLcWeb}:
     * <ul>
     *   <li>so' entra {@code tipo in ('FD','FV') and status = 'CA' and id_cliente > 2};</li>
     *   <li>cada titulo leva o {@code valorAReceber}, que e'
     *       {@code valor_original - (valor_rec - juros_rec - multa_rec) - valor_desconto}.</li>
     * </ul>
     *
     * <p>O caso 3 e' o que prova o sinal de dentro do parenteses: dos 140 recebidos, 20 eram
     * juros e multa, que nao abatem divida. Saldo = 1000 - (120-15-5) = 900, nao 860.
     */
    private static void conferirReceber(Path pasta) throws Exception {
        Path arq = pasta.resolve("receber_001.xml");
        check(Files.exists(arq), "receber_001 existe (tem titulo em aberto)");
        String xml = ler(arq);
        check(contar(xml, "<receber>") == 3, "o filtro do WEB deixa 3 dos 6 titulos");
        for (String fora : new String[]{"<id>4</id>", "<id>5</id>", "<id>6</id>"}) {
            check(!xml.contains(fora), "ficou de fora: " + fora);
        }
        check(xml.contains("<valorAReceber>1000.0</valorAReceber>"), "sem baixa: saldo = original");
        check(xml.contains("<valorAReceber>650.0</valorAReceber>"), "parcial + desconto: 1000-300-50");
        check(xml.contains("<valorAReceber>900.0</valorAReceber>"),
              "juros e multa recebidos NAO abatem: 1000-(120-15-5)");
    }

    static int falhas = 0;
    /**
     * As formas de pagamento do pacote LC WEB.
     *
     * <p><b>O defeito que isto trava</b> (04/11/2026, cliente MULHER BRASILEIRA): o pacote saía
     * com o elemento {@code <pagameno>}, typo do ERP antigo que o código preservava de propósito.
     * O LC 3.2.1_17 corrigiu o nome — {@code IETabela.EstruturaExportacaoWeb} do {@code PI.jar}
     * declara {@code @XmlElement(name="pagamento")} e não tem "pagameno" em lugar nenhum —, e
     * com o nome velho o JAXB do LC WEB não casa o elemento: a lista chega <b>vazia</b> e o
     * cliente fica sem forma de pagamento nenhuma. Nada quebra, nada avisa.
     *
     * <p>Junto vinha um segundo defeito, que só apareceu porque ninguém olhava este arquivo: o
     * recorte do snapshot procurava {@code "    <Pagamento>\n"} num recurso CRLF, achava -1
     * sempre, e o fallback mudo mandava o dump do H2. Deu certo por acidente — o H2 tem as 15
     * formas padrão do LC e o snapshot tinha 1 registro da amostra — mas faltava o aninhado
     * {@code <contaMovimento>} que a entidade do LC tem.
     */
    static void conferirPagamento(Path pasta, Connection c) throws Exception {
        Path arq = pasta.resolve("pagamento_001.xml");
        check(Files.exists(arq), "pagamento_001 existe (sempre sai, como no ERP)");
        String xml = ler(arq);

        check(!xml.contains("<pagameno>"),
              "NAO usa o typo <pagameno> do ERP antigo (o LC WEB ignora e a lista chega vazia)");
        check(xml.contains("<Pagamento>") && xml.contains("<pagamento>"),
              "wrapper <Pagamento> com registro <pagamento>, como o IETabela do LC declara");

        int naTabela;
        try (Statement st = c.createStatement();
             ResultSet r = st.executeQuery("SELECT COUNT(*) FROM lc_sistemas.pagamento")) {
            r.next(); naTabela = r.getInt(1);
        }
        int noXml = contar(xml, "<pagamento>");
        check(noXml == naTabela,
              "exporta as " + naTabela + " formas do destino (saiu " + noXml + ")");
        check(naTabela >= 15, "o destino traz as formas padrao do LC (" + naTabela + ")");

        for (String forma : new String[]{ "DINHEIRO", "PIX", "C. CREDITO", "C. DEBITO", "A PRAZO" }) {
            check(xml.contains("<nome>" + forma + "</nome>"), "forma padrao presente: " + forma);
        }

        check(contar(xml, "<contaMovimento>") == noXml,
              "toda forma leva o aninhado <contaMovimento> (a entidade do LC tem o campo)");
        check(xml.contains("<contaBancariaLC>") && xml.contains("<id_contabancaria>0</id_contabancaria>"),
              "o aninhado tem contaBancariaLC/id_contabancaria, como o LC escreve");
        // A ordem é alfabética (TreeMap, igual ao JAXB): conferencia_cega < contaMovimento <
        // datahora_alteracao. Se alguém trocar a estrutura de frags, isto pega.
        check(xml.indexOf("<conferencia_cega>") < xml.indexOf("<contaMovimento>")
              && xml.indexOf("<contaMovimento>") < xml.indexOf("<datahora_alteracao>"),
              "contaMovimento entra na posicao alfabetica certa");
    }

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

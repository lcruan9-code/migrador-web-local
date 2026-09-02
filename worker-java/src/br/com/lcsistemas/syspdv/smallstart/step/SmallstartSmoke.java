package br.com.lcsistemas.syspdv.smallstart.step;

import br.com.lcsistemas.syspdv.config.MigracaoConfig;
import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.sql.SqlFileRunner;

import java.sql.*;

/**
 * Execução seca do SMALL START — o portão que roda sem banco de cliente.
 *
 * <p>Monta uma ORIGEM sintética em H2 com as cinco tabelas que o script usa
 * (ESTOQUE, CLIFOR, CODEBAR, RECEBER, PAGAR) e um DESTINO com o {@code banco_novo} real.
 * Valida o que dá para validar sem o cliente: as consultas rodam, os filtros do script pegam,
 * as FKs resolvem pelos mapas, o CST sai pelo regime e os contadores fecham.
 *
 * <p>O que <b>não</b> prova: que os nomes de tabela/coluna batem com o Firebird real do
 * Small Start. Isso só o banco de um cliente responde — por isso a tarja no portal segue
 * "Mapeado".
 */
public class SmallstartSmoke {

    private static int falhas = 0;

    public static void main(String[] args) throws Exception {
        try (Connection origem = abrirOrigem(); Connection destino = abrirDestino()) {
            MigracaoConfig cfg = new MigracaoConfig();
            cfg.setSistema("smallstart");
            cfg.setRegimeTributario("SIMPLES");
            cfg.setCidadeDefaultId(1);
            cfg.setEstadoDefaultId(1);
            MigracaoContext ctx = new MigracaoContext(cfg);
            ctx.setOrigemConn(origem);
            ctx.setDestinoConn(destino);

            System.out.println("=== cadastros de apoio (do ESTOQUE) ===");
            new SmallstartCadastrosStep.Unidade().execute(ctx);
            check(existe(destino, "SELECT 1 FROM lc_sistemas.unidade WHERE descricao = 'CX'"),
                  "unidade CX criada a partir de ESTOQUE.MEDIDA");
            new SmallstartCadastrosStep.Ncm().execute(ctx);
            check(existe(destino, "SELECT 1 FROM lc_sistemas.ncm WHERE codigo = '10063021'"),
                  "ncm 10063021 (ponto removido, 8 dígitos)");
            check(!existe(destino, "SELECT 1 FROM lc_sistemas.ncm WHERE codigo = '123'"),
                  "ncm curto descartado");
            new SmallstartCadastrosStep.Cest().execute(ctx);
            check(existe(destino, "SELECT 1 FROM lc_sistemas.cest WHERE cest = '1700100'"),
                  "cest 1700100 (7 dígitos)");
            new SmallstartCadastrosStep.Categoria().execute(ctx);
            check(existe(destino, "SELECT 1 FROM lc_sistemas.categoria WHERE nome = 'MERCEARIA'"),
                  "categoria MERCEARIA criada");
            check(!existe(destino, "SELECT 1 FROM lc_sistemas.categoria WHERE UPPER(nome) = 'DIVERSOS'"),
                  "categoria genérica 'Diversos' não migrada");

            System.out.println("\n=== fornecedor (CLIFOR citado em ESTOQUE.FORNECEDOR) ===");
            new SmallstartFornecedorStep().execute(ctx);
            check(conta(destino, "fornecedor", "id > 2") == 1, "só 1 dos 4 CLIFOR virou fornecedor");
            check(um(destino, "SELECT nome FROM lc_sistemas.fornecedor WHERE id > 2").equals("DISTRIBUIDORA NORTE"),
                  "fornecedor certo, em maiúsculas");
            check(!um(destino, "SELECT fone FROM lc_sistemas.fornecedor WHERE id > 2").isEmpty(),
                  "telefone na coluna própria, não só na obs");
            check(um(destino, "SELECT obs FROM lc_sistemas.fornecedor WHERE id > 2").contains("MIGRACAO SMALLSTART"),
                  "obs com o carimbo do script");

            System.out.println("\n=== produto ===");
            new SmallstartProdutoStep().execute(ctx);
            check(conta(destino, "produto", "1=1") == 3, "3 produtos (o sem descrição fica fora)");
            check(um(destino, "SELECT nome FROM lc_sistemas.produto WHERE codigo = '1'").equals("ARROZ 5KG"),
                  "nome do LC vem de ESTOQUE.DESCRICAO (invertido, como o script)");
            check(um(destino, "SELECT codigo_barras FROM lc_sistemas.produto WHERE codigo = '1'").equals("7891234567895"),
                  "código de barras vindo do CODEBAR");
            check(um(destino, "SELECT referencia FROM lc_sistemas.produto WHERE codigo = '2'").isEmpty(),
                  "referência 'SEM GTIN' virou vazio");
            check(um(destino, "SELECT trib_genero FROM lc_sistemas.produto WHERE codigo = '1'").equals("10"),
                  "trib_genero = 2 primeiros dígitos do NCM");
            check(!um(destino, "SELECT id_ncm FROM lc_sistemas.produto WHERE codigo = '1'").equals("null"),
                  "id_ncm resolvido");
            check(!um(destino, "SELECT id_fornecedor FROM lc_sistemas.produto WHERE codigo = '1'").equals("null"),
                  "id_fornecedor resolvido pelo nome");
            check(um(destino, "SELECT preco_promocao FROM lc_sistemas.produto WHERE codigo = '3'").startsWith("9"),
                  "promoção cai no OFFPROMO quando ONPROMO é 0");
            String cstSimples = um(destino, "SELECT c.tabela FROM lc_sistemas.produto p "
                + "INNER JOIN lc_sistemas.cst c ON c.id = p.id_cst WHERE p.codigo = '1'");
            check("B".equals(cstSimples), "regime SIMPLES resolveu CST na tabela B (CSOSN)");
            check(um(destino, "SELECT id_cfop FROM lc_sistemas.produto WHERE codigo = '1'").equals("289"),
                  "CFOP 289 (padrão do CASE do script)");

            System.out.println("\n=== cliente ===");
            new SmallstartClienteStep().execute(ctx);
            check(conta(destino, "cliente", "id > 2") == 2, "2 clientes (fornecedor e balcão fora)");
            check(!existe(destino, "SELECT 1 FROM lc_sistemas.cliente WHERE UPPER(nome) LIKE '%CONSUMIDOR%' AND id > 2"),
                  "consumidor de balcão não migrado");
            check(!um(destino, "SELECT telefone FROM lc_sistemas.cliente WHERE numero_cartao = '100'").isEmpty(),
                  "telefone do cliente na coluna própria");
            check(um(destino, "SELECT rg FROM lc_sistemas.cliente WHERE numero_cartao = '100'").equals("IE-PF"),
                  "pessoa física: IE vai para rg (regra do script)");

            System.out.println("\n=== financeiro (só títulos em aberto) ===");
            new SmallstartFinanceiroStep.Receber().execute(ctx);
            check(conta(destino, "receber", "1=1") == 1, "1 receber em aberto (pago e sem cliente fora)");
            check(um(destino, "SELECT parcela FROM lc_sistemas.receber").equals("1/1"), "parcela 1/1");
            check(um(destino, "SELECT obs FROM lc_sistemas.receber").startsWith("CLIENTE: "), "obs com cliente e histórico");
            new SmallstartFinanceiroStep.Pagar().execute(ctx);
            check(conta(destino, "pagar", "1=1") == 1, "1 pagar em aberto");
            check(um(destino, "SELECT id_fornecedor FROM lc_sistemas.pagar").equals(
                  um(destino, "SELECT id FROM lc_sistemas.fornecedor WHERE id > 2")),
                  "pagar amarrado no fornecedor certo (por nome)");
        }

        System.out.println(falhas == 0 ? "\nSMOKE OK — Small Start conforme o script.\n"
                                       : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    /** Origem sintética com as cinco tabelas do script. */
    private static Connection abrirOrigem() throws SQLException {
        Connection c = DriverManager.getConnection("jdbc:h2:mem:ssorig;DB_CLOSE_DELAY=-1", "sa", "");
        Statement st = c.createStatement();
        st.execute("CREATE TABLE ESTOQUE (CODIGO VARCHAR(20), REFERENCIA VARCHAR(30), "
            + "DESCRICAO VARCHAR(100), NOME VARCHAR(60), PRECO DECIMAL(12,3), CUSTOCOMPR DECIMAL(12,3), "
            + "CUSTOMEDIO DECIMAL(12,3), QTD_ATUAL DECIMAL(12,3), QTD_MINIM DECIMAL(12,3), "
            + "PESO DECIMAL(12,3), \"LOCAL\" VARCHAR(20), COMISSAO DECIMAL(12,3), ONPROMO DECIMAL(12,3), "
            + "OFFPROMO DECIMAL(12,3), CST_PIS_COFINS_SAIDA VARCHAR(2), ALIQ_PIS_SAIDA DECIMAL(12,3), "
            + "ALIQ_COFINS_SAIDA DECIMAL(12,3), CF VARCHAR(12), CEST VARCHAR(10), CST VARCHAR(4), "
            + "CSOSN VARCHAR(4), MEDIDA VARCHAR(10), FORNECEDOR VARCHAR(60))");
        st.execute("CREATE TABLE CLIFOR (REGISTRO VARCHAR(20), NOME VARCHAR(60), CGC VARCHAR(20), "
            + "IE VARCHAR(20), ENDERE VARCHAR(60), COMPLE VARCHAR(60), CEP VARCHAR(12), FONE VARCHAR(20), "
            + "FAX VARCHAR(20), CONTATO VARCHAR(40), EMAIL VARCHAR(60), CREDITO DECIMAL(12,3), "
            + "DATANAS DATE, CADASTRO DATE, CIDADE VARCHAR(60), ESTADO VARCHAR(2))");
        st.execute("CREATE TABLE CODEBAR (CODIGO VARCHAR(20), EAN VARCHAR(30))");
        st.execute("CREATE TABLE RECEBER (NOME VARCHAR(60), DOCUMENTO VARCHAR(20), EMISSAO DATE, "
            + "VENCIMENTO DATE, VALOR_DUPL DECIMAL(12,3), RECEBIMENT DATE, HISTORICO VARCHAR(100))");
        st.execute("CREATE TABLE PAGAR (NOME VARCHAR(60), DOCUMENTO VARCHAR(20), NUMERONF VARCHAR(20), "
            + "EMISSAO DATE, VENCIMENTO DATE, VALOR_DUPL DECIMAL(12,3), PAGAMENTO DATE, HISTORICO VARCHAR(100))");

        st.execute("INSERT INTO ESTOQUE VALUES "
            + "('1','7891','ARROZ 5KG','MERCEARIA',24.9,18.9,18.5,240,10,5.0,'A1',2.0,0,0,'07',0.65,3.0,"
            + "'1006.30.21','1700100','00','102','UN','Distribuidora Norte'),"
            + "('2','SEM GTIN','FEIJAO 1KG','MERCEARIA',8.99,6.4,6.3,180,5,1.0,'A2',2.0,0,0,'07',0.65,3.0,"
            + "'0713.33.19','1700100','00','102','CX','Distribuidora Norte'),"
            + "('3','7893','CAFE 500G','Diversos',16.9,12.8,12.5,96,4,0.5,'B1',1.0,0,9.9,'07',0.65,3.0,"
            + "'123','','00','102','UN',''),"
            + "('4','7894','','MERCEARIA',1.0,1.0,1.0,1,0,0,'',0,0,0,'07',0,0,'','','00','102','UN','')");
        st.execute("INSERT INTO CODEBAR VALUES ('1','7891234567895'), ('9','7899999999999')");
        st.execute("INSERT INTO CLIFOR VALUES "
            + "('100','Maria da Silva','123.456.789-01','IE-PF','RUA A','CASA','65900-000','(99)98888-1010',"
            + "'','Maria','maria@x.com',500,DATE '1990-05-10',DATE '2020-01-15','IMPERATRIZ','MA'),"
            + "('101','Mercadinho Bom Preco','12.345.678/0001-90','IE-PJ','AV B','SALA 2','65901-000',"
            + "'(99)3524-3030','','Joao','contato@x.com',1500,NULL,DATE '2021-03-01','IMPERATRIZ','MA'),"
            + "('102','Distribuidora Norte','98.765.432/0001-10','IE-FORN','ROD BR','','65930-000',"
            + "'(99)3538-6060','(99)3538-6061','Carlos','forn@x.com',0,NULL,NULL,'ACAILANDIA','MA'),"
            + "('103','Clientes Diversos','','','','','','','','','',0,NULL,NULL,'','')");
        st.execute("INSERT INTO RECEBER VALUES "
            + "('Maria da Silva','D1',DATE '2026-02-10',DATE '2026-03-10',189.9,NULL,'VENDA'),"
            + "('Mercadinho Bom Preco','D2',DATE '2026-01-05',DATE '2026-02-05',300.0,DATE '2026-02-01','PAGO'),"
            + "('Cliente Que Nao Existe','D3',DATE '2026-02-11',DATE '2026-03-11',50.0,NULL,'ORFAO')");
        st.execute("INSERT INTO PAGAR VALUES "
            + "('Distribuidora Norte','P1','NF900',DATE '2026-02-01',DATE '2026-03-01',1200.0,NULL,'COMPRA'),"
            + "('Distribuidora Norte','P2','NF800',DATE '2026-01-01',DATE '2026-02-01',400.0,DATE '2026-01-31','PAGO')");
        st.close();
        return c;
    }

    private static Connection abrirDestino() throws Exception {
        Connection c = DriverManager.getConnection(
            "jdbc:h2:mem:ssdest;MODE=MySQL;DATABASE_TO_UPPER=FALSE;"
            + "CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        Statement st = c.createStatement();
        st.execute("CREATE SCHEMA IF NOT EXISTS lc_sistemas");
        st.execute("SET SCHEMA lc_sistemas");
        SqlFileRunner.runFromResource(c, "/br/com/lcsistemas/syspdv/resource/banco_novo.sql", null);
        st.close();
        c.setAutoCommit(false);
        return c;
    }

    // ── apoio ────────────────────────────────────────────────────────────────

    private static boolean existe(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet r = st.executeQuery(sql)) { return r.next(); }
    }

    private static int conta(Connection c, String tabela, String where) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet r = st.executeQuery("SELECT COUNT(*) FROM lc_sistemas." + tabela + " WHERE " + where)) {
            r.next(); return r.getInt(1);
        }
    }

    private static String um(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet r = st.executeQuery(sql)) {
            if (!r.next()) return "(sem linha)";
            String v = r.getString(1);
            return v == null ? "null" : v.trim();
        }
    }

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "  ok   " : "  FALHA ") + msg);
        if (!ok) falhas++;
    }
}

package br.com.lcsistemas.syspdv.extracao;

import br.com.lcsistemas.syspdv.extracao.modelo.ResultadoExtracao;
import br.com.lcsistemas.syspdv.mysqldump.GerenciadorMysqlDump;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIf;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Extração ponta a ponta num banco com DUAS empresas e locais que não seguem a
 * numeração delas.
 *
 * O banco real usado para validar a extração tem uma empresa só, então o caminho
 * multiempresa — justamente onde a decisão de "preservar o local de origem" tem
 * efeito — ficaria coberto apenas por um teste manual feito uma vez. Aqui ele passa
 * a rodar em todo deploy.
 *
 * O fixture repete de propósito a armadilha encontrada na MDV: a <b>empresa 2 usa os
 * locais 3 e 4</b>. Uma implementação que assumisse local = número da empresa, ou que
 * somasse os locais num só, seria reprovada por este teste.
 */
@EnabledIf("br.com.lcsistemas.syspdv.extracao.ExtracaoMultiempresaIntegracaoTest#dockerDisponivel")
class ExtracaoMultiempresaIntegracaoTest {

    private final List<Path> temporarios = new ArrayList<Path>();

    static boolean dockerDisponivel() {
        return GerenciadorMysqlDump.dockerDisponivel(msg -> { });
    }

    @AfterEach
    void limpar() {
        for (Path p : temporarios) {
            try { Files.deleteIfExists(p); } catch (IOException ignored) { }
        }
        temporarios.clear();
    }

    @Test
    @Timeout(value = 15, unit = TimeUnit.MINUTES)
    void cada_saldo_fica_na_empresa_e_no_local_em_que_ja_estava() throws Exception {
        Path dump  = escrever("extracao-multi-", fixture());
        Path saida = Files.createTempFile("extracao-saida-", ".sql");
        temporarios.add(saida);

        ResultadoExtracao r = ExtracaoExecutor.executar(
                "teste-multi", dump.toAbsolutePath().toString(), null, saida.toFile(),
                msg -> System.out.println("[teste] " + msg));

        Path entregue = Path.of(r.getCaminhoArquivo());
        temporarios.add(entregue);
        assertTrue(Files.exists(entregue), "o arquivo entregue nao foi gerado");

        String sql = lerDoZip(entregue.toFile());

        // Lê os saldos do arquivo em vez de casar texto cru: o mysqldump inclui a
        // coluna id no início de cada tupla, e depender da posição dela tornaria o
        // teste frágil a qualquer mudança de schema.
        List<String> saldos = saldosDoDump(sql);

        // A empresa 2 continua nos locais 3 e 4 — não foi remanejada para o local 2.
        assertTrue(saldos.contains("emp2/prod10/local3=3.0000"),
                "o saldo da empresa 2 deveria seguir no local 3; veio " + saldos);
        assertTrue(saldos.contains("emp2/prod10/local4=2.0000"),
                "o saldo da empresa 2 deveria seguir no local 4; veio " + saldos);

        // O mesmo produto aparece nos DOIS locais: os saldos não foram somados num só.
        // Somar esconderia de qual loja é a mercadoria.
        assertEquals(2, contar(saldos, "emp2/prod10/"),
                "o produto 10 deveria ter uma linha por local da empresa 2; veio " + saldos);

        // A empresa 1 segue nos seus dois locais.
        assertTrue(saldos.contains("emp1/prod10/local1=5.0000"), "veio " + saldos);
        assertTrue(saldos.contains("emp1/prod11/local2=7.0000"), "veio " + saldos);

        // Saldo zerado e item que não é PRODUTO ficam fora.
        assertEquals(0, contar(saldos, "prod12/"), "produto com saldo zero entrou: " + saldos);
        assertEquals(0, contar(saldos, "prod13/"), "item que nao e' PRODUTO entrou: " + saldos);

        assertEquals(4, saldos.size(), "deveriam sobrar exatamente 4 saldos; veio " + saldos);

        // Nenhuma coluna de trabalho vaza para o arquivo — quebraria a importação no LC.
        assertFalse(sql.contains("`estoque2`"), "a coluna de trabalho estoque2 vazou para o arquivo");
        assertFalse(sql.contains("`estoque_ajuste`"), "a coluna estoque_ajuste vazou para o arquivo");
    }

    /**
     * Extrai de {@code INSERT INTO `estoquesaldo` VALUES (...)} uma descrição legível
     * por linha: {@code emp<N>/prod<N>/local<N>=<qtd>}.
     */
    private static List<String> saldosDoDump(String sql) {
        List<String> achados = new ArrayList<String>();
        java.util.regex.Matcher insert = java.util.regex.Pattern
                .compile("INSERT INTO `estoquesaldo` VALUES (.*?);", java.util.regex.Pattern.DOTALL)
                .matcher(sql);
        while (insert.find()) {
            java.util.regex.Matcher tupla = java.util.regex.Pattern
                    .compile("\\((\\d+),(\\d+),(\\d+),(\\d+),([0-9.]+)")
                    .matcher(insert.group(1));
            while (tupla.find()) {
                achados.add("emp" + tupla.group(2) + "/prod" + tupla.group(3)
                          + "/local" + tupla.group(4) + "=" + tupla.group(5));
            }
        }
        return achados;
    }

    private static int contar(List<String> linhas, String trecho) {
        int n = 0;
        for (String l : linhas) if (l.contains(trecho)) n++;
        return n;
    }

    // ── Fixture ─────────────────────────────────────────────────────────────

    /**
     * Banco mínimo com o que a extração toca. Duas empresas; a segunda com dois
     * locais cuja numeração não acompanha a dela.
     */
    private static String fixture() {
        return String.join("\n",
            "CREATE DATABASE IF NOT EXISTS lc;",
            "USE lc;",
            "CREATE TABLE empresa (id INT PRIMARY KEY, nome VARCHAR(80), cnpj VARCHAR(20)) ENGINE=InnoDB;",
            "INSERT INTO empresa VALUES (1,'MATRIZ','11.111.111/0001-11'),(2,'FILIAL','22.222.222/0001-22');",

            "CREATE TABLE localestoque (id INT PRIMARY KEY, id_empresa INT, nome VARCHAR(60), ativo TINYINT) ENGINE=InnoDB;",
            "INSERT INTO localestoque VALUES (1,1,'LOJA',1),(2,1,'DEPOSITO',1),(3,2,'LOJA',1),(4,2,'DEPOSITO',1);",

            "CREATE TABLE produto (id INT PRIMARY KEY, nome VARCHAR(80), tipo_produto VARCHAR(20),",
            "  estoque DECIMAL(18,4) DEFAULT 0, id_grupotributacao INT DEFAULT 1, id_cst INT DEFAULT 14,",
            "  id_cfop INT DEFAULT 289, id_ncm INT DEFAULT 1, id_cest INT DEFAULT 1,",
            "  trib_pissaida VARCHAR(4) DEFAULT '07', trib_cofinssaida VARCHAR(4) DEFAULT '07',",
            "  trib_ipisaida VARCHAR(4) DEFAULT '53', trib_genero VARCHAR(4) DEFAULT '00',",
            "  origem_produto VARCHAR(2) DEFAULT '0', trib_icmsaliqsaida DECIMAL(10,4) DEFAULT 0,",
            "  trib_pisaliqsaida DECIMAL(10,4) DEFAULT 0, trib_cofinsaliqsaida DECIMAL(10,4) DEFAULT 0,",
            "  trib_ipialiqsaida DECIMAL(10,4) DEFAULT 0, trib_icmsaliqredbasecalcsaida DECIMAL(10,4) DEFAULT 0,",
            "  trib_icmsfcpaliq DECIMAL(10,4) DEFAULT 0, trib_icmsobs VARCHAR(255) DEFAULT '',",
            "  observacoes TEXT, datahora_alteracao DATETIME) ENGINE=InnoDB;",
            "INSERT INTO produto (id,nome,tipo_produto) VALUES",
            "  (10,'MARTELO','PRODUTO'),(11,'SERROTE','PRODUTO'),",
            "  (12,'ALICATE','PRODUTO'),(13,'SERVICO DE CORTE','SERVICO');",

            "CREATE TABLE estoquesaldo (id INT AUTO_INCREMENT PRIMARY KEY, id_empresa INT, id_produto INT,",
            "  id_localestoque INT, quantidade DECIMAL(18,4), datahora_alteracao DATETIME) ENGINE=InnoDB;",
            "INSERT INTO estoquesaldo (id_empresa,id_produto,id_localestoque,quantidade) VALUES",
            "  (1,10,1,5.0000),(1,11,2,7.0000),",
            "  (2,10,3,3.0000),(2,10,4,2.0000),",   // mesmo produto em dois locais da empresa 2
            "  (1,12,1,0.0000),",                    // saldo zero: fica de fora
            "  (1,13,1,9.0000);",                    // nao e' PRODUTO: fica de fora

            "CREATE TABLE ajusteestoque (id INT AUTO_INCREMENT PRIMARY KEY, id_empresa INT, id_localestoque INT,",
            "  id_naturezaoperacao INT, id_usuario INT, id_produto INT, id_lote INT,",
            "  estoque_desejado DECIMAL(18,4), estoque_antigo DECIMAL(18,4), diferenca DECIMAL(18,4),",
            "  data_hora DATETIME, obs VARCHAR(255), status VARCHAR(5)) ENGINE=InnoDB;",
            "CREATE TABLE estoque (id INT AUTO_INCREMENT PRIMARY KEY, id_empresa INT, id_localestoque INT,",
            "  id_naturezaoperacao INT, id_controle INT, id_produto INT, id_lote INT,",
            "  quantidade DECIMAL(18,4), data_hora DATETIME, operacao VARCHAR(2), tipo VARCHAR(4),",
            "  descricao_tipo VARCHAR(60), descricao VARCHAR(60)) ENGINE=InnoDB;",

            "CREATE TABLE cliente (id INT PRIMARY KEY, nome VARCHAR(80), cpf_cnpj VARCHAR(20)) ENGINE=InnoDB;",
            "INSERT INTO cliente VALUES (1,'CONSUMIDOR','00.000.000/0000-00'),(2,'ANA','111.111.111-11');",
            "CREATE TABLE fornecedor (id INT PRIMARY KEY, nome VARCHAR(80), cnpj_cpf VARCHAR(20)) ENGINE=InnoDB;",
            "INSERT INTO fornecedor VALUES (1,'PADRAO','00.000.000/0000-00'),(2,'ACME','33.333.333/0001-33');",

            "CREATE TABLE receber (id INT PRIMARY KEY, id_empresa INT, id_cliente INT, id_usuario INT,",
            "  id_cobrador INT, id_vendedor INT, id_operador INT, id_pagamento INT, id_planocontas INT,",
            "  id_contamovimento INT, id_convenio INT, tipo VARCHAR(4), status VARCHAR(4),",
            "  documento VARCHAR(20), n_documento VARCHAR(15), valor_original DECIMAL(18,4),",
            "  obs TEXT) ENGINE=InnoDB;",
            "INSERT INTO receber (id,id_empresa,id_cliente,id_usuario,id_cobrador,id_vendedor,id_operador,",
            "  id_pagamento,id_planocontas,id_contamovimento,id_convenio,tipo,status,documento,valor_original)",
            "  VALUES (1,1,2,1,0,0,0,1,1,1,0,'FD','CA','9001',100.0000),",
            "         (2,2,2,1,0,0,0,1,1,1,0,'FD','QU','9002',50.0000);",  // quitado: sai

            "CREATE TABLE pagar (id INT PRIMARY KEY, id_empresa INT, id_fornecedor INT, id_usuario INT,",
            "  id_pagamento INT, id_planocontas INT, id_contamovimento INT, tipo VARCHAR(4),",
            "  status VARCHAR(4), documento VARCHAR(20), numero_nf VARCHAR(20),",
            "  valor_original DECIMAL(18,4), obs TEXT) ENGINE=InnoDB;",
            "INSERT INTO pagar (id,id_empresa,id_fornecedor,id_usuario,id_pagamento,id_planocontas,",
            "  id_contamovimento,tipo,status,documento,numero_nf,valor_original)",
            "  VALUES (1,2,2,1,1,1,1,'FP','CA','7001','NF-1',80.0000);",

            "CREATE TABLE grupotributacao (id INT PRIMARY KEY, nome VARCHAR(200), id_cst INT,",
            "  id_cfop INT, id_ncm INT, id_cest INT, pis_saida VARCHAR(4), cofins_saida VARCHAR(4),",
            "  ipi_cst VARCHAR(4), genero VARCHAR(4), origem VARCHAR(2),",
            "  icms_saida_aliquota DECIMAL(10,4), icms_saida_aliquota_red_base_calc DECIMAL(10,4),",
            "  icms_fcp_aliquota DECIMAL(10,4), icms_observacao_fiscal VARCHAR(255),",
            "  pis_saida_aliquota DECIMAL(10,4), cofins_saida_aliquota DECIMAL(10,4),",
            "  ipi_aliquota DECIMAL(10,4)) ENGINE=InnoDB;",
            "INSERT INTO grupotributacao VALUES (1,'PADRAO',14,289,1,1,'07','07','53','00','0',",
            "  0,0,0,'',0,0,0);",

            "CREATE TABLE cst (id INT PRIMARY KEY, codigotributario VARCHAR(4)) ENGINE=InnoDB;",
            "INSERT INTO cst VALUES (14,'102');",
            "CREATE TABLE cfop (id INT PRIMARY KEY, codigocfop VARCHAR(6)) ENGINE=InnoDB;",
            "INSERT INTO cfop VALUES (289,'5102');",
            "CREATE TABLE ncm (id INT PRIMARY KEY, codigo VARCHAR(10)) ENGINE=InnoDB;",
            "INSERT INTO ncm VALUES (1,'00000000');",
            "CREATE TABLE cest (id INT PRIMARY KEY, cest VARCHAR(10)) ENGINE=InnoDB;",
            "INSERT INTO cest VALUES (1,'0000000');",
            "CREATE TABLE unidade (id INT PRIMARY KEY, descricao VARCHAR(20)) ENGINE=InnoDB;",
            "INSERT INTO unidade VALUES (1,'UN');",
            "CREATE TABLE categoria (id INT PRIMARY KEY, nome VARCHAR(100)) ENGINE=InnoDB;",
            "INSERT INTO categoria VALUES (1,'PADRAO');",
            "CREATE TABLE subcategoria (id INT PRIMARY KEY, nome VARCHAR(100)) ENGINE=InnoDB;",
            "INSERT INTO subcategoria VALUES (1,'PADRAO');",
            "CREATE TABLE fabricante (id INT PRIMARY KEY, nome VARCHAR(100)) ENGINE=InnoDB;",
            "INSERT INTO fabricante VALUES (1,'PADRAO');",
            "CREATE TABLE usuario (id INT PRIMARY KEY, nome VARCHAR(60)) ENGINE=InnoDB;",
            "INSERT INTO usuario VALUES (1,'ADMIN');",
            "CREATE TABLE funcao (id INT PRIMARY KEY, nome VARCHAR(60)) ENGINE=InnoDB;",
            "INSERT INTO funcao VALUES (1,'GERENTE');",
            "");
    }

    // ── Apoio ───────────────────────────────────────────────────────────────

    private Path escrever(String prefixo, String conteudo) throws IOException {
        Path p = Files.createTempFile(prefixo, ".sql");
        Files.write(p, conteudo.getBytes(StandardCharsets.UTF_8));
        temporarios.add(p);
        return p;
    }

    private static String lerDoZip(File zip) throws IOException {
        try (ZipFile z = new ZipFile(zip)) {
            ZipEntry e = z.entries().nextElement();
            return new String(z.getInputStream(e).readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static int ocorrencias(String texto, String trecho) {
        int total = 0, i = texto.indexOf(trecho);
        while (i >= 0) { total++; i = texto.indexOf(trecho, i + trecho.length()); }
        return total;
    }
}

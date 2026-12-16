package br.com.lcsistemas.syspdv.config;

import java.util.HashMap;
import java.util.Map;

/**
 * Registro central de metadados de ORIGEM por sistema.
 *
 * <p>Define, para cada {@code sistema} (chave enviada pelo portal), qual o tipo
 * de banco de origem e — quando PostgreSQL — qual schema/banco usar no restore.
 *
 * <p>Sistemas não listados aqui são tratados como <b>Firebird</b> (default),
 * garantindo que todo o fluxo existente continue idêntico.
 *
 * <p>Para adicionar um novo sistema Postgres: basta uma linha no bloco estático.
 */
public final class RegistroSistemas {

    /** Metadados de origem de um sistema. */
    public static final class Origem {
        /** "firebird" (default), "postgres", "sqlserver", "mysqldump", "dbf", "access"... */
        public final String tipo;
        /** Schema das tabelas: Postgres ex "public"; SQL Server ex "dbo". */
        public final String schema;
        /** Banco a conectar após restore/attach. Postgres default "postgres"; SQL Server = nome do DB. */
        public final String database;
        /**
         * Postgres: as ÚNICAS tabelas a restaurar; vazio = o schema inteiro (o comportamento
         * de sempre).
         *
         * <p>Serve para banco que carrega a empresa toda: o ALTERDATA tem 546 tabelas só no
         * schema do varejo e a migração usa 13 delas. Restaurar as 546 num backup de meio giga
         * é espera pura. Declarar a lista só muda o sistema que a declara.
         */
        public final java.util.List<String> tabelas;

        /**
         * O cliente entrega <b>um dump por tabela</b>, não um dump só.
         *
         * <p>Existe por causa do LC DASHBOARD: o `.rar` dele traz seis `.sql` separados
         * (`db_23012_produto.sql`, `db_23012_saldoproduto.sql`, …). O
         * {@code Descompactador.extrair} devolve o MAIOR arquivo aceito, então o worker
         * restauraria só o `produto.sql` e o `saldoproduto.sql` — que é <b>onde mora o estoque
         * inteiro</b> — nunca seria lido. Não daria erro: a migração terminaria com 645
         * produtos e saldo zero.
         *
         * <p>É opt-in porque os outros sistemas {@code mysqldump} entregam um arquivo só, e
         * restaurar os vizinhos mudaria o comportamento deles sem necessidade — inclusive em
         * `.rar` que por acaso traga dois bancos diferentes.
         */
        public final boolean dumpPorTabela;

        public Origem(String tipo, String schema, String database) {
            this(tipo, schema, database, new String[0], false);
        }

        public Origem(String tipo, String schema, String database, String[] tabelas) {
            this(tipo, schema, database, tabelas, false);
        }

        public Origem(String tipo, String schema, String database, String[] tabelas,
                      boolean dumpPorTabela) {
            this.dumpPorTabela = dumpPorTabela;
            this.tipo     = tipo;
            this.schema   = schema;
            // Default "postgres" só faz sentido p/ Postgres; demais tipos passam o nome explícito.
            this.database = (database == null || database.isEmpty())
                ? ("postgres".equals(tipo) ? "postgres" : "")
                : database;
            this.tabelas  = tabelas == null
                ? java.util.Collections.<String>emptyList()
                : java.util.Collections.unmodifiableList(java.util.Arrays.asList(tabelas));
        }
    }

    private static final Origem FIREBIRD_DEFAULT = new Origem("firebird", "", "");

    private static final Map<String, Origem> MAP = new HashMap<>();
    static {
        // ── Sistemas PostgreSQL ────────────────────────────────────────────────
        // ARPA: tabelas ficam no schema "public" do banco "control" (confirmado
        // via DDL do backup — CREATE TABLE sem qualificação = public).
        MAP.put("arpa", new Origem("postgres", "public", "postgres"));
        // GESTORES/BRAJAN: schema public do banco "gestores" (Postgres 12).
        MAP.put("gestores", new Origem("postgres", "public", "postgres"));
        // TRIDO: schema public (Postgres 9.4). Auto-peças; regime NORMAL; sem receber/pagar.
        MAP.put("trido", new Origem("postgres", "public", "postgres"));
        // LC WEB: schema public (Postgres 17). Produto via variação+tributação; pessoa cli/forn.
        MAP.put("lcweb", new Origem("postgres", "public", "postgres"));
        // YZIDRO: schema public (Postgres 13). Tributação por estado (es_codigo via UF da tela).
        MAP.put("yzidro", new Origem("postgres", "public", "postgres"));
        // LINK PRO: schema public (backup .backup). Produto/marca/grupo/subgrupo/unidade/
        // fornecedor/cliente/cidade. Tributação por regime (CST tabela A/B). SEM receber/pagar
        // (tabelas do .txt são planilhas EXCEL, não estão no backup — só a view vw_contas_pagar_receber).
        MAP.put("linkpro", new Origem("postgres", "public", "postgres"));
        // UNIPLUS: backup .backup do pg_dump custom, schema public. O banco de origem se chama
        // "unico" e o de referencia veio de um PostgreSQL 9.4.4 (imagem postgres:9.4), com 813
        // tabelas — 103 com linha. Produto/cliente/fornecedor + lookups. SEM receber/pagar: a
        // tabela `financeiro` so' tem recebivel de cartao (CIELO e CEF), nao divida de cliente.
        MAP.put("uniplus", new Origem("postgres", "public", "postgres"));
        // SYS ALA (Web Systems Technology): backup .backup do pg_dump custom, schema public. O
        // banco de origem se chama "SYS_DADOS" e o de referencia veio de um PostgreSQL 9.3.2
        // (imagem postgres:9.3) com client_encoding LATIN1, 313 relacoes e 230 tabelas com dado.
        // Produto/cliente/fornecedor + lookups + RECEBER (provado contra relatorio do cliente).
        // PAGAR migra sem filtro de baixa (a origem nao registra pagamento) — decisao do
        // operador em 27/11/2026; o step avisa no log que o historico inteiro entra como divida.
        // ATENCAO ao dialeto: 9.3 nao tem FILTER em agregado — usar CASE WHEN.
        MAP.put("sysala", new Origem("postgres", "public", "postgres"));
        // LE STORE (Automatec Sistemas): backup .backup do pg_dump custom, schema public. O banco
        // de origem se chama "SOFTMOBILE" e o de referência veio do PostgreSQL 17.2, com 149
        // tabelas. Produto/cliente/fornecedor + creceber/cpagar. Tributação por regime: a origem
        // guarda CST e CSOSN em colunas separadas do mesmo produto.
        MAP.put("lestore", new Origem("postgres", "public", "postgres"));
        // SUPERNET: backup .backup do pg_dump custom, schema public, banco "supernet". O de
        // referencia veio de um PostgreSQL 9.1.24 (imagem postgres:9.1), com 1.125 tabelas em
        // DOIS prefixos — supernet_ (627) e deposito_ (486), que sao duas empresas no mesmo
        // banco. So' o supernet_ tem cadastro. Produto/cliente/fornecedor + receber
        // (supernet_faturas); SEM contas a pagar (supernet_fatforn e supernet_pagamtos vazias).
        // A origem nao guarda CST/CSOSN/CFOP: a tributacao sai do regime do portal.
        MAP.put("supernet", new Origem("postgres", "public", "postgres"));
        // SIGECOM PLUS: backup .backup do PostgreSQL, schema public. Vem em duas formas — o
        // banco do servidor (produto+produtoi, grupo, icms, cliente, fornecedor, contapag,
        // venda) e o do PDV (so' a tabela pdvproduto). Qual chegou e' descoberto em execucao
        // (SgEsquema). Isolado em br...syspdv.sigecomplus.
        MAP.put("sigecomplus", new Origem("postgres", "public", "postgres"));
        // GESTAO LOJA / GC SISTEMAS: backup .backup do pg_dump custom (PostgreSQL 9.6 no banco
        // de referencia), schema public, 217 tabelas. Toda coluna tem sufixo da tabela
        // (_cli, _prod, _car). Isolado em br.com.lcsistemas.syspdv.gestaoloja.
        MAP.put("gestaoloja", new Origem("postgres", "public", "postgres"));
        // ALTERDATA SHOP: backup .backup do pg_dump custom (PostgreSQL 9.6 no banco de
        // referencia). O banco guarda a empresa inteira em 16 schemas (contabilidade, folha,
        // ponto, fiscal, ativo...); o varejo e' o "wshop", e so' ele tem 546 tabelas. A lista
        // abaixo e' o que a migracao le — o restore traz 13 tabelas em vez de 546.
        // Isolado em br.com.lcsistemas.syspdv.alterdata.
        MAP.put("alterdata", new Origem("postgres", "wshop", "postgres", new String[] {
            "produto", "detalhe", "codigos", "grupo", "familia", "unidade",
            "estoque", "precos", "pessoas", "fluxo", "natlanc", "cidade", "detalhe_encargos"
        }));
        // ATUAL SISTEMAS / INTEGRA: backup .tar do pg_dump (PostgreSQL 13.4 no banco de
        // referencia), schema public, 211 tabelas. Produto partido em cadpro + estsal (por
        // filial), tributacao na tabicm. Isolado em br.com.lcsistemas.syspdv.atualsistemas.
        MAP.put("atualsistemas", new Origem("postgres", "public", "postgres"));
        // R3 SOFTWARE / R3 NUCLEO e BEMASOFT: as duas rodam o padrao white-label cXXXXXX
        // (MarcaWhitelabel), mas em PostgreSQL — nao em Firebird como as outras 28 marcas.
        // Sem estas duas linhas o tipo caia no default "firebird" e o worker tentava abrir o
        // .backup como banco Firebird: foi o que derrubou a 1a migracao do R3 em 11/11/2026
        // ("is not a valid database", ISC 335544323). Medido no backup de referencia: pg_dump
        // custom, banco C3_NUCLEO, servidor 8.4.22, schema public, tabelas e colunas com o
        // nome ENTRE ASPAS em maiuscula ("C000025"."CODIGO") — o EsquemaWhitelabel descobre
        // isso sozinho na sondagem.
        MAP.put("r3software", new Origem("postgres", "public", "postgres"));
        // BEMASOFT: registrada pelo catalogo do portal (grupo postgres, arquivo .backup).
        // SEM backup em maos para provar — ver docs/estado/r3software.md.
        MAP.put("bemasoft", new Origem("postgres", "public", "postgres"));
        // (novos sistemas Postgres entram aqui)

        // ── Sistemas MySQL ─────────────────────────────────────────────────────
        // DIGISAT: banco "digisat" (ex-dump MongoDB). Apenas REGISTRO de tipo aqui;
        // a infra de engine/Gerenciador MySQL será feita em outra fase (Fase 2).
        MAP.put("digisat", new Origem("mysql", "", "digisat"));

        // ── Sistemas MySQL via dump .sql (mysqldump restaurado em container 5.7) ─
        // STI3 POWER STOCK: dump .sql cria o schema "sti3database" (CREATE DATABASE +
        // CREATE TABLE `sti3database`.`x`). Produto/Cliente/Fornecedor + Receber/Pagar +
        // lookups (Categoria/Fabricante/Unidade/NCM/CEST) e tributação por regime.
        // Isolado em br.com.lcsistemas.syspdv.sti3.
        MAP.put("sti3", new Origem("mysqldump", "", "sti3database"));
        // ECF FS: dump do HeidiSQL (servidor 5.7.26) com CREATE DATABASE + USE do schema
        // `ecf-local` — COM HIFEN. Funciona porque o entrypoint do mysql:5.7 cria o
        // MYSQL_DATABASE entre crases e o nome entra como argumento posicional do cliente
        // mysql (sem espaco nem glob). Os steps NAO qualificam a tabela: usam o database
        // default da conexao, ja que `FROM ecf-local.produto` seria erro de sintaxe.
        // Frente de caixa: so' PRODUTO + lookups (UNIDADE/NCM/CEST/FABRICANTE). Sem cliente,
        // fornecedor, estoque nem financeiro — a origem nao tem. Tributacao por regime.
        // Isolado em br.com.lcsistemas.syspdv.ecffs.
        MAP.put("ecffs", new Origem("mysqldump", "", "ecf-local"));
        // I9 AMAZON / I9 EMPRESA: dump do HeidiSQL sobre MySQL 5.5, schema i9erp. O
        // proprio dump traz CREATE DATABASE + USE, entao o nome do banco e' o do schema.
        MAP.put("i9amazon", new Origem("mysqldump", "", "i9erp"));
        // TORONTO WEB: dump MySQL de 405 tabelas que NAO traz CREATE DATABASE nem USE.
        // Sem USE, as tabelas caem no schema que o restaurador escolher - este aqui. O
        // nome segue o que o script do setor usa ("nfce.produto", "nfce.consumidorvenda"),
        // para o SQL do setor continuar servindo de conferencia. E' o caso FACIL do
        // GerenciadorMysqlDump; o dificil e' dump COM USE apontando para outro banco.
        MAP.put("torontoweb", new Origem("mysqldump", "", "nfce"));
        // SUPERMARKET / Sam System: dump .sql (origem Access 97 exportado) cria o schema
        // "supermarketdb". PRODUTO (mercadorias⋈mercadorias2)/CLIENTE (clientes⋈clientes2)/
        // FORNECEDOR + lookups (Categoria por depart, Unidade por tipoun). Regime SIMPLES
        // (CST tabela B). SEM NCM/CEST nem receber/pagar. Isolado em br...syspdv.supermarket.
        MAP.put("supermarket", new Origem("mysqldump", "", "supermarketdb"));
        // LC SISTEMAS: dump .sql do proprio LC. Usado pelo unificador de empresas —
        // a origem e o mesmo produto de destino, so que de outra loja.
        MAP.put("lcsistemas", new Origem("mysqldump", "", "lc_sistemas"));
        // PROSYSTEM (farmacia/drogaria): dump .sql cria o schema "prosystem". Produto
        // (produto+generico+estoque+estoque_lote+produto_cod_barra+tributacao)/cliente/
        // fornecedor (empresa) + lookups (categoria/subcategoria/unidade/ncm/cest) + lote +
        // receber (receber+total) + pagar (financeiro). Tributacao por regime (CSOSN→CST
        // tabela B via cascata do .txt; NORMAL nao coberto pelo .txt original — ver
        // pendencia em ProsystemCstCfopStep). Isolado em br...syspdv.prosystem.
        MAP.put("prosystem", new Origem("mysqldump", "", "prosystem"));
        // TCL ERP: dump SQLyog de MySQL 5.1 que traz CREATE DATABASE `tclerp` + USE, entao o
        // schema restaurado se chama sempre "tclerp". PRODUTO (produto + tabela_preco_produto +
        // produto_estoque + fornecedor_produto)/CLIENTE/FORNECEDOR + RECEBER (so' parcela com
        // SALDO_RECEBER > 0) + PAGAR + lookups (UNIDADE/CATEGORIA/FABRICANTE/NCM/CEST).
        // Tributacao lida das tabelas tribut_* da origem, por regime. Ligacoes por ID
        // (fornecedor.ID e cliente.ID), nunca por nome. Isolado em br...syspdv.tcl.
        MAP.put("tcl", new Origem("mysqldump", "", "tclerp"));
        // "SISCOM" em SQL SERVER 2000: o cliente renomeou o banco para siscom, mas NAO e' o
        // SISCOM que o setor mapeou em DBF/Firebird/MySQL (as tabelas daquele — produtos,
        // clientes, fornece, receber, pagar — nao existem neste arquivo). Tabelas ESTO01,
        // INT003, INT008, REC003, PAG002. O .MDF e' versao 539 e nenhuma imagem anexa isso,
        // entao o tipo de origem e' mdf2000: o worker le' o arquivo. Ver BancoMdf.
        MAP.put("siscomsql", new Origem("mdf2000", "", ""));
        // SYSON PDV: dump .sql que ja' traz CREATE DATABASE `banco` + USE `banco` — o schema
        // restaurado se chama sempre "banco". Produto (cadproduto, com unidade/grupo/subgrupo/
        // marca como texto)/CLIENTE/FORNECEDOR + RECEBER (venda a prazo com saldo em aprazo) +
        // lookups (CATEGORIA/SUBCATEGORIA/UNIDADE/FABRICANTE/NCM). Sem contas a pagar.
        // Tributacao por regime (a coluna CTS da origem vem zerada).
        // Isolado em br.com.lcsistemas.syspdv.syson.
        MAP.put("sysonpdv", new Origem("mysqldump", "", "banco"));
        // SYS LOJA / TK2000: dump .sql com o CREATE DATABASE + USE do proprio cliente — o
        // nome do banco varia (a base de referencia veio como "sysloja_fiscal", o script fala
        // "sysloja"), por isso o schema real e' sondado em execucao (SyslojaEsquema) e o nome
        // abaixo vale so' como banco default da conexao. PRODUTO (produtos+codbarra)/CLIENTE/
        // FORNECEDOR + lookups (categoria=cdgrupos, fabricante=cadlabor, unidade, NCM, CEST) +
        // RECEBER (duplrece)/PAGAR (duplpaga), so' o que esta em aberto. Tributacao por regime.
        // Isolado em br...syspdv.sysloja.
        MAP.put("sysloja", new Origem("mysqldump", "", "sysloja_fiscal"));
        // PONTTI: dump .sql SEM CREATE DATABASE/USE — o banco "pontti" e' criado na subida do
        // container (MYSQL_DATABASE) e e' onde as tabelas caem. PRODUTO (produto)/CLIENTE/
        // FORNECEDOR + lookups (categoria_produto, unidade pela Medida, NCM, CEST). Sem contas
        // a receber/pagar (o script do setor nao cobre). Isolado em br...syspdv.pontti.
        MAP.put("pontti", new Origem("mysqldump", "", "pontti"));
        // QUICKSYS: dump .sql de um MariaDB no Windows. O dump traz CREATE DATABASE/USE com o
        // nome do cliente ("quick" no arquivo de referencia) — as duas linhas sao cortadas no
        // restore, entao as tabelas caem no schema abaixo. PRODUTO (safpro + safctb + safqdt)/
        // CLIENTE (safcli)/FORNECEDOR (saffrn) + lookups (safgpr, safcve, unidade/marca/NCM/
        // CEST dentro do produto). Sem receber/pagar. Isolado em br...syspdv.quicksys.
        MAP.put("quicksys", new Origem("mysqldump", "", "quicksys"));
        // HERA SISTEMAS / GESTAO FACIL: dump do MySQL-Front, SEM CREATE DATABASE e SEM USE —
        // quem cria e nomeia o schema e' o GerenciadorMysqlDump. Tabela de produto e'
        // "produotos" (o nome tem o "o" trocado de lugar na origem mesmo).
        MAP.put("herasistemas", new Origem("mysqldump", "", "hera"));

        // VSM (farmacia; cliente de referencia OURO FARMA): dump de mysqldump de verdade, COM
        // CREATE DATABASE e USE. O banco chama-se "myouro" — NAO "ouro_farma", que e' so' o
        // nome que o script do setor da ao restaurar a mao. O USE do dump sobrepoe o banco
        // padrao da linha de comando, entao apontar para o nome errado daria migracao vazia
        // sem erro nenhum (mesma armadilha do i9amazon).
        MAP.put("ourofarmavsm", new Origem("mysqldump", "", "myouro"));

        // PALLAS (PDV de restaurante/loja; cliente de referencia KEROBIS DOCES E CIA): dump de
        // mysqldump de verdade, COM CREATE DATABASE e USE. O banco chama-se "sispallas" —
        // "pallas" e' so' o nome do produto. O USE do dump sobrepoe o banco padrao da linha de
        // comando, entao apontar para o nome errado daria migracao vazia sem erro nenhum
        // (mesma armadilha do i9amazon e do ourofarmavsm).
        // A origem e' MariaDB 10.2, mas o dump importou limpo no mysql:5.7 do gerenciador
        // (MEDIDO em 03/12/2026: 506,7 MB, 74 tabelas, zero erro).
        MAP.put("pallas", new Origem("mysqldump", "", "sispallas"));

        // HARDCLUB AUTOMACAO (farmacia; cliente de referencia NEOFARMA/DROGARIA JKT, Guarulhos):
        // mysqldump 5.5 SEM CREATE DATABASE e SEM USE (conferido em 14/12/2026) -- o schema e'
        // o que este registro mandar criar. "cumbica" e' o que o cabecalho do dump diz
        // ("Database: cumbica") e o que HcUtil.SCHEMA le; os dois tem de ser iguais.
        MAP.put("hardclub", new Origem("mysqldump", "", "cumbica"));

        // LC DASHBOARD: o painel na nuvem da propria LC (RDS da AWS). O cliente entrega um
        // .rar com UM DUMP POR TABELA -- db_<codigo>_produto.sql, _saldoproduto.sql,
        // _categoria.sql, _subcategoria.sql, _fabricante.sql, _empresa.sql -- e NENHUM deles
        // tem USE nem CREATE DATABASE (conferido nos 6, 13/11/2026), entao quem nomeia o
        // schema e' este registro. O nome do banco na origem carrega o codigo do cliente
        // (db_23012), nunca "lc_dashboard"; por isso o schema aqui e' nosso, nao o dele.
        //
        // dumpPorTabela=true e' o que impede a perda silenciosa: sem ele o Descompactador
        // devolveria so' o maior arquivo (produto.sql) e o estoque, que mora inteiro no
        // saldoproduto.sql, nao seria restaurado.
        MAP.put("lcdashboard", new Origem("mysqldump", "", "lc_dashboard", new String[0], true));

        // ── Sistemas SQL Server (restaurado/anexado em container Docker 2022) ───
        // E-Trade / VR System: tabelas no schema "dbo" do banco anexado "vr_system".
        MAP.put("vrsystem", new Origem("sqlserver", "dbo", "vr_system"));
        // SICNET: tabelas no schema "dbo" do banco restaurado "sicnet" (.bak).
        MAP.put("sicnet", new Origem("sqlserver", "dbo", "sicnet"));
        // BETTER DESKTOP: tabelas no schema "dbo" do banco restaurado "better" (.bak).
        // Produto (cadastroprodutosbd+saldosbd)/cliente/fornecedor (pessoasbd) + lookups
        // (categoria/fabricante/unidade/ncm/cest). Sem contas a receber/pagar. Tributação
        // por NCM via NOVOGRUPOTRIB2 (produto sem CST). Isolado em br...syspdv.better.
        MAP.put("better", new Origem("sqlserver", "dbo", "better"));
        // HIPER: tabelas no schema "dbo" do banco restaurado "hiper" (.bak SQL Server 2025).
        // Produto (produto+produto_variacao/grade, saldo_estoque)/cliente/fornecedor (entidade+
        // pessoa_fisica/juridica) + lookups (categoria/fabricante/unidade/ncm/cest). Sem contas.
        // Isolado em br...syspdv.hiper. ATENÇÃO: backup é v998 (2025) → precisa imagem 2025-latest.
        MAP.put("hiper", new Origem("sqlserver", "dbo", "hiper"));
        // ESYSTEM / AMAZON SYSTEM (AM GERENCIADOR): .MDF+.LDF (SQL Server 2025), schema dbo,
        // banco anexado "esystem". Produto/cliente/fornecedor + lookups + receber (titulo).
        // SEM contas a pagar (não está no MDF + pedido do cliente). Isolado em br...syspdv.esystem.
        MAP.put("esystem", new Origem("sqlserver", "dbo", "esystem"));
        // RM SISTEMAS: .MDF+.LDF (SQL Server), schema dbo, banco anexado "rm". Produto (tab_estoque)/
        // cliente (tab_cliente)/fornecedor (tab_fornecedor) + lookups (UNIDADE/NCM/CEST/CST) derivados
        // de tab_estoque + receber (tab_receber)/pagar (tab_pagar). Tributação por regime. Cidade por
        // IBGE direto. Isolado em br...syspdv.rm.
        MAP.put("rm", new Origem("sqlserver", "dbo", "rm"));
        // ATX XPERT: .MDF+.LDF (SQL Server), schema dbo, banco anexado "atxxpert". PRODUTOS +
        // PRODUTOSCODBAR (barras) + PRODUTOSPORLOCALVENDA (o preco, que NAO esta no cadastro) +
        // GRUPOPRODUTOS/MARCAS/LOCALVENDAS; cliente em ENTIDADES e receber em CONTASRECEBER.
        // SEM fornecedor e SEM pagar (tabelas existem vazias). Isolado em br...syspdv.atxxpert.
        MAP.put("atxxpert", new Origem("sqlserver", "dbo", "atxxpert"));
        // CONTROLA ESTOQUE: .bak SQL Server. O banco dentro do backup chama-se "BancoEstoque",
        // mas o RESTORE o renomeia para o nome declarado aqui, entao as queries dos steps usam
        // tabela sem qualificar. 46 tabelas, nenhuma FK, todo valor em varchar pt-BR.
        MAP.put("controlaestoque", new Origem("sqlserver", "dbo", "controlaestoque"));
        MAP.put("moderniza", new Origem("sqlserver", "dbo", "moderniza")); // MODERNIZA / Lojamix (.bak SQL Server)
        // RCA FARMA: .BAK restaurado como "rcafarma". O banco do cliente se chama "Comercio",
        // mas quem nomeia o restore e este registro, entao o nome de la nao vaza para ca.
        MAP.put("rcafarma", new Origem("sqlserver", "dbo", "rcafarma"));
        // SUPORTEWERE: ERP partido em 52 bancos no mesmo servidor. O principal e' o
        // cadastro; preco e titulo moram nos companheiros declarados abaixo.
        MAP.put("suportewere", new Origem("sqlserver", "dbo", "sg01cadastro"));
        // CMM SISTEMAS: tabelas no schema "dbo" do banco restaurado "cmmsistemas" (.bak).
        // Produto (Produtos+EstFil)/cliente/fornecedor (Clientes+CadFor) + lookups
        // (Grupos/Marcas/Unidades/Tributos). Isolado em br...syspdv.cmm.
        MAP.put("cmmsistemas", new Origem("sqlserver", "dbo", "cmmsistemas"));
        // NORTESYS: .MDF+.LDF (SQL Server), schema dbo, banco anexado "nortesys". Produto
        // (produtos+prodlojas)/cliente (clientes)/fornecedor (cadfor) + lookups (marcas/grupos/
        // sub_grupos/unidade/NCM/CEST) + receber (titulos)/pagar (titulosp). Tributação por
        // regime; cidade por NOME+UF. Isolado em br...syspdv.nortesys.
        MAP.put("nortesys", new Origem("sqlserver", "dbo", "nortesys"));
        // JC SISTEMAS: .BAK (SQL Server), schema dbo, banco restaurado com o nome de origem
        // "Agenda". Produto (Produtos)/cliente e fornecedor (CadCli, coluna C18) + lookups
        // (Grupos, Marca, unidade/NCM/CEST dentro do produto) + receber e pagar (CadContas,
        // coluna D5). Isolado em br...syspdv.jc.
        MAP.put("jcsistemas", new Origem("sqlserver", "dbo", "Agenda"));
        // SS RESTRO: .BAK (SQL Server), schema dbo, banco restaurado com o nome de origem
        // (na base de referencia, "RECANTO"). Sistema de restaurante: PRODUTO (Produtos +
        // saldo do ultimo Produtos_Inventarios) / CLIENTE (Clientes, sem o "(GERAL)") /
        // FORNECEDOR (Fornecedores, que e' tambem o cadastro de funcionario) + lookups
        // (Categorias, Setores, Produtos.UNA) + RECEBER e PAGAR, os dois da mesma tabela
        // Contas, separados pela natureza do Historicos. Sem NCM/CEST/CST na origem —
        // tributacao so' pelo regime. Isolado em br...syspdv.ssrestro.
        MAP.put("ssrestro", new Origem("sqlserver", "dbo", "ssrestro"));
        // (novos sistemas SQL Server entram aqui)

        // ── Sistemas SQLite (arquivo .db lido direto, sem servidor) ────────────
        // NAVI VENDAS / PDV+: o sistema guarda tudo num unico arquivo SQLite (navi_db.db).
        // Nao ha servidor nem restore: o worker abre o arquivo com o driver do SQLite.
        // PRODUTO (produto + prod_cod_barras) / CLIENTE / FORNECEDOR + lookups (prod_grupo,
        // prod_subgrupo, prod_unidade, NCM e CEST do proprio produto) + RECEBER
        // (conta_pagar_receber em aberto). Isolado em br...syspdv.navi.
        MAP.put("navivendas", new Origem("sqlite", "", ""));
        MAP.put("navi",       new Origem("sqlite", "", ""));   // apelido curto
        // GESTOR PDV: app de PDV que guarda tudo num SQLite (pdv.db). PRODUTO/CLIENTE +
        // RECEBER (a venda fiado nao quitada). Sem fornecedor e sem pagar — o sistema nao tem
        // esses cadastros. Isolado em br...syspdv.gestorpdv.
        MAP.put("gestorpdv", new Origem("sqlite", "", ""));

        // ── Sistemas NexusDB (pasta de arquivos .nx1) ──────────────────────────
        // NEX: a origem nao e' um arquivo, e' a pasta "Dados" com um .nx1 por tabela. O
        // operador envia a pasta compactada e o worker le' os arquivos direto — nao existe
        // driver JDBC livre para NexusDB. Isolado em br.com.lcsistemas.syspdv.nex.
        MAP.put("nex", new Origem("nexusdb", "", ""));

        // ── Origem DBF (FoxPro/dBase): uma pasta, um arquivo por tabela ────────
        // SIAC: o operador envia a pasta compactada e o worker le' os .DBF direto — nao ha'
        // driver JDBC. Isolado em br.com.lcsistemas.syspdv.siac, leitor em
        // br.com.lcsistemas.syspdv.dbf.
        MAP.put("siac", new Origem("dbf", "", ""));

        // ── Origem PARADOX (Borland/BDE): uma pasta, um arquivo .DB por tabela ──
        // Familia inteira de PDV antigo (SIC, Milenium, BYTE, SC Supreme, Superpharma,
        // Tagsoft, EASY Store). Nao ha' servidor nem driver JDBC de licenca permissiva: o
        // worker le' os .DB direto, com o memo no .MB ao lado. Leitor em
        // br.com.lcsistemas.syspdv.paradox, sistema isolado em ...syspdv.sic.
        MAP.put("sic", new Origem("paradox", "", ""));

        // ── Origem ACCESS (.mdb/.accdb) ───────────────────────────────────────
        // BST SYSTEM: o backup sai do sistema do cliente com nome ".sql" e conteudo Access
        // (Jet 3 / Access 97) — o operador renomeava a mao. Aqui a extensao nao decide nada:
        // o GerenciadorAccess confere a assinatura do cabecalho, carrega as tabelas num H2 em
        // memoria sob o schema abaixo e entrega a conexao. Isolado em ...syspdv.bst.
        MAP.put("bstsystem", new Origem("access", "", "bst"));

        // SHOFICINA (oficina mecanica): .MDB do Access. O GerenciadorAccess copia as
        // tabelas para um H2 em memoria sob o schema "shoficina" — o mesmo nome que o
        // script do setor usa. A lista de tabelas carregadas vem de
        // GerenciadorAccess.tabelasDoSistema(): so ITENS, CLIENTES, FORNECEDORES e CONTAS,
        // de um arquivo que tem 114 tabelas e 144 mil linhas.
        MAP.put("shoficina", new Origem("access", "", "shoficina"));

        // TOTAL CONTROL / CONTROL PDV: Firebird, mas ODS 10 (Firebird 1.x/InterBase) — o
        // engine 2.5 recusa e nem diz que e' ODS. Quem roteia e' o EngineEmbedded, que ganhou
        // o Firebird-1.5.manual. Isolado em br.com.lcsistemas.syspdv.totalcontrol.
        MAP.put("totalcontrol", new Origem("firebird", "", ""));

        // TORGE: o banco do PDV e' SQLite, mas o ZIP traz junto os relatorios do sistema
        // online (contas a receber, custo e fornecedores) — ver br.com.lcsistemas.syspdv.torge.
        MAP.put("torge", new Origem("sqlite", "", ""));

        // ── Importador genérico de EXCEL/planilha ──────────────────────────────
        // Origem não é banco: o portal envia as linhas já normalizadas (JSON) como
        // "arquivo"; o MigracaoEngine lê o JSON e injeta os registros no contexto.
        MAP.put("excel", new Origem("excel", "", ""));
        // VELO: o sistema nao entrega banco — a migracao e' feita pelos relatorios que ele
        // exporta em planilha (produtos, clientes e contas a receber). Mesmo motor do
        // importador generico; o nome proprio existe para o operador achar na tela e para o
        // relatorio de migracoes sair com o sistema certo.
        MAP.put("velosistemas", new Origem("excel", "", ""));
        // MEU ERP Online: tambem so' entrega relatorio em planilha — produtos, clientes,
        // fornecedores, contas a receber e a pagar, um arquivo por entidade. Mesmo motor.
        MAP.put("meuerponline", new Origem("excel", "", ""));
        // SMB Store: exportacao de tabelas em planilha (.xlsx/.csv) via utilitario do suporte —
        // produtos, clientes, fornecedores, contas a receber e pagar (despesas). Mesmo motor Excel.
        MAP.put("smbstore", new Origem("excel", "", ""));

        // BLING: ZIP exportado do site (produtos.xls + 4 CSVs). Nao e' "excel" porque o
        // "excel" le' um JSON ja' normalizado pelo portal; aqui o worker le' os arquivos
        // crus. O resultado e' o mesmo objeto, e os 16 steps do excel rodam iguais.
        MAP.put("bling", new Origem("bling", "", ""));
        // SYSMARKET: o banco e' SQL Server 2000 e o .MDF NAO abre em container nenhum -- a
        // imagem oficial mais antiga e' a 2017 e o piso dela e' banco de 2008 (ver
        // DetectorMdf e docs/estado/sysmarket.md). Entao a origem pratica e' o export de
        // produtos que o proprio SYSMARKET gera: um .txt de LARGURA FIXA, lido no portal pelo
        // lib/sysmarketTxt.ts e entregue aqui como planilha. Mesmo motor Excel.
        //
        // O tipo aqui e' "excel", mas a CHAVE e' sysmarket de proposito: e' o que faz o job
        // aparecer como SYSMARKET no log e no relatorio de migracoes, em vez de virar mais um
        // "excel" sem dono.
        MAP.put("sysmarket", new Origem("excel", "", ""));

        // ── Sistemas Firebird ──────────────────────────────────────────────────
        // syspdv, gdoor, clipp, sgbr, hotline, gfil, resulth, sief, athenas, acmil, galago →
        // default (não precisam de entrada).
        // MERCADINHO: Firebird 2.5 (.FDB). Entrada explícita só para deixar o tipo registrado —
        // o comportamento é idêntico ao default. Só PRODUTO (+ categoria de GRUPO e unidade de
        // PRODUTO.UNIDADE); o script não insere cliente/fornecedor/receber/pagar/ncm/cest/
        // fabricante. Isolado em br.com.lcsistemas.syspdv.mercadinho.
        MAP.put("mercadinho", new Origem("firebird", "", ""));
    }

    private RegistroSistemas() {}

    /** Retorna os metadados de origem do sistema; Firebird se não cadastrado. */
    public static Origem origem(String sistema) {
        if (sistema == null) return FIREBIRD_DEFAULT;
        Origem o = MAP.get(sistema.trim().toLowerCase());
        return o != null ? o : FIREBIRD_DEFAULT;
    }

    /**
     * Bancos <b>companheiros</b>: {@code sistema → (nome do banco → trecho do nome do arquivo)}.
     *
     * <p>Há ERP partido em vários bancos no MESMO servidor, e os steps precisam de todos ao
     * mesmo tempo. No SUPORTEWERE o backup traz 52 arquivos: o cadastro do produto está num
     * banco, o <b>preço</b> em {@code sg01estoque} e os <b>títulos</b> em
     * {@code sg01financeiro}, e uma consulta cruza os três por {@code [banco].dbo.tabela}.
     * Restaurar só o principal entregaria produto sem preço e migração sem financeiro.
     *
     * <p>O valor é um <b>trecho do nome do arquivo</b>, não o nome inteiro: o backup do
     * cliente vem com o host e a data no nome
     * ({@code WIN-TLD5IT3A43K_sg01estoque_FULL_20261024_190000.bak}), que mudam de cliente
     * para cliente. O motor procura o arquivo irmão <b>na mesma pasta</b> do principal.
     *
     * <p>Deliberadamente declarativo: um sistema novo com a mesma forma entra aqui, sem
     * tocar no motor nem no gerenciador de SQL Server.
     */
    private static final Map<String, Map<String, String>> COMPANHEIROS = new HashMap<>();
    static {
        Map<String, String> sw = new java.util.LinkedHashMap<String, String>();
        sw.put("sg01estoque",    "_sg01estoque_");
        sw.put("sg01financeiro", "_sg01financeiro_");
        COMPANHEIROS.put("suportewere", sw);
    }

    /**
     * Bancos que precisam ser restaurados ALÉM do principal. Vazio para quase todo sistema.
     *
     * @return mapa {@code nome do banco → trecho do nome do arquivo}, nunca nulo.
     */
    public static Map<String, String> bancosCompanheiros(String sistema) {
        if (sistema == null) return java.util.Collections.emptyMap();
        Map<String, String> m = COMPANHEIROS.get(sistema.trim().toLowerCase());
        return m == null ? java.util.Collections.<String, String>emptyMap()
                         : java.util.Collections.unmodifiableMap(m);
    }

    /**
     * Sistemas que existem em <b>mais de um banco</b>: o arquivo enviado decide.
     *
     * <p>O SYSPDV é o caso: a fábrica passou a vender uma versão em SQL Server e <b>não</b>
     * abandonou o Firebird — as duas convivem no mesmo produto e o mesmo cliente pode estar em
     * qualquer uma. Amarrar o tipo de origem ao nome do sistema, como era antes, obrigaria a
     * inventar um "syspdvsql" na tela e a explicar ao operador uma diferença que é do banco, não
     * do sistema. Quem sabe qual é, é a extensão do arquivo que ele acabou de enviar.
     *
     * <p>Mapa: {@code sistema → (família do arquivo → origem)}. Só entra aqui quem tem variante;
     * o resto continua resolvido por {@link #MAP} e pelo default Firebird.
     */
    private static final Map<String, Map<String, Origem>> VARIANTES = new HashMap<>();
    static {
        Map<String, Origem> syspdv = new HashMap<>();
        // Restaurado no container com este nome; o schema do SYSPDV em SQL Server é o dbo.
        syspdv.put("sqlserver", new Origem("sqlserver", "dbo", "syspdv"));
        VARIANTES.put("syspdv", syspdv);

        // LSI NS GESTOR também é vendido em duas versões. A base de referência do mapeamento
        // é Firebird (default do registro); em out/2026 apareceu outro cliente com a mesma
        // instalação em SQL Server (.MDF + .LDF). Mesmas tabelas e colunas, só o dialeto das
        // funções de texto muda — e isso já sai por StepBase.tamTexto/trimSql.
        Map<String, Origem> nsgestor = new HashMap<>();
        nsgestor.put("sqlserver", new Origem("sqlserver", "dbo", "nsgestor"));
        VARIANTES.put("lsinsgestor", nsgestor);

        // DIGISAT entrega de duas formas: o banco inteiro (dump, restaurado em MySQL) e a
        // exportacao so' de produtos — dois relatorios .xlsx que o portal junta e manda como
        // planilha.json. Quem decide e' o arquivo; os dois caminhos convivem no mesmo sistema
        // porque, para o operador, e' o mesmo Digisat.
        Map<String, Origem> digisat = new HashMap<>();
        digisat.put("excel", new Origem("excel", "", ""));
        VARIANTES.put("digisat", digisat);
    }

    /**
     * Origem do job, considerando o arquivo que o operador enviou.
     *
     * <p>Para sistema sem variante devolve exatamente o mesmo que {@link #origem(String)} — a
     * extensão é ignorada de propósito: um sistema que só existe em Firebird enviado num
     * {@code .bak} é erro do operador, e quem reclama disso é o passo de conexão, com mensagem
     * melhor do que um chute de tipo aqui.
     */
    public static Origem origem(String sistema, String arquivo) {
        Origem base = origem(sistema);
        if (sistema == null) return base;
        Map<String, Origem> variantes = VARIANTES.get(sistema.trim().toLowerCase());
        if (variantes == null || variantes.isEmpty()) return base;

        String familia = familiaDoArquivo(arquivo);
        if (familia == null) return base;
        if (familia.equals(base.tipo)) return base;
        Origem escolhida = variantes.get(familia);
        return escolhida != null ? escolhida : base;
    }

    /**
     * Família de banco pela extensão do arquivo. {@code null} quando não dá para afirmar —
     * compactado ({@code .rar}/{@code .zip}) cai aqui, porque o que vale é o arquivo de dentro, e
     * a decisão acontece depois de descompactar.
     */
    public static String familiaDoArquivo(String arquivo) {
        if (arquivo == null) return null;
        String n = arquivo.trim().toLowerCase();
        int barra = Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\'));
        if (barra >= 0) n = n.substring(barra + 1);

        if (n.endsWith(".fdb") || n.endsWith(".fbk") || n.endsWith(".gdb") || n.endsWith(".gbk"))
            return "firebird";
        if (n.endsWith(".bak") || n.endsWith(".trn") || n.endsWith(".mdf"))
            return "sqlserver";
        if (n.endsWith(".backup") || n.endsWith(".dump"))
            return "postgres";
        if (n.endsWith(".xlsx") || n.endsWith(".xls") || n.endsWith(".csv"))
            return "excel";
        // planilha.json: o que o portal envia quando a origem e' relatorio, nao banco. Ele ja'
        // leu o .xlsx no navegador e manda as linhas normalizadas — o arquivo que chega aqui e'
        // o JSON, nunca a planilha.
        if (n.endsWith(".json"))
            return "excel";
        return null;
    }

    /** Atalho: true se o sistema usa PostgreSQL como origem. */
    public static boolean isPostgres(String sistema) {
        return "postgres".equals(origem(sistema).tipo);
    }

    /** Atalho: true se o sistema usa SQL Server como origem. */
    public static boolean isSqlServer(String sistema) {
        return "sqlserver".equals(origem(sistema).tipo);
    }

    /** Atalho: true se o sistema usa MySQL como origem. */
    public static boolean isMysql(String sistema) {
        return "mysql".equals(origem(sistema).tipo);
    }

    /** Atalho: true se o sistema é o importador de Excel (origem = planilha, não banco). */
    public static boolean isExcel(String sistema) {
        return "excel".equals(origem(sistema).tipo);
    }
}

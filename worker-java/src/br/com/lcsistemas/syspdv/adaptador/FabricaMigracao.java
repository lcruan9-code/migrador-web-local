package br.com.lcsistemas.syspdv.adaptador;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.engine.MigracaoEngine;
import br.com.lcsistemas.syspdv.versao.VersaoFirebird;

import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;

/**
 * Fábrica de estratégias de migração.
 *
 * <p>Recebe a {@link VersaoFirebird} detectada em runtime e retorna a lista
 * ordenada de {@link AdaptadorMigracao} a ser tentada pelo {@link ExecutorMigracao}.
 *
 * <p>A lista é ordenada por <b>prioridade de confiança</b>: o primeiro adaptador
 * é sempre o mais aderente à versão detectada. Se falhar, o executor tenta o próximo.
 *
 * <p><b>Design:</b> Para adicionar suporte a uma nova versão do Gdoor:
 * <ol>
 *   <li>Crie uma nova classe implementando {@link AdaptadorMigracao}.</li>
 *   <li>Adicione um novo {@code case} no switch abaixo.</li>
 *   <li>Nenhum outro arquivo precisa ser alterado.</li>
 * </ol>
 *
 * Mapeamento atual:
 * <pre>
 *   sistema=hotline → [MigracaoHostHotline]
 *   sistema=clipp   → [MigracaoClipp]
 *   sistema=gdoor   → [MigracaoGdoor5]    (Firebird: ESTOQUE/FORNECEDOR/CLIENTE)
 *   sistema=sgbr    → [MigracaoSgbr]      (Firebird: TESTOQUE/TFORNECEDOR/TCLIENTE/TRECEBER/TPAGAR)
 *   demais/syspdv   → [MigracaoSyspdv]    (Firebird: tabela PRODUTO)
 * </pre>
 */
public final class FabricaMigracao {

    private static final Logger LOG = Logger.getLogger(FabricaMigracao.class.getName());

    /** Classe utilitária — não instanciar. */
    private FabricaMigracao() {}

    /**
     * Retorna a lista ordenada de adaptadores para a versão do Firebird detectada.
     *
     * @param versao      Versão detectada pelo {@link br.com.lcsistemas.syspdv.versao.DetectorFirebird}.
     * @param ctx         Contexto com conexões e configuração já montados.
     * @param listener    Listener de progresso para a UI (pode ser nulo).
     * @param cancelCheck Supplier para verificar cancelamento.
     * @return Lista imutável e ordenada de adaptadores.
     */
    public static List<AdaptadorMigracao> getMigradores(
            VersaoFirebird versao,
            MigracaoContext ctx,
            MigracaoEngine.ProgressListener listener,
            AdaptadorMigracao.CancelCheck cancelCheck) {

        String sistema = ctx.getConfig().getSistema();
        LOG.info("[FabricaMigracao] Montando estratégias para: " + versao + " | sistema=" + sistema);

        recusarSeNaoValidado(sistema);

        // Roteia pelo sistema de origem configurado
        if ("hotline".equalsIgnoreCase(sistema)) {
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.host_hotline.adaptador.MigracaoHostHotline(ctx, listener, cancelCheck)
            );
        }

        // CLIPP: uma entrada só no portal ("Clipp Store / Clip Pro"), DOIS motores por dentro.
        //
        // O portal mostra um sistema só porque o operador não tem como saber qual é: o arquivo
        // se chama CLIPP.FDB nos dois, e as 9 tabelas que o legado lê são SUBCONJUNTO das 15
        // do Pro. Quem decide é o banco. A chave "clipp" continua aceita aqui porque job
        // antigo e link guardado ainda a mandam.
        if ("clipp".equals(sistema) || "clippro".equalsIgnoreCase(sistema)) {
            DetectorClipp.Impressao imp = DetectorClipp.sondar(ctx.getOrigemConn());

            if (imp.ehPro()) {
                String aviso = "[Clipp] Este banco tem " + imp.marcasPro + " — é CLIPP STORE / "
                    + "CLIP PRO. Seguindo com MigracaoClipPro (o legado deixaria contas a "
                    + "receber/pagar e lotes de fora).";
                LOG.info(aviso);
                if (listener != null) listener.onLog(aviso);
                return Arrays.<AdaptadorMigracao>asList(
                    new br.com.lcsistemas.syspdv.clipppro.MigracaoClipPro(ctx, listener, cancelCheck)
                );
            }

            if (imp.ehLegado()) {
                String aviso = "[Clipp] Este banco NÃO tem as tabelas do Clip Pro "
                    + "(TB_EST_IDENTIFICADOR, TB_CONTA_RECEBER, TB_CONTA_PAGAR, TB_LOTE) — "
                    + "é o Clipp legado, sem financeiro. Seguindo com MigracaoClipp.";
                LOG.info(aviso);
                if (listener != null) listener.onLog(aviso);
                return Arrays.<AdaptadorMigracao>asList(
                    new br.com.lcsistemas.syspdv.clipp.MigracaoClipp(ctx, listener, cancelCheck)
                );
            }

            // Catálogo ilegível: NÃO é a mesma coisa que "não achei as tabelas". Cair no
            // legado aqui perderia contas a receber, a pagar e lotes de um banco Pro, em
            // silêncio, porque o legado nem procura por elas. O Pro, no banco errado, falha
            // alto na primeira tabela que não existe — que é o erro certo para se ter.
            String aviso = "[Clipp] Não consegui ler o catálogo do Firebird (RDB$RELATIONS) "
                + "para saber se é Clipp legado ou Clip Pro. Seguindo com MigracaoClipPro, que "
                + "é o completo: se o banco for o legado, a migração para na 1ª tabela ausente "
                + "em vez de entregar o financeiro vazio sem avisar.";
            LOG.warning(aviso);
            if (listener != null) listener.onLog(aviso);
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.clipppro.MigracaoClipPro(ctx, listener, cancelCheck)
            );
        }

        if ("agilizesistemas".equalsIgnoreCase(sistema)) {
            // AGILIZE SISTEMAS Firebird 4.0 — mesmo schema do PRODO (95/95 colunas medidas
            // em 02/12/2026), mas pacote próprio: ver o javadoc de MigracaoAgilize.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.agilize.MigracaoAgilize(ctx, listener, cancelCheck)
            );
        }

        if ("prodo".equalsIgnoreCase(sistema)) {
            // PRODO Firebird — PRODUTO/GRUPO/MARCA/PESSOA(cli+forn)/CRECEBER/CPAGAR.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.prodo.MigracaoProdo(ctx, listener, cancelCheck)
            );
        }

        if ("salepro".equalsIgnoreCase(sistema)) {
            // SALEPRO Firebird — PRODUTO/GRUPO/PESSOA(cli+forn)/CPAGAR/CRECEBER. CST só SIMPLES; cidade por nome+UF.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.salepro.MigracaoSalepro(ctx, listener, cancelCheck)
            );
        }

        if ("gdoor".equalsIgnoreCase(sistema)) {
            // MigracaoGdoor5 tem CancelCheck própria — bridge via lambda
            final AdaptadorMigracao.CancelCheck cc = cancelCheck;
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.gdoor.MigracaoGdoor5(ctx, listener, cc != null ? () -> cc.isCancelado() : null)
            );
        }

        if ("sgbr".equalsIgnoreCase(sistema)) {
            // SGBR Firebird: tabelas com prefixo T (TESTOQUE, TFORNECEDOR, TCLIENTE, TRECEBER, TPAGAR)
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.sgbr.MigracaoSgbr(ctx, listener, cancelCheck)
            );
        }

        if ("conectpdv".equalsIgnoreCase(sistema)) {
            // CONECT PDV Firebird: CADASTRODESCRICAO/FORNECEDOR/SETORES/FABRICANTES/CLIENTE/CONTA.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.conectpdv.MigracaoConectPdv(ctx, listener, cancelCheck)
            );
        }

        if ("gfil".equalsIgnoreCase(sistema)) {
            // GFIL Firebird 4 (ODS 13). Banco LIBERADO (BD_BloqueadoParaGFIL.fdb) via ferramenta
            // oficial — sem senha do GFIL. PRODUTOS/MARCAS/CATEGORIAS/PRECOS/ESTOQUE/GRUPOS_TRIBUTACAO
            // + CLIENTES/FORNECEDORES + CONTASRECEBER/CONTASPAGAR. Tributação via NOVOGRUPOTRIB2.
            // Sistema ISOLADO em pacote próprio br.com.lcsistemas.syspdv.gfil.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.gfil.MigracaoGfil(ctx, listener, cancelCheck)
            );
        }

        if ("smallstart".equalsIgnoreCase(sistema)) {
            // SMALL START — Firebird. ESTOQUE (produto + cadastros de apoio), CLIFOR (cliente E
            // fornecedor na mesma tabela, separados por citação em ESTOQUE.FORNECEDOR), CODEBAR,
            // RECEBER e PAGAR (só títulos em aberto). Sistema ISOLADO em pacote próprio
            // br.com.lcsistemas.syspdv.smallstart, mapeamentos conforme "2 - SCRIPT.txt".
            // GERADO A PARTIR DO SCRIPT, ainda sem banco de cliente: a tarja no portal segue
            // "Mapeado" até uma execução real confirmar.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.smallstart.MigracaoSmallstart(ctx, listener, cancelCheck)
            );
        }

        if ("resulth".equalsIgnoreCase(sistema)) {
            // RESULTH / RESULT BUSINESS — Firebird 2.5 (ODS 11.2, dialeto 1). GRUPROD/SUBGRUP/CLASFISC/
            // CADFABR/PRODUTO/PRODUTODETALHE/COMPPROD/FORNECE/CIDADES/CLIENTE/DOCUREC/DOCUPAG.
            // Tributação via CSOSN (PRODUTODETALHE) + NOVOGRUPOTRIB2. Sistema ISOLADO em pacote próprio
            // br.com.lcsistemas.syspdv.resulth. Mapeamentos conforme o .txt "2 - SCRIPT NOVO.txt".
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.resulth.MigracaoResulth(ctx, listener, cancelCheck)
            );
        }

        if ("sief".equalsIgnoreCase(sistema)) {
            // SIEF Firebird 3.0 (ODS 12). PRODUTOS/FORNECEDORES/CLIENTES + NCM/UNIDADE/CATEGORIA/
            // SUBCATEGORIA derivados de PRODUTOS; estoque por ESTOQUES.REFERENCIA, código de barras
            // por CODIGOS_BARRAS.REFERENCIA. CST 40 → '300' (tabela B), id_cfop=289. SEM contas
            // a receber/pagar. Sistema ISOLADO em pacote próprio br.com.lcsistemas.syspdv.sief.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.sief.MigracaoSief(ctx, listener, cancelCheck)
            );
        }

        if (br.com.lcsistemas.syspdv.whitelabel.MarcaWhitelabel.contem(sistema)) {
            // Famalia WHITELABEL (padrao DESTAK/INFORTEC cXXXXXX): 29 marcas sobre o MESMO
            // motor. Conferido script a script: a numeracao das tabelas nao muda entre elas
            // (C000025 PRODUTO, C000017 GRUPO, C000018 SUBGRUPO, C000019 MARCA, C000009
            // FORNECEDOR, C000007 CLIENTE, C000049 RECEBER, C000046 PAGAR, C000100 ESTOQUE).
            // O que varia - entidade que aquele cliente nao tem, coluna opcional - e' sondado
            // na origem pelo EsquemaWhitelabel, entao nao existe codigo por marca.
            // O ATHENAS foi absorvido aqui em 16/09/2026; antes era um pacote proprio.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.whitelabel.MigracaoWhitelabel(ctx, listener, cancelCheck, sistema)
            );
        }

        if ("arpa".equalsIgnoreCase(sistema)) {
            // ARPA PostgreSQL: tabelas no schema public (produtos, clientes, fornecedores,
            // parcelas, apagar, ...) — instância PG preparada em Docker pelo MigracaoEngine.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.arpa.MigracaoArpa(ctx, listener, cancelCheck)
            );
        }

        if ("digisat".equalsIgnoreCase(sistema) && ctx.getConfig().isOrigemExcel()) {
            // DIGISAT so' de produtos: o cliente nao manda o banco, manda os dois relatorios
            // que o sistema exporta ("Lista de produtos" e "Lista de produtos com tributos").
            // O portal junta os dois pelo codigo e envia como planilha — dai' em diante e' o
            // mesmo importador de Excel dos demais sistemas que migram por relatorio.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.excel.MigracaoExcel(ctx, listener, cancelCheck)
            );
        }

        if ("digisat".equalsIgnoreCase(sistema)) {
            // DIGISAT MySQL (banco digisat, ex-dump MongoDB) — PRODUTO/CLIENTE/FORNECEDOR
            // + tributos (NCM/CEST/CSOSN/CFOP/PIS/COFINS/IPI). UF=PA, Simples Nacional (CSOSN).
            // Sem contas a receber/pagar. Sistema ISOLADO em pacote próprio
            // br.com.lcsistemas.syspdv.digisat. (infra de ingestão MySQL = Fase 2)
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.digisat.MigracaoDigisat(ctx, listener, cancelCheck)
            );
        }

        if ("datacaixatopmaster".equalsIgnoreCase(sistema)) {
            // DATACAIXA TOP MASTER — origem Firebird 2.5 (ODS 11.2). PRODUTO / CLIENTE /
            // FORNECEDOR + RECEBER (saldo da conta corrente, tabela CREDITOS) + lookups
            // (CATEGORIA/UNIDADE/NCM/CEST). Isolado em br.com.lcsistemas.syspdv.datacaixa.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.datacaixa.MigracaoDatacaixa(ctx, listener, cancelCheck)
            );
        }

        if ("gestaoloja".equalsIgnoreCase(sistema)) {
            // GESTAO LOJA / GC SISTEMAS — origem PostgreSQL (.backup). PRODUTO (estoque do
            // local 1, tributacao pela regrafiscal) / CLIENTE / FORNECEDOR + RECEBER + lookups
            // (UNIDADE/CATEGORIA/SUBCATEGORIA/FABRICANTE/NCM/CEST). Contas a pagar fica para
            // depois: a ctaspag existe, falta o relatorio do cliente para conferir.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.gestaoloja.MigracaoGestaoLoja(ctx, listener, cancelCheck)
            );
        }

        if ("solucaomendes".equalsIgnoreCase(sistema)) {
            // SOLUCAO MENDES — origem Firebird 2.5 (.GDB, ODS 11.3, CHARACTER SET NONE).
            // PRODUTO (cadastro plano; barras no PRO_REFERENCIA, estoque no proprio cadastro) /
            // CLIENTE / FORNECEDOR (os dois na tabela CLIENTES, pelo CLI_TIPO) + RECEBER e
            // PAGAR (os dois na tabela CONTAS, pelo tipo do dono) + lookups
            // (UNIDADE/CATEGORIA/FABRICANTE/NCM). Sem subcategoria e sem CEST na origem.
            // Isolado em br.com.lcsistemas.syspdv.solucaomendes.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.solucaomendes.MigracaoSolucaoMendes(ctx, listener, cancelCheck)
            );
        }

        if ("atualsistemas".equalsIgnoreCase(sistema)) {
            // ATUAL SISTEMAS / INTEGRA — origem PostgreSQL (.tar), schema public. PRODUTO
            // (cadpro + estsal da filial 1, tributacao pela tabicm) / CLIENTE / FORNECEDOR +
            // RECEBER (clidoc) + lookups (UNIDADE/CATEGORIA/FABRICANTE/NCM/CEST). Contas a
            // pagar fica de fora: a fordoc nunca registra baixa (ver MigracaoAtualSistemas).
            // Isolado em br.com.lcsistemas.syspdv.atualsistemas.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.atualsistemas.MigracaoAtualSistemas(ctx, listener, cancelCheck)
            );
        }

        if ("raiol".equalsIgnoreCase(sistema)) {
            // RAIOL SISTEMAS - origem Firebird (.fdb, ODS 12), mesma familia do EXATA. PRODUTO
            // (codigo vindo do PREFIXO_BALANCA) / CLIENTE e FORNECEDOR (os dois na tabela
            // PESSOA, por CLI='S' e FORN='S') + RECEBER (CRECEBER) e PAGAR (CPAGAR), os dois so'
            // em aberto e pelo VL_RESTANTE + lookups (UNIDADE/CATEGORIA/FABRICANTE/NCM/CEST).
            // Isolado em br.com.lcsistemas.syspdv.raiol.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.raiol.MigracaoRaiol(ctx, listener, cancelCheck)
            );
        }

        if ("facilsistemas".equalsIgnoreCase(sistema)) {
            // FACIL SISTEMAS - origem Firebird (.fdb, ODS 13.1 -> engine 5.0). PRODUTOS (preco,
            // tributacao e estoque na mesma linha; ICMS pela ALIQUOTAS) / CLIENTES e
            // FORNECEDORES (tabelas separadas, cidade pelo CEP via LOCALIDADES -> IBGE) +
            // ARECEBER e APAGAR, os dois so' em aberto pelo SALDO > 0 + lookups
            // (UNIDADES/DEPARTAMENTOS/SUBGRUPOS/FABRICANTE-via-FORNECEDORES/NCM/CEST).
            // O CST_ID tem 3 digitos e o 1o e' a origem da mercadoria - ver MigracaoFacilSistemas.
            // Isolado em br.com.lcsistemas.syspdv.facilsistemas.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.facilsistemas.MigracaoFacilSistemas(ctx, listener, cancelCheck)
            );
        }

        if ("exata".equalsIgnoreCase(sistema)) {
            // EXATA — origem Firebird (.fdb, ODS 12). PRODUTO / CLIENTE e FORNECEDOR (os dois na
            // tabela PESSOA, separados por CLI='S' e FORN='S') + RECEBER (CRECEBER) e PAGAR
            // (CPAGAR), os dois so' em aberto + lookups (UNIDADE/CATEGORIA/NCM/CEST).
            // Isolado em br.com.lcsistemas.syspdv.exata.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.exata.MigracaoExata(ctx, listener, cancelCheck)
            );
        }

        if ("teksistemas".equalsIgnoreCase(sistema)) {
            // TEK Sistemas — origem Firebird (.fdb, ODS 11.0), farmacia. PRODUTO (cadastro,
            // preco, tributacao e estoque na mesma linha; ate 5 codigos de barras) / CLIENTE /
            // FORNECEDOR + RECEBER (CONTASRECEBER, 'C' e venda cancelada) e PAGAR
            // (CONTASPAGAR) + lookups (UNIDADE/CATEGORIA/SUBCATEGORIA/FABRICANTE/NCM/CEST).
            // O banco tem ROLE SYSDBA: quem abre e' o FirebirdDonoBanco, no engine.
            // Isolado em br.com.lcsistemas.syspdv.teksistemas.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.teksistemas.MigracaoTekSistemas(ctx, listener, cancelCheck)
            );
        }

        if ("alterdata".equalsIgnoreCase(sistema)) {
            // ALTERDATA SHOP — origem PostgreSQL (.backup), schema wshop (o varejo, 1 dos 16
            // schemas do banco). PRODUTO (produto+detalhe+codigos, estoque do razao diario) /
            // CLIENTE / FORNECEDOR (os tres na tabela pessoas) + RECEBER e PAGAR (os dois na
            // tabela fluxo) + lookups (UNIDADE/CATEGORIA/SUBCATEGORIA/NCM/CEST).
            // Isolado em br.com.lcsistemas.syspdv.alterdata.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.alterdata.MigracaoAlterdata(ctx, listener, cancelCheck)
            );
        }

        if ("herasistemas".equalsIgnoreCase(sistema)) {
            // HERA SISTEMAS / GESTAO FACIL — origem dump MySQL (schema "hera"). PRODUTO (com
            // tributacao pela tabela aliquotas) / CLIENTE / FORNECEDOR + RECEBER + PAGAR +
            // lookups (CEST/NCM/CATEGORIA/SUBCATEGORIA/UNIDADE). Isolado em
            // br.com.lcsistemas.syspdv.hera.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.hera.MigracaoHera(ctx, listener, cancelCheck)
            );
        }

        if ("ourofarmavsm".equalsIgnoreCase(sistema)) {
            // VSM (farmacia) — origem dump MySQL, schema "myouro". PRODUTO (clonado por
            // codigo de barras, tributacao derivada de produtos.FISCAL = origem + CST) /
            // CLIENTE / FORNECEDOR + RECEBER (pendentes) + PAGAR (que o script do setor nao
            // tem) + lookups. Isolado em br.com.lcsistemas.syspdv.ourofarma.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.ourofarma.MigracaoOurofarma(ctx, listener, cancelCheck)
            );
        }

        if ("hardclub".equalsIgnoreCase(sistema)) {
            // HARDCLUB AUTOMACAO (farmacia) — dump MySQL, schema "cumbica". PRODUTO (cadprod) /
            // FORNECEDOR / CONVENIO (empconv) + CLIENTE (funcconv) + RECEBER (pdvconv aberto,
            // por documento) + PAGAR (duplicatas abertas). Isolado em syspdv.hardclub.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.hardclub.MigracaoHardclub(ctx, listener, cancelCheck)
            );
        }

        if ("rcafarma".equalsIgnoreCase(sistema)) {
            // RCA FARMA (supermercado) — .BAK SQL Server, schema dbo. PRODUTO (Produto +
            // ProdutoPreco/Qtd/Ean/ImpostoEmpresa) + CLIENTE (PessoaCliente+Pessoa+Endereco)
            // + RECEBER (VendasCrediario em aberto). Sem fornecedor e sem pagar: a origem
            // nao tem o dado. Isolado em syspdv.rcafarma.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.rcafarma.MigracaoRcaFarma(ctx, listener, cancelCheck)
            );
        }

        if ("hos".equalsIgnoreCase(sistema)) {
            // HOS (farmacia/drogaria) — origem Firebird CADASTRO.FDB (ODS 13 / FB 4.0).
            // PRODUTO (clonado por codigo de barras) / CLIENTE / FORNECEDOR + CONVENIO e
            // CONVENIO x CLIENTE (o unico sistema que migra isso) + RECEBER (crediario por
            // saldo) + PAGAR + lookups. Todo codigo da origem e DOUBLE, inclusive o de
            // barras. Isolado em br.com.lcsistemas.syspdv.hos.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.hos.MigracaoHos(ctx, listener, cancelCheck)
            );
        }

        if ("shoficina".equalsIgnoreCase(sistema)) {
            // SHOFICINA (oficina mecanica) — origem Access .MDB, schema "shoficina".
            // PRODUTO / CLIENTE / FORNECEDOR + RECEBER + PAGAR + lookups. O "em aberto" dos
            // dois financeiros e a coluna PAGO, nao a conta das colunas ECF_* (que no pagar
            // sao sempre nulas). Isolado em br.com.lcsistemas.syspdv.shoficina.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.shoficina.MigracaoShoficina(ctx, listener, cancelCheck)
            );
        }

        if ("planasistemasmorpheus".equalsIgnoreCase(sistema)
            || "plana".equalsIgnoreCase(sistema)) {
            // PLANA SISTEMAS (Morpheus) — origem Firebird. PRODUTO/CLIENTE/FORNECEDOR +
            // RECEBER + PAGAR + lookups (CATEGORIA/UNIDADE/NCM/CEST). Tributacao pela tabela
            // TRIBUTACAO da origem, ramificando pelo regime. Isolado em
            // br.com.lcsistemas.syspdv.plana.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.plana.MigracaoPlana(ctx, listener, cancelCheck)
            );
        }

        if ("imendes".equalsIgnoreCase(sistema)) {
            // iMendes — Firebird 3.0 (ODS 12). Mapeado do ZERO: nao existe script do setor.
            // UNICO adapter MULTI-EMPRESA do worker: o cliente manda um banco por loja no
            // mesmo pacote, cada banco tem seu EMITENTE, e cada um vira uma empresa do LC com
            // seu proprio localestoque. Os steps de cadastro rodam uma vez por banco; os de
            // ajuste, uma vez so' no fim. O cadastro de produto NAO e' unificado entre as
            // lojas (decisao do operador em 30/11/2026) — ver docs/estado/imendes.md.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.imendes.MigracaoImendes(ctx, listener, cancelCheck)
            );
        }

        if ("sysala".equalsIgnoreCase(sistema)) {
            // SYS ALA (Web Systems Technology) — origem PostgreSQL 9.3 (schema public), banco
            // SYS_DADOS. Mapeado do ZERO: nao existe script do setor. Cadastros + RECEBER.
            // O receber le a view sys_creceber_saldo_view da propria origem e esta provado contra
            // o relatorio do cliente (7.560 titulos / R$ 1.066.741,91, cruzados um a um).
            // O PAGAR migra SEM filtro de baixa, por decisao do operador: a origem nao registra
            // pagamento nenhum (sys_despesa vazia, cpagar_status NULL nos 17.289), entao o
            // historico inteiro entra como divida em aberto e o step avisa isso no log.
            // Isolado em br.com.lcsistemas.syspdv.sysala.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.sysala.MigracaoSysAla(ctx, listener, cancelCheck)
            );
        }

        if ("uniplus".equalsIgnoreCase(sistema)) {
            // UNIPLUS — origem PostgreSQL (schema public). PRODUTO/CLIENTE/FORNECEDOR + lookups
            // (CATEGORIA/UNIDADE/NCM/CEST). A entidade e' cliente E fornecedor, separados pelas
            // colunas cliente/fornecedor. Sem financeiro: a tabela `financeiro` so' tem recebivel
            // de cartao, nao divida de cliente. Isolado em br.com.lcsistemas.syspdv.uniplus.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.uniplus.MigracaoUniplus(ctx, listener, cancelCheck)
            );
        }

        if ("erpretaguarda".equalsIgnoreCase(sistema)) {
            // ERP RETAGUARDA — origem Firebird 2.5 (ODS 11). PRODUTO/CLIENTE/FORNECEDOR + RECEBER
            // + lookups (CATEGORIA/MARCA/UNIDADE/NCM/CEST). A PESSOA e' cliente E fornecedor,
            // separados por CLI/FORN. Sem PAGAR (CPAGAR veio vazia). Isolado em
            // br.com.lcsistemas.syspdv.erpretaguarda.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.erpretaguarda.MigracaoErpRetaguarda(ctx, listener, cancelCheck)
            );
        }

        if ("facile".equalsIgnoreCase(sistema)) {
            // FACILE (CHS Sistemas) — origem Firebird ODS 12 (engine 3.0). PRODUTO e
            // FORNECEDOR + lookups (UNIDADE/NCM/CEST/CST-CFOP). Sem CLIENTE (a tabela veio
            // com 0 linhas), sem RECEBER (1 titulo de R$ 3,90 de 2015) e sem PAGAR (decisao
            // do operador em 07/12/2026: e log de nota importada, nao divida). Nao confundir
            // com "facilsistemas", que e outro fornecedor. Isolado em
            // br.com.lcsistemas.syspdv.facile.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.facile.MigracaoFacile(ctx, listener, cancelCheck)
            );
        }

        if ("megasys".equalsIgnoreCase(sistema)) {
            // MEGASYS (Santana Software) — origem Firebird 3.0 (ODS 12). PRODUTO/CLIENTE/
            // FORNECEDOR + RECEBER + lookups (CATEGORIA/FABRICANTE/UNIDADE). Sem NCM/CEST (a
            // origem traz zerado) e sem PAGAR (CONTAS_PAGAR veio vazia). Isolado em
            // br.com.lcsistemas.syspdv.megasys.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.megasys.MigracaoMegasys(ctx, listener, cancelCheck)
            );
        }

        if ("nex".equalsIgnoreCase(sistema)) {
            // NEX — origem NexusDB: a pasta "Dados" com um .nx1 por tabela, lida direto pelo
            // worker (nao existe driver JDBC livre). PRODUTO/CLIENTE/FORNECEDOR (a mesma tabela
            // da origem, separada pelo booleano Fornecedor) + PAGAR + lookups por GUID
            // (CATEGORIA/MARCA/UNIDADE/NCM). Sem contas a receber. Isolado em
            // br.com.lcsistemas.syspdv.nex.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.nex.MigracaoNex(ctx, listener, cancelCheck)
            );
        }

        if ("sysonpdv".equalsIgnoreCase(sistema)) {
            // SYSON PDV — origem MySQL via dump .sql (schema "banco") restaurado em container 5.7.
            // PRODUTO/FORNECEDOR/CLIENTE + RECEBER (venda a prazo com saldo em aprazo) + lookups
            // (CATEGORIA/SUBCATEGORIA/UNIDADE/FABRICANTE/NCM). Sem contas a pagar. Tributacao
            // por regime. Isolado em br.com.lcsistemas.syspdv.syson.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.syson.MigracaoSyson(ctx, listener, cancelCheck)
            );
        }

        if ("pallas".equalsIgnoreCase(sistema)) {
            // PALLAS (PDV de restaurante/loja) — origem MySQL via dump .sql (schema "sispallas")
            // restaurado em container 5.7. PRODUTO (produto+estoque)/FORNECEDOR/CLIENTE +
            // RECEBER (saldo de conta corrente de correntista, a titulo chega vazia) + PAGAR
            // (conta+conta_itens) + lookups (CATEGORIA/UNIDADE/NCM/CEST). Tributacao por regime
            // (a origem so' tem CSOSN). Isolado em br.com.lcsistemas.syspdv.pallas.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.pallas.MigracaoPallas(ctx, listener, cancelCheck)
            );
        }

        if ("controlaestoque".equalsIgnoreCase(sistema)) {
            // CONTROLA ESTOQUE — origem SQL Server via .bak (banco restaurado "controlaestoque",
            // schema dbo). PRODUTO/FORNECEDOR (deduplicado por CNPJ: 140 linhas = 26 empresas)/
            // CLIENTE + RECEBER (tbVendaAprazoParcela, o crediario) + PAGAR (tbEntrada, a nota
            // de entrada e' a divida) + lookups (CATEGORIA/FABRICANTE/UNIDADE/NCM). A origem NAO
            // tem CST nem CEST: tributacao inteiramente pelo regime do portal. O a pagar liga ao
            // fornecedor por CNPJ, nunca por idFornecedor (ele aponta para a empresa errada em
            // 112 de 157). Isolado em br.com.lcsistemas.syspdv.controlaestoque.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.controlaestoque.MigracaoControlaEstoque(ctx, listener, cancelCheck)
            );
        }

        if ("sti3".equalsIgnoreCase(sistema)) {
            // STI3 POWER STOCK — origem MySQL via dump .sql (schema sti3database) restaurado
            // em container 5.7. PRODUTO (estoque+produtos)/FORNECEDOR/CLIENTE + RECEBER + PAGAR
            // + lookups (CATEGORIA/FABRICANTE/UNIDADE/NCM/CEST). Tributação por regime
            // (SIMPLES→CST tabela B; NORMAL→CST tabela A). Isolado em br.com.lcsistemas.syspdv.sti3.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.sti3.MigracaoSti3(ctx, listener, cancelCheck)
            );
        }

        if ("ecffs".equalsIgnoreCase(sistema)) {
            // ECF FS — origem MySQL via dump .sql (schema `ecf-local`, com hifen) restaurado
            // em container 5.7. Frente de caixa: so' PRODUTO + lookups (UNIDADE/NCM/CEST/
            // FABRICANTE). A origem NAO tem cliente, fornecedor, estoque nem financeiro
            // (varredura das 640 colunas das 37 tabelas em 03/12/2026). Tributação por regime
            // (SIMPLES→CST tabela B; NORMAL→tabela A). Isolado em br.com.lcsistemas.syspdv.ecffs.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.ecffs.MigracaoEcfFs(ctx, listener, cancelCheck)
            );
        }

        if ("prosystem".equalsIgnoreCase(sistema)) {
            // PROSYSTEM (farmácia/drogaria) — origem MySQL via dump .sql (schema prosystem)
            // restaurado em container 5.7. PRODUTO (produto+generico+estoque+estoque_lote+
            // produto_cod_barra+tributacao)/FORNECEDOR/CLIENTE + RECEBER (receber+total) +
            // PAGAR (financeiro) + lookups (CATEGORIA/SUBCATEGORIA/UNIDADE/NCM/CEST) + LOTE.
            // Tributação por CSOSN (cascata do .txt) → CST tabela B (SIMPLES); NORMAL não
            // coberto pelo .txt original (ver pendência em ProsystemCstCfopStep). Isolado em
            // br.com.lcsistemas.syspdv.prosystem.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.prosystem.MigracaoProsystem(ctx, listener, cancelCheck)
            );
        }

        if ("siscomsql".equalsIgnoreCase(sistema)) {
            // "SISCOM" em SQL Server 2000 — o .MDF e' lido direto do arquivo (origem mdf2000),
            // porque nenhuma imagem anexa um banco versao 539. PRODUTO (ESTO01)/CLIENTE
            // (INT008)/FORNECEDOR (INT003) + RECEBER (REC003) + PAGAR (PAG002) + lookups
            // tirados do proprio produto. Preco 1/2/3 = VENDAV/PRECO2/PRECO_MINIMO, e a MARCA
            // vai para fabricante E referencia. Isolado em br...syspdv.siscomsql.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.siscomsql.MigracaoSiscomSql(ctx, listener, cancelCheck)
            );
        }

        if ("tcl".equalsIgnoreCase(sistema)) {
            // TCL ERP — origem MySQL via dump .sql (schema tclerp, SQLyog de MySQL 5.1)
            // restaurado em container 5.7. PRODUTO/CLIENTE/FORNECEDOR + RECEBER (so' com saldo)
            // + PAGAR + lookups (UNIDADE/CATEGORIA/FABRICANTE/NCM/CEST). Tributacao lida das
            // tabelas tribut_* da origem (CSOSN para SIMPLES, CST para NORMAL), nao chumbada.
            // Titulo liga por fornecedor.ID / cliente.ID — nunca por nome nem por pessoa.ID.
            // Isolado em br.com.lcsistemas.syspdv.tcl.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.tcl.MigracaoTcl(ctx, listener, cancelCheck)
            );
        }

        if ("supermarket".equalsIgnoreCase(sistema)) {
            // SUPERMARKET / Sam System — origem MySQL via dump .sql (schema supermarketdb)
            // restaurado em container 5.7. Dump gerado do Access 97. PRODUTO (mercadorias+
            // mercadorias2)/FORNECEDOR/CLIENTE (clientes+clientes2) + lookups (CATEGORIA por
            // depart/UNIDADE por tipoun). Regime SIMPLES (CST tabela B). SEM NCM/CEST nem
            // receber/pagar. Isolado em br.com.lcsistemas.syspdv.supermarket.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.supermarket.MigracaoSupermarket(ctx, listener, cancelCheck)
            );
        }

        if ("gestores".equalsIgnoreCase(sistema)) {
            // GESTORES/BRAJAN PostgreSQL (schema public) — sem contas a pagar, sem CST.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.gestores.MigracaoGestores(ctx, listener, cancelCheck)
            );
        }

        if ("lcweb".equalsIgnoreCase(sistema)) {
            // LC WEB PostgreSQL 17 (schema public) — produto via variação+tributação; pessoa cli/forn.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.lcweb.MigracaoLcWeb(ctx, listener, cancelCheck)
            );
        }

        if ("yzidro".equalsIgnoreCase(sistema)) {
            // YZIDRO PostgreSQL 13 (schema public) — tributação por estado (es_codigo via UF da tela).
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.yzidro.MigracaoYzidro(ctx, listener, cancelCheck)
            );
        }

        if ("linkpro".equalsIgnoreCase(sistema)) {
            // LINK PRO PostgreSQL (schema public) — PRODUTO/FORNECEDOR/CLIENTE + lookups
            // (NCM/CEST/CATEGORIA/SUBCATEGORIA/UNIDADE/FABRICANTE) + tributação por regime.
            // SEM contas a receber/pagar (planilhas EXCEL, fora do backup). Isolado em pacote
            // próprio br.com.lcsistemas.syspdv.linkpro.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.linkpro.MigracaoLinkPro(ctx, listener, cancelCheck)
            );
        }

        if ("lestore".equalsIgnoreCase(sistema)) {
            // LE STORE / Automatec PostgreSQL (schema public, banco de origem "SOFTMOBILE") —
            // produto, cliente, fornecedor e o financeiro (creceber/cpagar). Tributação por
            // regime, com o de-para do script do setor. Isolado em
            // br.com.lcsistemas.syspdv.lestore.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.lestore.MigracaoLestore(ctx, listener, cancelCheck)
            );
        }

        if ("supernet".equalsIgnoreCase(sistema)) {
            // SUPERNET PostgreSQL 9.1 (schema public, banco "supernet", tabelas com prefixo
            // supernet_) — produto, cliente, fornecedor e o receber (supernet_faturas). Sem
            // contas a pagar. Tributação fixa pelo regime, porque a origem não guarda CST.
            // Isolado em br.com.lcsistemas.syspdv.supernet.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.supernet.MigracaoSupernet(ctx, listener, cancelCheck)
            );
        }

        if ("vrsystem".equalsIgnoreCase(sistema)) {
            // E-Trade / VR System SQL Server (schema dbo) — receber E pagar saem de
            // Financeiro_Conta (Pagar_Receber R/P); o filtro Tipo='P' so' vale no receber.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.vrsystem.MigracaoVrSystem(ctx, listener, cancelCheck)
            );
        }

        if ("sicnet".equalsIgnoreCase(sistema)) {
            // SICNET SQL Server (schema dbo) — PRODUTO/FORNECEDOR/CLIENTE + RECEBER + PAGAR.
            // Tributação por regime (SIMPLES→CST tabela B; NORMAL→CST tabela A). Isolado em
            // pacote próprio br.com.lcsistemas.syspdv.sicnet.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.sicnet.MigracaoSicnet(ctx, listener, cancelCheck)
            );
        }

        if ("better".equalsIgnoreCase(sistema)) {
            // BETTER DESKTOP SQL Server (.BAK, schema dbo) — PRODUTO (cadastroprodutosbd+
            // saldosbd)/FORNECEDOR/CLIENTE (pessoasbd) + lookups (CATEGORIA/FABRICANTE/
            // UNIDADE/NCM/CEST). Sem contas a receber/pagar; tributação por NCM via
            // NOVOGRUPOTRIB2. Isolado em pacote próprio br.com.lcsistemas.syspdv.better.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.better.MigracaoBetter(ctx, listener, cancelCheck)
            );
        }

        if ("esystem".equalsIgnoreCase(sistema)) {
            // ESYSTEM / AMAZON SYSTEM (AM GERENCIADOR) SQL Server (.MDF+.LDF, schema dbo) —
            // PRODUTO (produto+barra+movest)/FORNECEDOR/CLIENTE + lookups (UNIDADE/CATEGORIA/
            // FABRICANTE/NCM/CEST/CST) + RECEBER (titulo em aberto). Tributação por regime.
            // SEM contas a pagar. Cidade por IBGE. Isolado em br.com.lcsistemas.syspdv.esystem.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.esystem.MigracaoEsystem(ctx, listener, cancelCheck)
            );
        }

        if ("atxxpert".equalsIgnoreCase(sistema)) {
            // ATX XPERT SQL Server (.MDF+.LDF, schema dbo) — PRODUTO (PRODUTOS + PRODUTOSCODBAR +
            // PRODUTOSPORLOCALVENDA, que é onde mora o preço) + lookups (UNIDADE/CATEGORIA/
            // FABRICANTE/NCM/CST) + CLIENTE (ENTIDADES) + RECEBER (CONTASRECEBER em aberto).
            // Tributação por regime; cidade por IBGE. SEM fornecedor e SEM pagar (vazios na
            // origem). Isolado em pacote próprio br.com.lcsistemas.syspdv.atxxpert.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.atxxpert.MigracaoAtxXpert(ctx, listener, cancelCheck)
            );
        }

        if ("rm".equalsIgnoreCase(sistema)) {
            // RM SISTEMAS SQL Server (.MDF+.LDF, schema dbo, banco "rm") — PRODUTO (tab_estoque)/
            // FORNECEDOR (tab_fornecedor)/CLIENTE (tab_cliente) + lookups (UNIDADE/NCM/CEST/CST)
            // + RECEBER (tab_receber)/PAGAR (tab_pagar) em aberto. Tributação por regime; cidade
            // por IBGE direto. Isolado em pacote próprio br.com.lcsistemas.syspdv.rm.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.rm.MigracaoRm(ctx, listener, cancelCheck)
            );
        }

        if ("suportewere".equalsIgnoreCase(sistema)) {
            // SUPORTEWERE — ERP SQL Server partido em 52 bancos. A migração usa TRÊS ao mesmo
            // tempo: sg01cadastro (produto/cliente/fornecedor/tributação), sg01estoque (PREÇO
            // e saldo — o cadastro não tem preço) e sg01financeiro (títulos). Os companheiros
            // são declarados no RegistroSistemas e restaurados pelo motor.
            // Tributação pelo GRUPO (cadgrptrb02), cada código de barras vira um produto, e o
            // balcão (cliente 99999) fica fora com os 25.783 títulos dele.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.suportewere.MigracaoSuportewere(ctx, listener, cancelCheck)
            );
        }

        if ("moderniza".equalsIgnoreCase(sistema)) {
            // MODERNIZA / Lojamix SQL Server (.BAK, schema dbo, banco anexado "moderniza") —
            // PRODUTO (produto+saldo_estoque somado+produto_sinonimo)/FORNECEDOR/CLIENTE
            // (entidade+pessoa_fisica/juridica) + lookups (UNIDADE/FABRICANTE/CATEGORIA/
            // SUBCATEGORIA/NCM/CEST) + RECEBER/PAGAR (aberto = data_quitacao IS NULL).
            // Origem SEM CST/CSOSN — id_cst/id_cfop ficam a cargo do AjusteGeralStep
            // compartilhado (defaults 15/289). Cidade por IBGE via JOIN na origem. Isolado
            // em pacote próprio br...syspdv.moderniza.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.moderniza.MigracaoModerniza(ctx, listener, cancelCheck)
            );
        }

        if ("nortesys".equalsIgnoreCase(sistema)) {
            // NORTESYS SQL Server (.MDF+.LDF, schema dbo, banco anexado "nortesys") —
            // PRODUTO (produtos + prodlojas p/ preços/estoque/fornecedor) / FORNECEDOR (cadfor) /
            // CLIENTE (clientes) + lookups (FABRICANTE/CATEGORIA/SUBCATEGORIA/UNIDADE/NCM/CEST)
            // + RECEBER (titulos, pagamento IS NULL, valor = valor - valreceb) / PAGAR (titulosp,
            // valreceb = 0). Tributação por regime (o script só cobriu o SIMPLES, tabela 'B').
            // Cidade por NOME+UF. Isolado em pacote próprio br...syspdv.nortesys.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.nortesys.MigracaoNortesys(ctx, listener, cancelCheck)
            );
        }

        if ("ssrestro".equalsIgnoreCase(sistema)) {
            // SS RESTRO SQL Server (.BAK, schema dbo) — sistema de restaurante. PRODUTO
            // (Produtos + saldo do ultimo periodo de Produtos_Inventarios) / FORNECEDOR
            // (Fornecedores, que e' tambem o cadastro de funcionario) / CLIENTE (Clientes,
            // sem o "(GERAL)", que e' o balcao) + lookups (CATEGORIA=Categorias,
            // SUBCATEGORIA=Setores, UNIDADE=Produtos.UNA) + RECEBER e PAGAR, os dois da
            // MESMA tabela Contas, separados pela natureza do Historicos e filtrados por
            // SALDO em aberto (a coluna Status da origem e' zero em tudo). Sem NCM, CEST,
            // CST nem CSOSN na origem: a tributacao sai so' do regime do portal. Isolado em
            // pacote proprio br...syspdv.ssrestro.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.ssrestro.MigracaoSsrestro(ctx, listener, cancelCheck)
            );
        }

        if ("i9amazon".equalsIgnoreCase(sistema)) {
            // I9 AMAZON / I9 EMPRESA — dump MySQL do schema i9erp (HeidiSQL sobre MySQL
            // 5.5), 181 tabelas. cad_cliente e' UM cadastro com quatro papeis por flag
            // (isCliente/isFornecedor/isFabricante/isTransportador), e cada papel vira o
            // cadastro correspondente no LC. PRODUTO (cad_produto; o codigo do LC e' o
            // cad_produto.cod, NAO o cod_referencia, que vem vazio) + lookups (CATEGORIA,
            // SUBCATEGORIA na categoria do pai, UNIDADE do texto do produto, NCM com o
            // zero da frente recuperado, CEST, FABRICANTE) + RECEBER e PAGAR.
            // Cada GTIN extra de cad_produto_gtin vira um produto proprio, com estoque
            // zero. Item de balanca sai com as flags em S e o codigo completado no modo
            // que o operador escolheu no portal. Isolado em br...syspdv.i9amazon.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.i9amazon.MigracaoI9(ctx, listener, cancelCheck)
            );
        }

        if ("torontoweb".equalsIgnoreCase(sistema)) {
            // TORONTO WEB - dump MySQL, 405 tabelas. Entrega de CADASTROS BASICOS:
            // PRODUTO (preco em produto.valorUnitario, PROVADO contra o relatorio
            // impresso do cliente; estoque do local 1 da produtoestoque, negativo
            // zerado por decisao do operador) + UNIDADE (so' as 28 em uso) + NCM e CEST
            // (tirados do PRODUTO, nao das tabelas oficiais de 11.139 e 798 linhas) +
            // FORNECEDOR (fontederecursos) + CLIENTE (consumidorvenda de nota de SAIDA,
            // so' os identificados).
            // A origem NAO separa cliente de fornecedor por tabela, separa por tipo de
            // nota: das 207 linhas de consumidorvenda, 163 sao de nota de ENTRADA (=
            // fornecedor). O script do setor migra as 207 como cliente.
            // Categoria/subcategoria/fabricante ficam no padrao do destino: a origem tem
            // 0, 1 e 1 linhas para 1.079 produtos. Isolado em br...syspdv.torontoweb.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.torontoweb.MigracaoTorontoweb(ctx, listener, cancelCheck)
            );
        }

        if ("lsinsgestor".equalsIgnoreCase(sistema)) {
            // LSI NS GESTOR Firebird (.FDB, ODS 11 -> engine 2.5), 593 tabelas. PRODUTO /
            // CLIENTE / FORNECEDOR + lookups (CATEGORIA=Grupo_Produto,
            // SUBCATEGORIA=Subgrupo_Produto, UNIDADE=Unidade_Produto so' as usadas,
            // NCM e CEST do proprio produto) + RECEBER e PAGAR, os dois de
            // Contas_Detalhe x Contas_Parcelas separados pelo TIPO (R/P).
            // ARMADILHA: Contas_Parcelas.ID_PESSOA aponta para a ponte
            // IDCLIENTEFORNECEDOR, nao para o cliente — e o titulo cruza de lado, entao
            // quem tem titulo do lado que nao e' o seu ganha o cadastro correspondente.
            // A origem nao tem CST aproveitavel: a tributacao sai do regime do portal.
            // Isolado em br...syspdv.lsinsgestor.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.lsinsgestor.MigracaoNsGestor(ctx, listener, cancelCheck)
            );
        }

        if ("gigatron".equalsIgnoreCase(sistema)) {
            // GIGATRON / GIGAERP Firebird (.FDB, ODS 11 -> engine 2.5), 506 tabelas. O
            // produto do LC e' o PAR (COD_PRODUTO, COD_GRADE): preco, custo, saldo,
            // unidade, codigo de barras e referencia tem a grade na chave primaria, e o
            // preco muda de verdade entre as grades. PRODUTO (Produtos x Produtos_Grade,
            // so' FLAG_ATIVO=1 nas duas pontas) / CLIENTE e FORNECEDOR (Pessoas, pelas
            // flags de papel, sem o "VENDA A CONSUMIDOR") + lookups (CATEGORIA=
            // Grupos_Produto, UNIDADE=Produtos_Grade_Und, NCM=Cod_Class, CEST=Cod_Cest) +
            // RECEBER (Faturas_Receber_Parcelas com Data_Recebimento nula e saldo > 0).
            // Sem subcategoria (a origem nao tem subgrupo) e sem PAGAR (as sete tabelas
            // Faturas_Pagar* estao vazias). Texto lido em OCTETS: a base tem byte que o
            // Firebird recusa transliterar. Isolado em br...syspdv.gigatron.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.gigatron.MigracaoGigatron(ctx, listener, cancelCheck)
            );
        }

        if ("pontti".equalsIgnoreCase(sistema)) {
            // PONTTI (dump MySQL sem schema declarado) — PRODUTO (produto) / FORNECEDOR /
            // CLIENTE + lookups (categoria_produto, unidade pela Medida, NCM, CEST). Cidade por
            // NOME+UF. Sem receber/pagar. Isolado em br.com.lcsistemas.syspdv.pontti.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.pontti.MigracaoPontti(ctx, listener, cancelCheck)
            );
        }

        if ("sigecomplus".equalsIgnoreCase(sistema)) {
            // SIGECOM PLUS (PostgreSQL) — banco do servidor OU do PDV, decidido em execucao.
            // PRODUTO (produto+produtoi ou pdvproduto) / CLIENTE / FORNECEDOR + lookups
            // (grupo, unidade/NCM/CEST do produto) + PAGAR (contapag) e RECEBER (venda a prazo).
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.sigecomplus.MigracaoSigecomPlus(ctx, listener, cancelCheck)
            );
        }

        if ("smallsoft".equalsIgnoreCase(sistema)) {
            // SMALLSOFT (Firebird 2.5) — PRODUTO (ESTOQUE, com categoria/unidade/NCM/CEST dentro
            // do proprio cadastro) / CLIENTE e FORNECEDOR (CLIFOR, separados pelo tamanho do CGC)
            // + RECEBER e PAGAR sem baixa, amarrados pelo nome.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.smallsoft.MigracaoSmallsoft(ctx, listener, cancelCheck)
            );
        }

        if ("quicksys".equalsIgnoreCase(sistema)) {
            // QUICKSYS (dump MySQL) — PRODUTO (safpro, com a tributacao do safctb e o estoque
            // do safqdt) / CLIENTE (safcli) / FORNECEDOR (saffrn) + lookups (safgpr, safcve,
            // unidade/marca/NCM/CEST do proprio produto). Sem financeiro.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.quicksys.MigracaoQuicksys(ctx, listener, cancelCheck)
            );
        }

        if ("lcdashboard".equalsIgnoreCase(sistema)) {
            // LC DASHBOARD (dump MySQL, painel na nuvem da propria LC) — PRODUTO + ESTOQUE,
            // e so' isso: a origem nao tem cliente, fornecedor, financeiro nem coluna fiscal.
            // O estoque vem do saldoproduto, NAO do produto.estoque (que chega zerado).
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.lcdashboard.MigracaoLcDashboard(ctx, listener, cancelCheck)
            );
        }

        if ("jcsistemas".equalsIgnoreCase(sistema)) {
            // JC SISTEMAS (SQL Server, banco "Agenda") — PRODUTO (Produtos) / CLIENTE e
            // FORNECEDOR (CadCli, separados pela coluna C18) + lookups (Grupos, Marca, unidade
            // pelo UNIPRO, NCM e CEST do proprio produto) + RECEBER e PAGAR (CadContas,
            // separados pelo D5). Tributacao por regime a partir do DARF.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.jc.MigracaoJc(ctx, listener, cancelCheck)
            );
        }

        if ("gestorpdv".equalsIgnoreCase(sistema)) {
            // GESTOR PDV (SQLite, arquivo pdv.db) — PRODUTO / CLIENTE + RECEBER (venda fiado
            // nao quitada). Sem fornecedor, sem pagar e sem tributacao na origem.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.gestorpdv.MigracaoGestorPdv(ctx, listener, cancelCheck)
            );
        }

        if ("navivendas".equalsIgnoreCase(sistema) || "navi".equalsIgnoreCase(sistema)) {
            // NAVI VENDAS / PDV+ (SQLite, arquivo navi_db.db) — PRODUTO (produto +
            // prod_cod_barras) / CLIENTE / FORNECEDOR + lookups (prod_grupo, prod_subgrupo,
            // prod_unidade, NCM e CEST do proprio produto) + RECEBER (conta_pagar_receber em
            // aberto). Sem contas a pagar: no NAVI a tabela e' so' de receber.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.navi.MigracaoNavi(ctx, listener, cancelCheck)
            );
        }

        if ("satfacil".equalsIgnoreCase(sistema)) {
            // SAT FACIL (Firebird 2.5, ODS 11) - PRODUTOS (cadastro, preco, custo e estoque
            // juntos) + SECAO/UNIDADES/FABRICANTES + NCM e CEST tirados do proprio produto,
            // CLIENTES, FORNECEDORES, CONTAS_RECEBER e CONTAS_PAGAR. A origem nao tem CST
            // de ICMS nem liga produto a PERFIL_FISCAL: a tributacao sai do REGIME do portal.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.satfacil.MigracaoSatfacil(ctx, listener, cancelCheck)
            );
        }

        if ("ecocentauro".equalsIgnoreCase(sistema)) {
            // ECO CENTAURO (Firebird, arquivo com extensao .ECO) — PRODUTO (TESTPRODUTOGERAL +
            // TESTPRODUTO por empresa) / CLIENTE (TRECCLIENTEGERAL) / FORNECEDOR (TPAGFORNECEDOR)
            // + lookups (TESTFABRICANTE, TESTGRUPO, TESTSUBGRUPO, unidade pela EMBALAGEM, NCM
            // pela CLASSIFICACAOFISCAL) + RECEBER (TRECPARCELA) / PAGAR (TPAGPARCELA), so' com
            // valorpendente > 0. Tributacao pelo CSF do TESTGRUPOICMS.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.ecocentauro.MigracaoEcoCentauro(ctx, listener, cancelCheck)
            );
        }

        if ("sgf".equalsIgnoreCase(sistema)) {
            // SGF — Sistema de Gerenciamento de Farmacia (Firebird). Mesma familia do SERVSIC,
            // com as tabelas renomeadas: produto TABEST1, categoria TABEST8, fabricante TABLAB
            // (nao o campo texto), fornecedor TABFORN (liga por CODIGO), cliente TABCLI (liga por
            // CODIGO — o CONTROLE esta vazio), receber TABRECEBER (uma tabela so', marca BAIXA) e
            // pagar PAGAR. Isolado em br.com.lcsistemas.syspdv.sgf.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.sgf.MigracaoSgf(ctx, listener, cancelCheck)
            );
        }

        if ("farmax".equalsIgnoreCase(sistema)) {
            // FARMAX (farmácia, Firebird ODS 13.x) — PRODUTO (PRODUTOS, estoque/preço da filial 0,
            // princípio ativo na descrição e tipo do medicamento pela LISTA_MARCACAO) /
            // FORNECEDOR (DISTRIBUIDORES) / CLIENTE (CLIENTES) + lookups (FABRICANTE=LABORATORIOS,
            // CATEGORIA=CLASSES, SUBCATEGORIA=GRUPOS, NCM, CEST) + RECEBER (CONTAS_RECEBER com
            // saldo) / PAGAR (CONTAS_PAGAR 'A', filiais 0 e 1). PMC em coluna própria.
            // Isolado em br.com.lcsistemas.syspdv.farmax.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.farmax.MigracaoFarmax(ctx, listener, cancelCheck)
            );
        }

        if ("sysloja".equalsIgnoreCase(sistema)) {
            // SYS LOJA / TK2000 (dump MySQL) — PRODUTO (produtos + codbarra p/ as barras) /
            // FORNECEDOR (forneced) / CLIENTE (clientes) + lookups (CATEGORIA=cdgrupos,
            // FABRICANTE=cadlabor, UNIDADE, NCM, CEST) + RECEBER (duplrece) / PAGAR (duplpaga),
            // ambos só com DatPag IS NULL. Tributação por regime (o script só cobriu o SIMPLES,
            // tabela 'B'). O schema do dump é sondado em execução. Isolado em br...syspdv.sysloja.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.sysloja.MigracaoSysloja(ctx, listener, cancelCheck)
            );
        }

        if ("sgasistemas".equalsIgnoreCase(sistema)) {
            // SGA SISTEMAS Firebird (SAC4WIN.FDB) — PRODUTO (PRODUTOS+RESUMOESTOQUEMES+
            // PROREFERENCIA)/FORNECEDOR/CLIENTE (+ CEPS p/ endereço) + lookups (CATEGORIA/
            // SUBCATEGORIA/FABRICANTE/UNIDADE/NCM/CEST) + RECEBER (ARECEBER+VENDAS+
            // RECEBIMENTOS)/PAGAR (APAGAR+COMPRAS+FORNECEDORES). Tributação por regime.
            // Cidade por IBGE direto (CEPS.IDCIDADE). Isolado em br...syspdv.sga.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.sga.MigracaoSga(ctx, listener, cancelCheck)
            );
        }

        if ("cmmsistemas".equalsIgnoreCase(sistema)) {
            // CMM SISTEMAS SQL Server (.BAK, schema dbo, banco restaurado "cmmsistemas") —
            // PRODUTO (Produtos+EstFil)/FORNECEDOR/CLIENTE (Clientes, fornecedor via CadFor=1)
            // + lookups (CATEGORIA/FABRICANTE/UNIDADE/NCM/CEST) + RECEBER/PAGAR (Situacao='A').
            // Tributação por regime, ids fixos do SCRIPT. Cidade por IBGE direto (CodMun).
            // Isolado em pacote próprio br.com.lcsistemas.syspdv.cmm.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.cmm.MigracaoCmm(ctx, listener, cancelCheck)
            );
        }

        if ("hiper".equalsIgnoreCase(sistema)) {
            // HIPER SQL Server (.BAK 2025, schema dbo) — PRODUTO (produto+produto_variacao/grade +
            // saldo_estoque)/FORNECEDOR/CLIENTE (entidade+pessoa_fisica/juridica) + lookups
            // (CATEGORIA/FABRICANTE/UNIDADE/NCM/CEST). Sem contas a receber/pagar. Cidade por IBGE.
            // Isolado em pacote próprio br.com.lcsistemas.syspdv.hiper.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.hiper.MigracaoHiper(ctx, listener, cancelCheck)
            );
        }

        if ("acmil".equalsIgnoreCase(sistema)) {
            // ACMIL Firebird 2.5 (ODS 11, Cp1252) — empresa única (CODEMP=1), soft-delete EXCLUIDO='*'.
            // PRODUTO (TB_PRODUTO + TB_UNIDADE/TB_SUBGRUPO/TB_GRUPO/TB_NCM/TB_CEST/TB_FABRICANTE +
            // TB_PRODUTOEAN + TB_PRODUTO_FORNECEDOR)/FORNECEDOR/CLIENTE (endereço por IBGE via
            // TB_CIDADE/TB_BAIRRO). Sem contas a receber/pagar. Tributação via GrupoTributacaoStep.
            // Isolado em pacote próprio br.com.lcsistemas.syspdv.acmil.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.acmil.MigracaoAcmil(ctx, listener, cancelCheck)
            );
        }

        if ("torge".equalsIgnoreCase(sistema)) {
            // TORGE — SQLite do PDV + os relatorios do sistema online, tudo num ZIP so'.
            // O .db traz produto e cliente; o custo vem do ListagemProdutos.csv, o contas a
            // receber do ContasReceber.csv e o fornecedor de um relatorio em PDF — nenhum
            // deles existe no SQLite. Os companheiros ficam na mesma pasta do .db
            // (ver PastaTorge). Sem categoria e sem contas a pagar: o TORGE nao exporta.
            // Isolado em pacote proprio br.com.lcsistemas.syspdv.torge.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.torge.MigracaoTorge(ctx, listener, cancelCheck)
            );
        }

        if ("bstsystem".equalsIgnoreCase(sistema)) {
            // BST SYSTEM — origem ACCESS (.mdb / Jet 3). O backup do cliente chega com nome
            // ".sql" e conteudo Access; o GerenciadorAccess confere a assinatura, carrega as
            // tabelas num H2 em memoria sob o schema "bst" e entrega a conexao. PRODUTO
            // (mercadorias ⋈ mercadorias2 por codun) + lookups (NCM, CEST, Unidade por
            // tipoun, Categoria por grupo, Subcategoria por setor), FORNECEDOR e CLIENTE
            // (clientes ⋈ clientes2). Sem receber/pagar: as tabelas existem e estao vazias.
            // Parente do SUPERMARKET (Sam System). Isolado em ...syspdv.bst.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.bst.MigracaoBst(ctx, listener, cancelCheck)
            );
        }

        if ("siac".equalsIgnoreCase(sistema)) {
            // SIAC — origem DBF (FoxPro/dBase): a pasta com os .DBF e' o banco, sem servidor
            // nem driver (leitor em br.com.lcsistemas.syspdv.dbf). SACMERC (produto, ate' 4
            // codigos de barras no mesmo registro), SACGRUPO (categoria), SACCLI, SACFORN,
            // SACDUPR (receber) e SACDUPP (pagar); endereco por IBGE via SACCID.
            // Isolado em pacote proprio br.com.lcsistemas.syspdv.siac.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.siac.MigracaoSiac(ctx, listener, cancelCheck)
            );
        }

        if ("totalcontrol".equalsIgnoreCase(sistema)) {
            // TOTAL CONTROL / CONTROL PDV — Firebird ODS 10 (o mais antigo que o worker abre).
            // PRODUTOS (unidade/grupo/fabricante soltos como texto dentro do produto),
            // PESSOAFISICA + PESSOAJURIDICA (cadastro partido por tipo de pessoa),
            // FORNECEDORES, RECEBER e PAGAR — aberto e baixado em tabelas separadas.
            // Endereco por NOME da cidade + UF. Isolado em ...syspdv.totalcontrol.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.totalcontrol.MigracaoTotalControl(ctx, listener, cancelCheck)
            );
        }

        if ("sic".equalsIgnoreCase(sistema)) {
            // SIC (WinSIC) — origem PARADOX (Borland/BDE): a pasta com os .DB e' o banco, sem
            // servidor nem driver (leitor em br.com.lcsistemas.syspdv.paradox, memo no .MB).
            // TabEst1 (produto, com unidade/fabricante/NCM soltos como texto dentro dele),
            // TabEst8 (categoria), TabCli, TabFor, TabCr1 (receber) e TabCp1 (pagar);
            // endereco por NOME da cidade + UF, que e' o que o SIC guarda.
            // Isolado em pacote proprio br.com.lcsistemas.syspdv.sic.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.sic.MigracaoSic(ctx, listener, cancelCheck)
            );
        }

        if ("neopdv".equalsIgnoreCase(sistema)) {
            // NEOPDV Firebird 2.5 (ODS 11.2). PRODUTO + PRODUTO_CODOPCIONAL (um produto do LC
            // por codigo de barras, estoque so' na primeira linha) + GRADE/CORES (variacao no
            // nome) + ESTOQUE/DEPARTAMENTO/NCM, FORNECEDOR, CLIENTE (endereco por IBGE via
            // MUNICIPIO) e FLUXOCAIXA, que guarda receber (CODCLIENTE) e pagar (CODFORNECEDOR)
            // na mesma tabela. Tributacao pelo regime: a origem nao tem CST.
            // Isolado em pacote proprio br.com.lcsistemas.syspdv.neopdv.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.neopdv.MigracaoNeopdv(ctx, listener, cancelCheck)
            );
        }

        if ("galago".equalsIgnoreCase(sistema)) {
            // GALAGO Firebird — farmacia. PRODUTOS (+ GRUPOS/SUBGRUPO/MARCAS/ESTOQUE loja 1)
            // FORNECED/PRODFOR, CLIENTES, PAGAR (EM ABERTO), RECEBER (em aberto).
            // CST/CFOP ramifica pelo REGIME (tabela B = SIMPLES, tabela A = NORMAL).
            // Isolado em pacote proprio br.com.lcsistemas.syspdv.galago.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.galago.MigracaoGalago(ctx, listener, cancelCheck)
            );
        }

        if ("cplus".equalsIgnoreCase(sistema)) {
            // C-PLUS Firebird — PRODUTO (+ SECAO/FABRICANTE/UNIDADE/CLASSIFICACAOFISCAL, estoque
            // somado de PRODUTOESTOQUE e 4 tabelas de PRODUTOPRECO) / FORNECEDOR / CLIENTE +
            // RECEBER (CONTARECEBER em aberto, saldo = valor - haveres de CONTARECEBERREC) +
            // PAGAR (CONTAPAGAR em aberto, saldo = valor - valorpg). O produto nao guarda CST:
            // o codigo sai do texto de CALCULOICMS e ramifica pelo REGIME (tabela B = SIMPLES,
            // tabela A = NORMAL). Isolado em pacote proprio br.com.lcsistemas.syspdv.cplus,
            // mapeado pelo "2 - SCRIPT VERSAO NOVA CPLUS.txt".
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.cplus.MigracaoCplus(ctx, listener, cancelCheck)
            );
        }

        if ("mercadinho".equalsIgnoreCase(sistema)) {
            // MERCADINHO Firebird 2.5 — PRODUTO (+ categoria de GRUPO e unidade de
            // PRODUTO.UNIDADE) e mais nada: o script so faz delete/alter em ncm, cest,
            // fabricante, cliente, fornecedor, receber e pagar, entao essas tabelas terminam
            // em zero de proposito. CST/CFOP ramifica pelo REGIME (tabela B = SIMPLES/CSOSN,
            // tabela A = NORMAL/CSTICMS) e a tributacao sai do GrupoTributacaoStep com a UF da
            // configuracao do job. Isolado em br.com.lcsistemas.syspdv.mercadinho, mapeado pelo
            // "1 - SCRIPT.txt".
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.mercadinho.MigracaoMercadinho(ctx, listener, cancelCheck)
            );
        }

        if ("interage".equalsIgnoreCase(sistema)) {
            // INTERAGE Firebird — TABPRO (+ TABGRU/TABFAB/NCM/CEST/UNIDADE por clasfiscal/cest/
            // unidade+qtdemb) / TABFOR / TABCLI + RECEBER (TITULOR em aberto/parcial) + PAGAR
            // (TITULOP em aberto). CST/CFOP ramifica pelo REGIME (cascata própria do .txt:
            // tabela B = SIMPLES, tabela A = NORMAL). Isolado em pacote próprio
            // br.com.lcsistemas.syspdv.interage.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.interage.MigracaoInterage(ctx, listener, cancelCheck)
            );
        }

        if ("trido".equalsIgnoreCase(sistema)) {
            // TRIDO PostgreSQL (schema public) — auto-peças; CST por classesimpostos; sem receber/pagar.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.trido.MigracaoTrido(ctx, listener, cancelCheck)
            );
        }

        if ("excel".equalsIgnoreCase(sistema) || "velosistemas".equalsIgnoreCase(sistema)
            || "meuerponline".equalsIgnoreCase(sistema) || "smbstore".equalsIgnoreCase(sistema)
            // BLING: a origem e' o ZIP do site, lido pelo LeitorBling no MigracaoEngine — mas
            // o resultado e' a mesma Planilha, entao os 16 steps do excel servem inteiros.
            || "bling".equalsIgnoreCase(sistema)) {
            // IMPORTADOR GENÉRICO DE EXCEL — origem = planilha (JSON normalizado do portal),
            // não banco. PRODUTOS (+ lookups NCM/CEST/CATEGORIA/UNIDADE/FABRICANTE +
            // tributação por regime), CLIENTE, FORNECEDOR, RECEBER e PAGAR — cada lista só
            // entra se vier no JSON. Isolado em br.com.lcsistemas.syspdv.excel.
            return Arrays.<AdaptadorMigracao>asList(
                new br.com.lcsistemas.syspdv.excel.MigracaoExcel(ctx, listener, cancelCheck)
            );
        }

        // Fallback: SYSPDV e demais sistemas Firebird
        // ── Guarda de integridade ────────────────────────────────────────────
        // Chegar aqui significa que nenhum roteamento por sistema casou. O único
        // sistema que legitimamente usa o adaptador padrão abaixo é o SYSPDV.
        // Qualquer outro nome vem do CATÁLOGO do portal (sistemas conhecidos por
        // script manual, ainda sem mapeamento em Java): falhar agora, com recado
        // claro, é melhor que rodar os steps do Syspdv num banco de outro
        // sistema — isso geraria dado errado com cara de migração bem-sucedida.
        String sis = (sistema == null) ? "" : sistema.trim();
        if (!sis.isEmpty() && !"syspdv".equalsIgnoreCase(sis)) {
            throw new IllegalStateException(
                "Sistema \"" + sis + "\" está no catálogo do portal, mas ainda NÃO tem mapeamento "
                + "no migrador automático. A migração desse sistema é feita por script manual — "
                + "acione o setor de migração para mapear a origem.");
        }

        // O SYSPDV existe em Firebird E em SQL Server: a fabrica passou a vender a versao em
        // SQL Server sem deixar de vender a de Firebird. Um backup real do cliente (10/09/2026)
        // confirmou que as duas tem as MESMAS tabelas e as mesmas colunas - as 77 que estes steps
        // leem existem nas duas, sem uma divergencia. O que difere e o dialeto de algumas funcoes
        // de texto, tratado em StepBase.tamTexto/trimSql pelo tipo de origem do job. Por isso os
        // mesmos steps atendem os dois bancos, e a origem e escolhida pelo arquivo enviado
        // (RegistroSistemas.origem(sistema, arquivo)).
        switch (versao) {
            case FB25:
            case FB30:
            case FB40:
            case FB50:
            case DESCONHECIDA:
            default:
                return Arrays.<AdaptadorMigracao>asList(
                    new MigracaoSyspdv(ctx, listener, cancelCheck)
                );
        }
    }

    /**
     * Sistemas que JÁ têm steps escritos, mas que nunca rodaram contra um banco
     * real do cliente.
     *
     * Ter código não é o mesmo que estar pronto: os steps foram traduzidos do
     * script manual e conferidos por leitura, sem nenhuma execução com dados de
     * verdade. Deixá-los passar entregaria uma migração com cara de bem-sucedida
     * e conteúdo não verificado — pior que recusar, porque ninguém iria conferir.
     *
     * O catálogo do portal mostra estes com a tarja "mapeado", e a recusa aqui é
     * o que mantém as duas pontas dizendo a mesma coisa.
     *
     * <b>Ao validar um deles com banco real:</b> tire daqui e mude o status para
     * "ok" em portal/src/lib/sistemasCatalogados.ts — as duas coisas juntas.
     */
    private static final java.util.Set<String> SEM_VALIDACAO_EM_BANCO_REAL =
        new java.util.HashSet<>(Arrays.asList("prosystem"));

    /** Quais sistemas seguem bloqueados. Usado pelo GuardaCatalogoSmoke. */
    public static java.util.Set<String> sistemasSemValidacaoEmBancoReal() {
        return java.util.Collections.unmodifiableSet(SEM_VALIDACAO_EM_BANCO_REAL);
    }

    private static void recusarSeNaoValidado(String sistema) {
        String sis = (sistema == null) ? "" : sistema.trim().toLowerCase();
        if (!SEM_VALIDACAO_EM_BANCO_REAL.contains(sis)) return;
        throw new IllegalStateException(
            "Sistema \"" + sis + "\" está no catálogo do portal com mapeamento escrito, mas "
            + "ainda NÃO foi validado contra um banco real — a migração automática dele "
            + "continua bloqueada. Use o script manual e acione o setor de migração para "
            + "validar a origem.");
    }
}

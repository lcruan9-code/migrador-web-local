---
name: project_lc_extrator
description: LC_EXTRATOR — extrator standalone (base LC_TRIBUTACAO) que exporta 6 entidades do lc_sistemas para Excel .xls
metadata: 
  node_type: memory
  type: project
  originSessionId: b3069258-ef99-4613-8fbc-7feec49fa45d
  modified: 2026-07-23T14:00:21.138Z
---

**LC_EXTRATOR** — app Java Swing standalone em `C:\PROJETOS\Ruan\NetBeansProjects\PROJETOS-LC\LC_EXTRATOR` (criado 2026-07-23). Clonado do scaffold do LC_TRIBUTACAO **NOVO** (`C:\PROJETOS\Ruan\NETBENAS - COWORK\LC_TRIBUTACAO` — front FlatLaf da Reforma Tributária, NÃO o antigo de `NetBeansProjects\PROJETOS-LC`). Libs reaproveitadas do projeto novo, sem criar libs novas. Pacote `lc_extrator`; main = `lc_extrator.view.TelaInicial`. Plataforma NetBeans nomeada `JDK_1.8` (explicit-platform) — build ant CLI exige `-Dplatforms.JDK_1.8.home`; no NetBeans já vem configurada.

**Front (FlatLaf 3.4):** tema claro, título decorado, cabeçalho roxo `RGB(63,42,115)` com logo `lc_logoSofthouse_para_fundo_escuro2.png`, `PainelEtapas` (grade de etapas com barras — reaproveitado, etapas = as 6 extrações), 2 progressbars (descrição+valor), log e botão roxo "Exportar Tudo". Libs: flatlaf-3.4, poi-5.2.5 + poi-ooxml-5.2.5 + poi-ooxml-lite + xmlbeans-5.2.0 + commons-compress-1.25 + commons-collections4-4.4 + SparseBitSet-1.3 + commons-io + log4j + mysql-connector-5.1.36.

**O que faz:** lê `lc_sistemas` via `rede.txt` (mesmo `GenericMysqlDAO`: IP/DB/USER/KEY/PORT + ID_EMPRESA_PADRAO) e gera **um `.xlsx` por entidade via SXSSF** (streaming, ~1M linhas; `IOUtils.setByteArrayMaxOverride(1GB)` no main): Clientes, Fornecedores, **Produtos_Estoque (juntos)**, Tributos, ContasReceber, ContasPagar.

**Arquitetura enxuta (não replicou entity/DAO):** `model/Consulta` (arquivo+aba+SQL) + `model/Consultas` (as 6 queries centralizadas) + `controller/service/ExportacaoService` (escritor SXSSF genérico via ResultSetMetaData → cabeçalhos dos aliases AS; trata Number/Date/Timestamp; estilo "@" texto p/ preservar zeros à esquerda em códigos NCM/CST/CEST/PIS). Tela Swing escrita à mão (sem .form), exporta em thread atualizando PainelEtapas.

**Regras de negócio dos SQLs:** cliente/fornecedor id_cidade→cidades(id), id_estado→estados(id) (LEFT JOIN p/ nome+UF). **Estoque NÃO é a coluna produto.estoque** — vem de `estoquesaldo` via `LEFT JOIN estoquesaldo es ON es.id_produto=p.id`, coluna `ESTOQUE_ATUAL=IFNULL(es.quantidade,0)` (no lc_sistemas testado é 1:1 — 1 empresa/1 local). Produtos expõe `ID_GRUPOTRIBUTACAO` (p.id_grupotributacao) que é a **ligação com o arquivo Tributos** (Tributos também carrega ID_GRUPOTRIBUTACAO). **Tributos = query da Reforma Tributária do LC_TRIBUTACAO NOVO** (30 cols): por `grupotributacao` (LEFT JOIN grupotributacao/grupotributacaocclasstrib/cclasstribcst/cfop/cst/ncm/cest, GROUP BY p.id), com CST/CFOP/NCM/CEST/PIS/COFINS/IPI/ICMS + CCLASTRIB + CBS/IBS. ContasReceber: LEFT JOIN cliente por id_cliente; VALOR_CORRIGIDO = valor_original - valor_rec. ContasPagar: LEFT JOIN fornecedor por id_fornecedor; VALOR = valor_original - valor_pag.

**JAR único (self-contained) 2026-07-23:** a pedido do usuário, empacota tudo num só jar (basta jar + rede.txt, sem pasta lib). Feito via `tools/FatJar.java` (merge de jars em memória — extrair p/ disco trava no Windows por causa dos milhares de arquivos do xmlbeans) + script `gerar_jar_unico.bat` na raiz (compila src, copia imagem, roda FatJar; produz `dist/LC_EXTRATOR.jar` ~19,7MB, 11835 entradas). FatJar: pula MANIFEST/module-info/assinaturas, **mescla META-INF/services** (crítico: WorkbookProvider/ExtractorProvider/ImageRenderer aparecem em poi E poi-ooxml — sobrescrever perderia providers), primeiro-vence p/ duplicatas. Verificado: jar rodado de pasta SEM lib/ abre GUI + conecta + gera os 6 .xlsx; ReadBack via WorkbookFactory (usa ServiceLoader) OK. Build no NetBeans continua gerando jar+lib normal — o .bat é o caminho do jar único.

**Verificado 2026-07-23** contra `lc_sistemas` local (root/123456): 6/6 SQLs OK (incl. Tributos 30 cols), compila 0 erros, `.xlsx` gerados e relidos com POI (Produtos+Tributos batem por ID_GRUPOTRIBUTACAO=158; ESTOQUE_ATUAL bate com banco; NCM/CEST preservam texto; datas dd/MM/yyyy). `dist/LC_EXTRATOR.jar` montado à mão (ant CLI faltava plataforma) — GUI abriu e conectou OK. **Pegadinha do manifest:** Class-Path folded manualmente com 1 entrada por linha quebra (o `jar` come os espaços das continuações) — usar UMA linha longa e deixar o `jar` dobrar. Distribuir **jar + pasta lib juntos**. Schema conferido no [[reference_banco_novo_schema]].

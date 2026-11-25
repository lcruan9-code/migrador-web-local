# ERP RETAGUARDA — estado

- **Objetivo:** sistema novo no worker (`syspdv/erpretaguarda/`) + promover no portal de
  "Incompleto" para "Ok".
- **Origem:** `DADOS.FDB`, Firebird **ODS 11 (Firebird 2.5)**, 19,5 MB, 192 tabelas (54 com linha).
- **Cliente da base:** loja de roupa em **BREVES/PA** (2.475 produtos, 361 pessoas).
- **Script do setor:** existe, **dois arquivos**, em
  `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\ERP RETAGUARDA\`:
  `2 - SCRIPT.txt` (mar/2025, cliente do PA) e `3 - SCRIPT 2.txt` (mar/2026, cliente do MA, mais
  completo: acrescenta cliente, categoria e NCM). `PROJETO.fcs` é binário de gerador de relatório
  (header `FC10K`), não é dado. Os `.rar` são as 4 entregas anteriores.
- **Escopo:** produto / cliente / fornecedor / **receber**. Contas a pagar **bloqueado no portal**.
- **Etapa atual:** **ENTREGUE — aguardando retorno do cliente.** O operador rodou a migração pelo
  portal em **25/11/2026** e mandou o resultado para o cliente testar. Nada a fazer até ele voltar.
- **Atualizado:** 2026-11-25

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| engine Firebird 2.5 | header do `.fdb` bytes 18-19 = `0x800b` → ODS 11 | `od -t u1 -N 24` → `0 32 11 128` |
| medir em instância privada, porta 3054 | 3050 é do worker; ele mata `fbserver.exe` por nome | cópia em `C:/tmp/erpret-fb25`, só `SELECT` |
| não editar `sistemasCatalogados.ts` | `catalogoSistemas.ts:254` filtra o catalogado que virou implementado | a tarja subiu para "Ok" sozinha |
| **os nomes do script existem iguais** no Firebird | o script roda sobre staging MySQL; podia ter renomeado | conferência nome a nome, 24/11: todos batem |
| **receber = `VL_RESTANTE > 0`** | a origem tem coluna de saldo de verdade | 3 medições concordam — ver abaixo |
| **pagar bloqueado** | `CPAGAR`, `CPPAGAMENTO`, `CPPAGAMENTO_LOTE` com **0 linha** | medição 24/11 |
| **fornecedor migra, mesmo dando 0** | a origem suporta (`PESSOA.FORN`) e o script cobre; esta base é que não tem nenhum | `FORN='N'` nas 361; COMPRA/CPAGAR/XMLPRODUTO vazias |
| **NCM e CEST migram, mesmo dando 0** | mesma razão | `NCM='00000000'` nos 2.475; `CEST` sem nenhum de 7 dígitos |
| **código de barras vai como está** | tirar as letras de `9033474LP03346` daria `903347403346` — 12 dígitos que passariam por um GTIN que ninguém cadastrou | 53 dos 2.475 têm letra/símbolo; o maior tem 14 caracteres (não trunca nos 15) |
| **o balcão não migra** | contrato §5 | `PESSOA` 1 = "CONSUMIDOR FINAL"; os 55 títulos dele estão quitados (saldo 0) |

## As 5 correções sobre o script do setor

| # | o script faz | o worker faz | por quê (medido) |
|---|---|---|---|
| 1 | só o SIMPLES (`where c.tabela = 'B'`) | ramifica pelo regime: SIMPLES lê `CSOSN` na tabela 'B', NORMAL lê `CSTICMS` na 'A' | contrato §5; a origem tem as duas colunas |
| 2 | `whatsapp → fax` fixo | telefone por **ordem de utilidade** | `FONE1` vazio nas **361**, `CELULAR1` em 3, `WHATSAPP` em **153** → 150 clientes teriam o único telefone no campo FAX |
| 3 | ignora a `MARCA` | migra para `fabricante` | `PRODUTO.FK_MARCA` preenchido nos **2.475** |
| 4 | cidade por nome (`cidades.nome = municipio`) | **IBGE** primeiro (`PESSOA.CODMUN`), nome como 2ª tentativa | o IBGE acerta 357 das 361 |
| 5 | não toca no financeiro | migra o `CRECEBER` | 3.374 títulos, 570 em aberto, R$ 57.637,11 |

Também: o fornecedor do script sai **sem telefone** (grava só `concat('TELEFONE: ', fone1, ...)` na
obs, com celular e fax vazios de propósito) — aqui vai nos campos próprios; e a normalização de
unidade do script era **lista fechada** (`'0','789','1UN','.','%','','UN.','UN1','210',',UN','UND'`),
que virou regra de forma em `ErpRetUtil.unidade` (sem letra → 'UN'; 'UN'/'UND' com sujeira → 'UN'),
porque a lista é dos clientes que o setor atendeu e o próximo traz lixo novo.

## Por que `VL_RESTANTE > 0` é o filtro certo

Três medições independentes, todas do próprio banco (24/11/2026):

1. `SITUACAO = 'T'` (2.803 títulos) tem `VL_RESTANTE` **zerado em todos**;
2. `SITUACAO` 'A' (306) + 'P' (265) somam **exatamente** os R$ 57.637,11 de `VL_RESTANTE` — e os
   'A' são justamente os que não têm nenhuma linha em `CRRECEBIMENTO`;
3. a soma de `CRRECEBIMENTO.VALOR_RECEBIDO` (R$ 498.577,72) bate **exatamente** com a de
   `CRECEBER.VRECEBIDO`, e **nenhum** título diverge.

Por saldo são 570 títulos; por `SITUACAO IN ('A','P')` seriam 571 — um está marcado aberto com
saldo zero. Fica o saldo.

## Números medidos na origem × obtidos no destino

| entidade | origem | destino (prova real) | bate |
|---|---:|---:|:--:|
| títulos a receber em aberto | 570 | **570** | ✅ |
| soma do saldo em aberto | 57.637,11 | **57.637,11** | ✅ |
| pagos em parte | 264 (dos 265 'P', um tem saldo 0) | **264** | ✅ |
| produtos | 2.475 | 2.475 | ✅ |
| soma do preço de venda | 538.266,26 | **538.266,26** | ✅ |
| soma do estoque | 2.125,00 (com −459 em 312 negativos) | **2.584,00** | ✅ ver nota |
| clientes (361 − o balcão) | 360 | 360 (+2 fixos = 362) | ✅ |
| categorias (20 grupos − "DIVERSOS") | 19 | 19 (+1 fixo = 20) | ✅ |
| marcas (2 − "DIVERSOS") | 1 | 1 (+1 fixo = 2) | ✅ |
| fornecedores | 0 | 0 (só os 2 fixos) | ✅ |
| NCM / CEST | 0 válidos | 0 (só o fixo) | ✅ |
| contas a pagar | 0 | 0 | ✅ |
| clientes com telefone em campo próprio | 156 com algum número | **155** | ✅ ver nota |

**Nota do estoque:** +459,00 é a soma dos 312 saldos negativos que o `AjusteGeralStep` zera no
fim, para todos os sistemas (2.125 + 459 = 2.584). Não é perda nem invenção.

**Nota do telefone:** 1 dos 156 não chegou — o `WHATSAPP` da origem tem 6 valores com 3 dígitos e
2 com 2 dígitos (lixo de cadastro), e o `limparTelefone` descarta o que não é telefone.

**Nota do código de barras:** chegaram 2.351 dos 2.475. Os 124 restantes não eram GTIN válido e o
corretor do `AjusteGeralStep` moveu **123** para a `referencia`; 1 tinha barra só de zeros e foi
apenas limpo (a origem tem 2 assim). Nada se perdeu em silêncio. Por isso o `ErpRetProdutoStep`
grava na `referencia` só o `PREFIXO_BALANCA` (13 produtos) — o campo fica livre para a realocação.

**Acento:** "AMANDA LEÃO" chega como "AMANDA LEAO". **Não é defeito deste pacote** — a leitura do
Firebird entrega o byte certo (conferido: code point 195 com `charSet=Cp1252`, `encoding=WIN1252`,
`ISO-8859-1`, `NONE` e `CAST ... OCTETS`, todos iguais) e quem tira é a tabela `SUBS` do
`AjusteGeralStep`, que remove acento de todo campo de texto de **todos** os sistemas do worker, de
propósito.

## Arquivos criados/alterados

```
worker-java/src/br/com/lcsistemas/syspdv/erpretaguarda/MigracaoErpRetaguarda.java      (novo)
worker-java/src/br/com/lcsistemas/syspdv/erpretaguarda/step/ErpRetUtil.java            (novo)
worker-java/src/br/com/lcsistemas/syspdv/erpretaguarda/step/ErpRetCidades.java         (novo)
worker-java/src/br/com/lcsistemas/syspdv/erpretaguarda/step/ErpRetTelefones.java       (novo)
worker-java/src/br/com/lcsistemas/syspdv/erpretaguarda/step/ErpRetCategoriaStep.java   (novo)
worker-java/src/br/com/lcsistemas/syspdv/erpretaguarda/step/ErpRetFabricanteStep.java  (novo)
worker-java/src/br/com/lcsistemas/syspdv/erpretaguarda/step/ErpRetUnidadeStep.java     (novo)
worker-java/src/br/com/lcsistemas/syspdv/erpretaguarda/step/ErpRetNcmStep.java         (novo)
worker-java/src/br/com/lcsistemas/syspdv/erpretaguarda/step/ErpRetCestStep.java        (novo)
worker-java/src/br/com/lcsistemas/syspdv/erpretaguarda/step/ErpRetFornecedorStep.java  (novo)
worker-java/src/br/com/lcsistemas/syspdv/erpretaguarda/step/ErpRetClienteStep.java     (novo)
worker-java/src/br/com/lcsistemas/syspdv/erpretaguarda/step/ErpRetProdutoStep.java     (novo)
worker-java/src/br/com/lcsistemas/syspdv/erpretaguarda/step/ErpRetReceberStep.java     (novo)
worker-java/test/.../erpretaguarda/step/ErpRetRegrasTest.java              (novo, 16 testes)
worker-java/src/br/com/lcsistemas/syspdv/adaptador/FabricaMigracao.java    (case "erpretaguarda")
portal/src/lib/catalogoSistemas.ts                                         (SISTEMAS + pagar bloqueado)
docs/CATALOGO_STEPS.md                                                     (linha erpretaguarda)
```

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | BUILD CONCLUIDO COM SUCESSO | 2026-11-25 |
| `run-tests.bat` | **879 testes, 0 falhas** (16 novos) | 2026-11-25 |
| `validar_colunas.ps1` | **39 = a baseline exata**; `erpret` aparece 0 vezes | 2026-11-25 |
| `npx tsc --noEmit` / `npx next build` | exit 0 | 2026-11-25 |
| 3 testes de contrato do portal | OK | 2026-11-25 |
| **prova real SIMPLES** | 12 steps, **0 erros**, 3 s; receber 570 / R$ 57.637,11 | 2026-11-25 |
| **prova real NORMAL** | 2.475 produtos com CST tabela 'A' código 00; nenhum `id_cst` nulo | 2026-11-25 |

## Pendências e bloqueios

- **O receber não tem gabarito do cliente.** Esta entrega não veio com relatório do ERP
  RETAGUARDA. O filtro está sustentado pelas três medições acima, que são do próprio banco, mas
  **não foi conferido contra um relatório que o sistema tenha gerado**. Antes de entregar a
  migração de um cliente, compare a linha que o `ErpRetReceberStep` loga (quantidade e soma) com o
  relatório de crediário dele. Está registrado como LIMITAÇÃO no javadoc do step.
- **Contas a pagar** — liberar quando chegar base com título, conferida contra relatório.
- **`CRRECEBIMENTO` (4.234 linhas)** não é usada: o saldo já vem do próprio título. Se um dia
  precisar de histórico de pagamento, é por ali.
- **Fornecedor** — nunca exercitado contra dado real (esta base tem zero). O primeiro cliente com
  fornecedor é que vai provar o step; o log da distribuição do `FORN` está lá para isso.
- **`PRODUTO.CSTICMS` = '00' e `CSOSN` = '102'** nos 2.475: cada regime lê a sua coluna, mas sem
  variedade de dado a escolha não foi exercitada além do padrão.

## PRÓXIMA AÇÃO EXATA

**ESPERAR o retorno do cliente — não mexer no pacote por conta própria.** A migração já foi rodada
pelo operador em 25/11/2026 e está em teste com o cliente.

Quando o retorno chegar:

1. Se ele apontar divergência no **contas a receber**, é a LIMITAÇÃO conhecida: o filtro
   (`VL_RESTANTE > 0` → 570 títulos / R$ 57.637,11) nunca foi conferido contra relatório do
   próprio ERP RETAGUARDA. Peça o relatório de crediário dele e compare com a linha que o
   `ErpRetReceberStep` loga no job antes de mudar qualquer filtro.
2. Se reclamar de **acento sumido** ("LEAO" em vez de "LEÃO"), **não é defeito deste pacote**: é a
   tabela `SUBS` do `AjusteGeralStep`, que tira acento de todo texto de todos os sistemas do
   worker, de propósito. Mudar isso é decisão que vale para a migração inteira, não só para aqui.
3. Se reclamar de **produto sem código de barras** (124 dos 2.475), o valor original está na
   `referencia` em 123 deles — o corretor de GTIN recusou porque não era GTIN válido.
4. Se reclamar de **fornecedor vazio**, a base não tinha nenhum (`FORN='N'` nas 361 pessoas); o log
   do `FornecedorStep` mostra a distribuição.

## Último ponto seguro

Commit `erpretaguarda` em `main`, no runner e no portal publicado.

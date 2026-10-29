# I9 AMAZON / I9 EMPRESA — estado

- **Objetivo:** levar o I9 do script manual para um pacote de migração no worker.
- **Origem:** **dump MySQL** do schema `i9erp` (o catálogo do portal registra `.sql / .zip`,
  grupo `mysql`). No worker isso é o tipo de origem **`mysqldump`**, o mesmo de STI3, SYSON,
  HERA e PONTTI.
- **Escopo do script do setor:** produto (com farmácia/SNGPC), categoria, subcategoria,
  unidade, NCM, CEST, fabricante, fornecedor, cliente, receber e pagar — cobertura
  completa.
- **Etapa atual:** **planejamento sem banco.** O operador ainda não tem a base; este
  documento é o mapeamento extraído do script, com o que precisa ser medido quando ela
  chegar.
- **Atualizado:** 2026-10-29

## Situação de partida

No catálogo do portal como `i9amazon`, rótulo "I9 Amazon / I9 Empresa", **status
`mapeado`** (o script cobre os 6 grupos) e **49 migrações** feitas à mão — é um dos
sistemas mais rodados do setor. Não há pacote nenhum no worker.

Veio junto um `0 - PROJETO.fcs`, que é projeto do **Full Convert**. O arquivo é cifrado e
não dá para ler a conexão de origem dele. Ele indica que **em algum cliente a base nativa
não é MySQL** e o setor converte antes — o que chega ao worker, de qualquer forma, é o dump
de `i9erp`. **A confirmar com o operador** (ver Perguntas).

## De-para das tabelas (extraído do script)

| destino | origem |
|---|---|
| produto | `cad_produto` (+ `cad_produto_medicamento`, `cad_produto_gtin`, `cad_produto_fornecedor`) |
| categoria | `cad_categoria`, alcançada pelo caminho `cad_produto` → `cad_subcategoria` → `cad_categoria` |
| subcategoria | `cad_subcategoria`, **todas na categoria 1** |
| unidade | `cad_produto.unidade` (texto no próprio produto) |
| ncm / cest | `cad_produto.ncm` e `cad_produto.cest` |
| fabricante | `cad_cliente` com `isfabricante = 1`; `cad_produto.fabricante` é FK para `cad_cliente.id` |
| fornecedor | `cad_cliente` com `isfornecedor = 1`; o vínculo com o produto é a tabela `cad_produto_fornecedor` |
| cliente | `cad_cliente` com `iscliente = 1` |
| receber | `fin_receber` |
| pagar | `fin_pagar` |
| tributação | `cad_trib_icms`, `cad_trib_pis`, `cad_trib_cofins` |

**Um cadastro só para três papéis:** `cad_cliente` é cliente, fornecedor e fabricante ao
mesmo tempo, separados pelas flags `iscliente` / `isfornecedor` / `isfabricante`. A mesma
pessoa pode ser mais de um — e aí entra nas duas (ou três) tabelas do LC, que é como o LC
trabalha.

## Regras de negócio que o script carrega

### 1. Farmácia (SNGPC) — este sistema atende drogaria

`cad_produto_medicamento` alimenta os campos de medicamento do LC. Três de-paras:

| campo | origem → destino |
|---|---|
| `sngpcclasse` → `med_classeterapeutica` | `1-Antimicrobiano` → `ANTIMICROBIANO`; `2-Psicotropicos` → `CONTROLE ESPECIAL`; o resto passa como está |
| `sngpclista` → `portaria_med` | `A-1` → `R. AMARELA: A1`; `A-2` → `R. AMARELA: A2`; `B-1`/`B-2` → `R. AZUL: B1`/`B2`; `C-1`..`C-5` → `R. BRANCA: C1`..`C5`; o resto passa |
| `sngpcum` → `med_unidademedida` | `2-frasco` → `FRASCOS`; **qualquer outra coisa** → `CAIXAS` |

E `sngpcprolongado` → `med_usoprolongado`: `Nao` → `NAO`, `Sim` → `SIM`.

### 2. A cascata de código de barras (a parte mais trabalhosa do script)

`cad_produto_gtin` tem **vários códigos por produto**. O script distribui em cascata e, no
fim, **gera uma planilha dos códigos que sobraram** para mandar junto com a migração:

1. o 1º GTIN vai para `cod_barras` → `produto.codigo_barras`
2. o próximo vai para `cod_referencia` (se estiver vazia) → `produto.codigo`
3. o próximo vai para `cod_fabricante` (se estiver vazio) → `produto.referencia`
4. os seguintes vão **concatenados** no `cod_fabricante`, separados por espaço
5. se o `cod_fabricante` passar de 15 caracteres, ele é zerado e a cascata recomeça
6. o que ainda sobrar sai numa consulta final, salva em Excel e entregue com a migração

> **Isto não cabe no destino como está.** O script faz
> `alter table lc_sistemas.produto modify column referencia varchar(150)`, e o worker não
> pode alterar o schema — o destino é H2 montado do `banco_novo.sql`, onde `referencia` é
> `varchar(50)`. Decisão necessária (ver Perguntas).

### 3. CST e CFOP

O CST vem de `cad_trib_icms.icms_cst_nfce`, via `cad_produto.id_trib_icms`. O de-para do
script é **só da tabela B (Simples)**:

| origem | vira |
|---|---|
| 0, 10, 20 | 102 |
| 40, 50, 51 | 300 |
| 60 | 500 |
| 90 | 900 |
| não existe na tabela `cst` | 102 |
| o resto | ele mesmo |

CFOP: **355** quando o código é 60 ou 500, **289** no resto — que é a regra da casa.

> O script **não trata o regime NORMAL**. Pelo contrato (seção 5), a tributação ramifica
> pelo regime do portal: `SIMPLES` → tabela B, `NORMAL` → tabela A. O de-para acima vale
> para o Simples; falta o equivalente para o Normal (ver Perguntas).

### 4. Cadastros excluídos

- Categoria: fora `Geral`, `Diversos`, `padrao`.
- Subcategoria: fora `1`, `9999`, `0`.
- Cliente: fora `DIVERSOS`, `1`, `CONSUMIDOR FINAL` — é o balcão, e bate com o contrato.

### 5. Financeiro

| | receber | pagar |
|---|---|---|
| tabela | `fin_receber` | `fin_pagar` |
| filtro | `situacao in ('ABERTO','VENCIDO')` **e** `dt_quitacao is null` | `situacao in ('ABERTO','VENCIDO')` |
| valor | `v_principal - v_pago` | `v_principal` |
| contraparte | `cliente_id` → cliente | `fornecedor_id` → fornecedor |
| documento | `numero`, vazio quando contém `/` | `origem` |
| tipo / status | `FD` / `CA` | `FP` / `CA` |

> **Os dois lados não usam o mesmo critério**, e isso é suspeito: o pagar não confere a
> data de quitação nem desconta o que já foi pago. Ver Perguntas.

### 6. Endereço e telefone

- Cidade por IBGE: `cad_cliente.cod_cidade` → `lc_sistemas.cidades.codigocidade`. O padrão
  do script é **BRAGANÇA/PA** (cidade 206, estado 14) — isso é do cliente daquela migração,
  não do sistema: no worker vem do portal.
- Telefone: o script preenche **os campos próprios e a obs**, com
  `formatar_telefone(x, 91)` — o 91 é o DDD do Pará, assumido quando o número vem sem DDD.
  O `limparTelefone` do worker **não** completa DDD (ver Perguntas).

## Perguntas para o operador

1. **O que o cliente entrega?** O `.fcs` sugere que em alguma instalação a base nativa não
   é MySQL e o setor converte com o Full Convert. Se o que chega ao worker é sempre o dump
   de `i9erp`, o tipo de origem é `mysqldump` e está resolvido. Se o cliente entrega a base
   nativa, preciso saber qual banco é.
2. **Os códigos de barras que sobram.** No LC a `referencia` é `varchar(50)` e não dá para
   aumentar. Opções: (a) guardar quantos couberem e jogar o resto em `observacoes` do
   produto, que é texto longo; (b) manter a planilha de sobras como hoje; (c) as duas. A
   (a)+(c) é o que eu faria, porque não perde o dado nem o relatório.
3. **Regime NORMAL.** O script só tem o de-para do Simples. Quando o portal mandar NORMAL,
   mapeio o CST da origem para a tabela A (0/10/20 → `00`, 40/50/51 → `40`, 60 → `60`,
   90 → `90`) — confirma?
4. **O pagar não desconta o valor pago nem confere a quitação.** É de propósito (porque no
   I9 o `fin_pagar` já some quando quita) ou é esquecimento do script? Isso muda o valor
   migrado.
5. **DDD 91 assumido no telefone.** Mantenho a regra de completar com o DDD do estado do
   cliente, ou deixo o telefone como está na origem?
6. **Custo:** o script põe `pre_vcusto_medio` em `preco_custo` e `pre_vcusto_inicial` em
   `custo_medio` — parece invertido. Confirmar com quem conhece o I9.

## O que medir quando a base chegar

Pronto para delegar ao `migracao-executor`:

- Panorama: tabelas com linhas; estrutura de `cad_produto`, `cad_cliente`,
  `cad_categoria`, `cad_subcategoria`, `cad_produto_gtin`, `cad_produto_fornecedor`,
  `cad_produto_medicamento`, `cad_trib_icms`, `cad_trib_pis`, `cad_trib_cofins`,
  `fin_receber`, `fin_pagar`.
- `cad_cliente`: contagem por flag (`iscliente`, `isfornecedor`, `isfabricante`) e quantos
  acumulam mais de um papel; o balcão; documento e telefone preenchidos; `cod_cidade`
  resolvendo em `cidades`.
- `cad_produto_gtin`: quantos códigos por produto (distribuição), e quantos produtos
  passariam de 3 códigos — é o que dimensiona a decisão da pergunta 2.
- `cad_trib_icms`: conteúdo inteiro, e a distribuição de `icms_cst_nfce` nos produtos.
- `cad_produto_medicamento`: quantas linhas, e a distribuição de `sngpcclasse`,
  `sngpclista` e `sngpcum` — para ver se os de-paras do script cobrem tudo.
- Financeiro: por `situacao`, quantidade e soma; quantos com `dt_quitacao` preenchida e
  `situacao` ainda ABERTO/VENCIDO; quantos com `v_pago > 0` entre os abertos — é o que
  responde a pergunta 4.
- **A pergunta que as duas últimas entregas ensinaram:** antes de aceitar que
  `fin_receber.cliente_id` é o `cad_cliente.id`, procurar a **view ou procedure do próprio
  sistema** que lista o contas a receber e conferir com um documento (nota/venda). Ver
  `reference_lsinsgestor` na memória.

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| Origem `mysqldump`, schema `i9erp` | o catálogo registra `.sql / .zip` e o script roda todo em `i9erp` | `sistemasCatalogados.ts` + o script |
| Nada de step antes de medir | as duas entregas anteriores provaram que presumir custa caro | ver `docs/estado/lsinsgestor.md` |

## PRÓXIMA AÇÃO EXATA

Quando a base chegar: delegar a medição acima e **só então** escrever os steps. Até lá, as
6 perguntas ao operador são o que destrava o mapeamento.

## Último ponto seguro

Nada commitado além deste documento.

# Unificador de múltiplas empresas — design

Data: 2026-09-03
Status: aprovado, pronto para plano de implementação

## Problema

Um cliente com várias lojas hoje termina a migração com um banco LC por loja. Juntar
essas lojas num único `lc_sistemas` — cadastro unificado, estoque e financeiro
separados por empresa — é feito à mão, com scripts SQL adaptados caso a caso.

Esse trabalho manual foi executado e validado em 2026-09-03, unificando o banco
`empresa` (filial) dentro de `lc_sistemas` (matriz). O processo funcionou, mas
revelou cinco armadilhas que só apareceram porque os dados foram inspecionados
antes: local de estoque errado, CPF zerado ligando clientes distintos, nomes
ambíguos, estoque perdido por colisão de nome, e número de documento herdado
apontando para vendas de outra empresa.

O objetivo é transformar esse processo validado numa funcionalidade do migrador web,
capaz de unificar N lojas numa rodada, sem repetir a análise manual a cada cliente.

## Escopo

**Dentro:** produto (e cadastros auxiliares), cliente, fornecedor, estoque,
contas a receber e a pagar em aberto.

**Fora:** vendas, entradas, notas fiscais, caixa e qualquer documento fiscal.
Isso é uma decisão de produto, não uma limitação técnica — migrar movimento
histórico entre empresas quebraria a numeração fiscal.

## Entrada e saída

**Entrada:** dumps `.sql` de bancos `lc_sistemas` já migrados. Um declarado como
matriz, os demais como filiais. O unificador roda *depois* da migração de cada
loja, não no lugar dela.

**Saída:** um `TabelasParaImportacao.sql` único para download, mais o relatório de
conferência na tela. O banco do cliente nunca é tocado pelo worker.

## Arquitetura

### Onde vive

`worker-java/src/br/com/lcsistemas/syspdv/unificador/` — pasta isolada, no mesmo padrão
dos demais sistemas de origem. O `build.bat` compila `syspdv` e `host_hotline`
recursivamente, então a pasta entra na compilação sem alteração no script.

O sistema é declarado em `RegistroSistemas`, como qualquer outro:

```java
MAP.put("lcsistemas", new Origem("mysqldump", "", "lc_sistemas"));
```

Nenhum serviço novo, nenhuma porta nova. O worker já roteia vários sistemas num
processo só; o unificador entra como mais um, com um modo próprio.

### Banco de trabalho

**Reusa o `GerenciadorMysqlDump` que já existe** (`syspdv/mysqldump/`). Ele sobe um
container `mysql:5.7` efêmero por job, com porta livre negociada (retry para o WinNAT
do Windows), nome de container único — o que permite jobs concorrentes — e label
`migrador-job` para limpeza. É o mesmo mecanismo usado hoje pelos sistemas STI3 e
Supermarket.

Isso resolve o isolamento sem nenhuma infraestrutura nova: os dumps nunca tocam o
MySQL da máquina, que hospeda bases de cliente. O container morre com o job.

A única extensão necessária é restaurar **N dumps em N schemas** dentro do mesmo
container, em vez de um dump só. Os schemas de trabalho vivem dentro do container e
desaparecem com ele.

Se o Docker não estiver disponível, `GerenciadorMysqlDump.dockerDisponivel()` já
devolve falso e o unificador responde `503 — Docker indisponível`; os demais sistemas
continuam funcionando normalmente. `limparOrfaos()` já remove containers de jobs
interrompidos.

### Fluxo em duas etapas

A decisão de qual `id_empresa` cada filial ocupa é do operador, não do sistema.
Isso exige parar entre a inspeção e a execução.

| Etapa | Rota | Responsabilidade |
|---|---|---|
| 1 | `POST /api/unificar/inspecionar` | Recebe 1 matriz + N filiais, restaura cada dump num schema de trabalho, e devolve o que encontrou |
| 2 | `POST /api/unificar/executar` | Recebe o mapa confirmado e as flags, roda os steps, gera o dump unificado |

Entre as duas, o job fica em `aguardando_confirmacao`. **O container é encerrado ao fim
da inspeção** e a execução sobe outro, restaurando os dumps de novo. Custa alguns
minutos a mais, mas nenhum container fica de pé esperando um operador que pode nunca
voltar à tela.

Schemas de trabalho, dentro do container do job: `matriz`, `f1` … `fN`. Não é preciso
prefixo de isolamento — o container é exclusivo do job e é destruído ao fim dele.
`GerenciadorMysqlDump.limparOrfaos()` já varre containers de jobs interrompidos.

**Upload:** o portal já sobe arquivos grandes em pedaços por `/api/chunk` e
`/api/finalize`. O unificador usa esse mesmo caminho, uma vez por arquivo, marcando
cada um como `matriz` ou `filial` — não introduz um parser multipart próprio nem
altera o existente.

**Corpo da etapa 2:**

```json
{
  "jobId": "…",
  "filiais": [
    { "schema": "uni_abc_f1", "idEmpresa": 2, "idLocalEstoque": 3, "criarEmpresa": false, "criarLocal": false },
    { "schema": "uni_abc_f2", "idEmpresa": 3, "idLocalEstoque": null, "criarEmpresa": true,  "criarLocal": true }
  ],
  "dedupProdutoPorNome": true,
  "tabelas": ["PRODUTO","CLIENTE","FORNECEDOR","ESTOQUE","RECEBER","PAGAR"]
}
```

## Alocação de empresas

Para cada empresa encontrada nos dumps, a inspeção classifica em três estados:

| Estado | Detecção | Proposta |
|---|---|---|
| Em uso | tem produto, estoque, receber, pagar ou venda | nunca reutiliza |
| Cadastrada e vazia | existe em `empresa`, zero movimento | sugere reaproveitar |
| Livre | id não existe | cria o cadastro a partir dos dados do dump da filial |

A proposta é editável na tela antes de rodar. Com a matriz do caso validado
(empresa 1 em uso, empresa 2 cadastrada e vazia) e três filiais, a sugestão seria
filial A → 2 (reaproveita), filial B → 3, filial C → 4.

A edição tem um limite: apontar uma filial para uma empresa classificada como
**em uso** é recusado pela etapa 2, com a lista do movimento encontrado. Duas
filiais na mesma empresa também são recusadas. O operador ajusta a proposta;
não a contradiz.

### Local de estoque

O `id_localestoque` é sempre lido da tabela `localestoque` pela `id_empresa` de
destino — nunca derivado do número da empresa. No caso validado, o local da
empresa 2 era o `3`; o `2` pertencia à empresa 1 e estava inativo. Um script que
assumisse `id_localestoque = id_empresa` gravaria estoque no lugar errado.

Se a empresa de destino não tem local ativo, o unificador cria um.

## Loop por filial

Os steps rodam **uma vez por filial, em sequência, contra a matriz que vai
crescendo**. Quando a filial 2 é processada, ela já enxerga os produtos criados
pela filial 1.

Isso é o que faz a unificação de várias lojas funcionar: um produto presente em
três lojas e sem código de barras em nenhuma entra uma vez só. Processar cada
filial contra a matriz original produziria três cadastros do mesmo item.

## Steps

Em `unificador/step/`, na ordem validada. Cada step executa SQL parametrizado por
schema de origem e empresa de destino, e roda em transação própria.

| # | Step | Regra |
|---|---|---|
| 1 | `MapaFornecedorStep` | de-para por CNPJ válido → fallback por nome |
| 2 | `MapaClienteStep` | de-para por CPF/CNPJ válido |
| 3 | `MapaProdutoStep` | código de barras → nome exato → líder interno da filial |
| 4 | `CadastroAuxiliarStep` | categoria, subcategoria, fabricante, unidade, ncm, cest — só acrescenta |
| 5 | `FornecedorStep` | insere apenas os novos |
| 6 | `ProdutoStep` | insere apenas os líderes sem casamento |
| 7 | `EstoqueStep` | `SUM` por produto de destino → `ajusteestoque` → `estoque` → `estoquesaldo` |
| 8 | `ClienteStep` | insere apenas os novos |
| 9 | `FinanceiroStep` | receber e pagar em aberto (`status = 'CA'`) |
| 10 | `ConferenciaStep` | relatório final |

O de-para vive em tabelas `mig_map_produto`, `mig_map_cliente` e
`mig_map_fornecedor` no schema da matriz, com uma coluna `schema_origem` para
distinguir as filiais. A coluna temporária `mig_id_origem` nas tabelas de destino
amarra cada registro criado à sua origem e é removida ao fim da rodada.

## Regras de deduplicação

### Produto

Cascata: **código de barras** (não vazio) → **nome exato** → novo. Desempate por
`MIN(id)` em ambos os níveis.

O fallback por nome vem ligado, mas a tela mostra antes de rodar quantos produtos
casariam só por nome, com uma amostra dos pares, e permite desligá-lo. Nome exato
é uma chave frágil em catálogos com descrições genéricas — o operador precisa ver
o que está sendo unido.

**Dedup interna da filial:** entre os produtos que não casaram com a matriz, nomes
repetidos elegem um líder (`MIN(id)`). Só o líder vira produto novo; os demais
apontam para ele. Sem isso, dois produtos da filial com o mesmo nome viram dois
cadastros ou, pior, um sobrescreve o estoque do outro.

### Cliente

Chave: `cpf_cnpj` válido, com desempate por `MIN(id)`.

Documentos inválidos — menos de 11 dígitos, ou zerados (`00000000000`,
`00000000000000`) — **nunca** são usados como chave. No caso validado, a filial
tinha `CLIENTE FINAL` e `SAIDAS` com CPF zerado, e a matriz tinha dois clientes
reais com o mesmo CPF zerado; casar pelo documento cru ligaria o balcão da filial
a uma pessoa física.

Os clientes de balcão (`CLIENTE FINAL`, `SAIDAS`) não são migrados, seguindo o
padrão do LC.

### Fornecedor

Chave: `cnpj_cpf` válido → fallback por nome, desempate por `MIN(id)`. Mesma
exclusão de documentos zerados: `PADRAO` e `AJUSTE DE ESTOQUE` existem nos dois
lados com `00.000.000/0000-00` e só se resolvem por nome.

## Estoque

O saldo da filial é agregado com `SUM` por produto de destino antes de gravar,
porque dois produtos da filial podem ter casado no mesmo produto da matriz. Sem
a agregação, um saldo sobrescreve o outro.

Grava o trio `ajusteestoque` → `estoque` → `estoquesaldo` na empresa e local da
filial, com `id_naturezaoperacao` de ajuste por correção de divergência (entrada).

O campo `produto.estoque` da matriz **não é alterado** em nenhuma hipótese — ele
representa a visão da empresa 1. A separação por empresa vive em `estoquesaldo`,
pela combinação `id_empresa` + `id_localestoque`.

Saldos negativos e produtos que não sejam `tipo_produto = 'PRODUTO'` ficam fora.

## Financeiro

Migra apenas títulos em aberto: `status = 'CA'`. Fora disso, `tipo = 'CC'` no
receber (crédito) e `tipo = 'PC'` no pagar (pagamento) são excluídos.

### Campo `documento`

Para qualquer empresa de destino `>= 2`:

- **`receber`**: `documento = '00'`. O número original vai para `n_documento`
  quando esse campo está vazio; se `n_documento` já tem conteúdo próprio, ele é
  preservado e o original é registrado na `obs`.
- **`pagar`**: `documento = '00'`. Nada se perde — o número da nota do fornecedor
  já vive em `numero_nf`.

**Motivo, que deve ficar como comentário no step:** no LC o `documento` guarda o
id da venda (receber) ou da entrada (pagar) que originou o título. Como vendas e
entradas não são migradas, qualquer número herdado passa a apontar para uma venda
ou entrada real de outra empresa. Medido no caso validado: 164 de 164 títulos a
receber e 77 de 125 a pagar apontavam para registros da empresa 1.

### Referências que não atravessam

`id_usuario`, `id_cobrador`, `id_vendedor`, `id_operador`, `id_convenio`,
`id_planocontas` e `id_contamovimento` referenciam tabelas da filial que não são
migradas. São substituídos por valores padrão da matriz, configuráveis no step.

## Conferência e tratamento de erro

A conferência acontece em dois níveis. **Cada step valida o próprio resultado
antes de commitar**: se não bate, dá rollback, o job é marcado como falho e o
relatório mostra qual linha divergiu — os steps seguintes não rodam e não há dump
parcial. O `ConferenciaStep` (step 10) não repete essas checagens: ele consolida o
resultado de todas as filiais num relatório único para a tela e para o histórico
do job.

Checagens obrigatórias, todas com resultado esperado zero ou igualdade exata:

- **de-para completo**: nenhum registro da filial sem destino
- **estoque**: origem, `ajusteestoque`, `estoque` e `estoquesaldo` com a mesma
  contagem e o mesmo total; nenhum produto com divergência acima de 0,0001
- **estoque da matriz intacto**: contagem e total do local original inalterados
- **financeiro**: contagem e soma de `valor_original` iguais entre origem e destino
- **sem órfão**: todo título aponta para cliente ou fornecedor existente
- **empresa correta**: todo título inserido tem a `id_empresa` de destino
- **sem duplicata criada**: nenhum código de barras ou CPF passou a estar
  duplicado *por causa desta carga* — a checagem olha apenas as linhas com
  `mig_id_origem` preenchido, porque a matriz pode já ter duplicatas anteriores
- **documento**: nenhum título de empresa `>= 2` com `documento` que exista como
  venda ou entrada de outra empresa

## Testes

O caso validado em 2026-09-03 vira o fixture de regressão: dois dumps reduzidos,
com os resultados já conhecidos como esperado — 1.663 produtos por barras, 317 por
nome, 700 novos, 15 clientes novos, 67 reaproveitados, 28 fornecedores novos,
2.526 saldos, 164 títulos a receber, 125 a pagar.

Casos sintéticos para as armadilhas encontradas:

1. CPF zerado repetido nos dois lados → não pode casar
2. Nome de produto ambíguo (um nome da filial, vários na matriz) → desempate por `MIN(id)`
3. Nome repetido dentro da própria filial com saldo em ambos → estoque somado, um cadastro só
4. Empresa cadastrada e vazia na matriz → oferecida para reaproveitamento
5. Empresa cadastrada e com movimento → nunca oferecida
6. Local de estoque com número diferente do número da empresa → lido de `localestoque`
7. Três filiais em cadeia → a terceira reaproveita o produto criado pela primeira
8. Título com `documento` que existe como venda na matriz → sai com `'00'`

## Tela do portal

**Não existe rota nova.** O unificador entra no assistente de **Nova migração** que já
existe, cujo fluxo é `Sistema → Empresa → Arquivo → Tabelas → Revisão → Migração`.

Na etapa 1 (Sistema de origem), ao escolher **LC Sistemas** (`.sql` / `.zip`), o
assistente passa a oferecer o modo de operação. Hoje o card informa que esse sistema é
feito por script manual — "34 migrações já entregues manualmente" — e é exatamente esse
trabalho que o unificador automatiza.

Modos oferecidos ao escolher LC Sistemas:

| Modo | O que faz |
|---|---|
| Migração simples | comportamento atual |
| **Unificar empresas** | o que este spec descreve |
| Extração por CNPJ | outro recurso, fora do escopo deste spec |

Escolhido "Unificar empresas", as etapas seguintes do mesmo assistente se adaptam:

| Etapa do assistente | No modo unificar |
|---|---|
| 2 · Empresa | vira **Alocação**: a proposta de `id_empresa` e `id_localestoque` por filial, editável, com o estado de cada empresa encontrada |
| 3 · Arquivo | aceita **1 matriz + N filiais**, em campos distintos |
| 4 · Tabelas | escopo a unificar, mais o toggle da dedup por nome com a prévia (quantos casam só por nome + amostra dos pares) |
| 5 · Revisão | o mapa confirmado e os números da prévia, antes de executar |
| 6 · Migração | log ao vivo, relatório de conferência e download do `TabelasParaImportacao.sql` |

A ordem real das chamadas é `inspecionar` (ao subir os arquivos, na etapa 3) e
`executar` (na etapa 6). A etapa 2 só consegue mostrar a alocação depois da inspeção,
então no modo unificar ela é apresentada **após** o upload, e não antes.

## Decisões registradas

- **Um worker, não dois.** Um serviço novo no Render significaria outro container e
  outro free tier. O worker atual já roteia vários sistemas por um campo do
  multipart; o unificador entra nesse mesmo mecanismo.
- **SQL nos steps, não ETL registro a registro.** A origem aqui é homogênea — sempre
  um banco LC. O valor do trabalho de 2026-09-03 está no SQL conferido, e ele é
  preservado dentro dos steps em vez de reescrito.
- **O operador decide a alocação.** O sistema propõe e explica; não escolhe sozinho
  em qual empresa a filial vai cair.

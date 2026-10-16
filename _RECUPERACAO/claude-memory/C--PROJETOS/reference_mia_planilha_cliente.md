---
name: reference-mia-planilha-cliente
description: "MIA migracao de planilha de CLIENTE: razao_social existe na TABELA mas o importador Excel nao aceita, descarte silencioso de 100% dos registros, e dump destrutivo por falta de `tabelas`"
metadata:
  type: reference
---

Investigacao de 2026-08-26, job `febf8e16-459f-4335-814b-0fb46cd99a92`
(planilha de 19 clientes). Tres defeitos distintos, todos confirmados por log
e pelo `.sql` gerado.

## 1. Descarte silencioso: step diz OK com zero inserido

```
[3/5] Planilha lida: produtos=0 clientes=19 receber=0
[Step 1/3] ClienteStep - OK. inseridos=0 ignorados=19 erros=0
```

Leu 19, descartou 19, marcou **OK**. A MIA reportou sucesso ao usuario porque
para ela o step passou. O `.sql` final trazia `INSERT INTO cliente` com **2
linhas**, e as duas sao os padroes do LC (`CLIENTE FINAL` e `SAIDAS`) — nenhum
cliente real.

**Regra**: `erros=0` NAO significa sucesso. Sempre conferir `inseridos` contra
o total lido. `ignorados == lidos` e' falha total mascarada de OK.

## 2. `razao_social` existe na tabela, mas o importador Excel nao aceita

CORRIGIDO em 2026-08-27, conferido no schema: a tabela `cliente` de
`banco_novo.sql` TEM `razao_social` (assim como `fornecedor`, `empresa`,
`convenio`, `forcavendacliente`). O que nao aceita e' o IMPORTADOR EXCEL do
worker, cuja lista fechada tem 16 campos. Distincao que importa: num pacote
Java de migracao voce PODE gravar razao_social; via planilha, nao.

Campos validos do importador Excel (16, via `carregar_entidade_excel('cliente')`):

```
apelido, ativo, bairro, cep, cidade, codigo, complemento,
cpf_cnpj, email, estado, logradouro, nome, numero,
referencia, telefone, tipo
```

A planilha do cliente (aba `Listagemclientes`) tem as colunas
`CODIGO, RAZAO_SOCIAL, NOME, TELEFONE, CNPJ, EMAIL, CIDADE`.
Para a rota da PLANILHA, `razao_social` e' so' coluna de origem — mapeie para
`nome` (ou `apelido`). Para a rota do BANCO, o campo existe e pode ser usado.

Mapeamento correto:

| Coluna da planilha | Campo do LC |
|---|---|
| RAZAO_SOCIAL | `nome` |
| NOME (fantasia) | `apelido` |
| CNPJ | `cpf_cnpj` |
| CODIGO / TELEFONE / EMAIL / CIDADE | `codigo` / `telefone` / `email` / `cidade` |

## 3. Dump destrutivo: falta passar `tabelas` no caminho Excel

O `.sql` gerado traz `DROP TABLE IF EXISTS` + `CREATE TABLE` para **16
tabelas** (`produto`, `estoque`, `receber`, `pagar`, ...) mesmo numa migracao
so' de cliente. Importar apaga o que ja existe.

Causa no NOSSO codigo, nao no worker: `worker._enviar_em_chunks` aceita
`tabelas` e o proprio comentario diz *"Lista vazia/None = worker migra TUDO
(regra dele: `temSelecao()` falso)"*. O `enviar_banco` passa esse parametro;
**`enviar_planilha_excel` NAO passa**. Entao todo Excel roda sem selecao.

Nesse job so' rodaram 3 steps de cliente — mas por o payload so' ter
`clientes`, nao por haver selecao. `temSelecao()` era falso.

## Lacunas de codigo identificadas

- **A**: `iniciar_migracao_planilha` (agent/app/tools/planilha.py) valida se os
  NOMES das chaves existem (`chaves_de_mapeamento_invalidas`), mas nao valida
  se os campos ESSENCIAIS foram mapeados. Mapeamento sem `nome` passa e vira
  100% de descarte silencioso.
- **B**: `enviar_planilha_excel` (agent/app/tools/worker.py) nao repassa
  `tabelas`.

## RESOLVIDO e verificado com migracao real (job feb6c806)

Correcoes aplicadas no agente Python (nada de worker-java):

- `ESSENCIAIS_POR_ENTIDADE = {"cliente": "nome"}` em `planilha.py`: recusa
  mapeamento de cliente sem `nome`, com erro `campo_essencial_nao_mapeado`.
  So' `cliente` — `produto` tem `nome` E `descricao` e nao ha evidencia de que
  exija `nome`; nao inventar regra sem prova (chegou a quebrar 4 testes).
- `worker.tabelas_do_payload(payload)` deduz `["CLIENTE"]`/`["PRODUTO"]`... do
  que o payload traz; `planilha.py` passa isso explicitamente para
  `enviar_planilha_excel`. A deducao fica na camada que conhece a entidade,
  nao no transporte (senao o teste que mocka o worker nao cobre nada).
- Prompt da MIA: secao de mapeamento de cliente + "CONFERIR O RESULTADO ANTES
  DE DIZER QUE DEU CERTO" (olhar `inseridos` vs `ignorados`, nao so' `erros`).

**`tabelas` restringe o DUMP, confirmado.** Comparacao dos dois `.sql`:

| | antes | depois |
|---|---|---|
| tamanho | 1.723.161 bytes | 17.094 bytes |
| DROP TABLE / CREATE TABLE | 16 | **1** (so' `cliente`) |
| clientes reais no INSERT | 0 | **18** |

Log confirma: `[Config] Tabelas selecionadas=CLIENTE` e
`ClienteStep - OK. inseridos=18 ignorados=1 erros=0`.

O 1 ignorado e' o **CONSUMIDOR** (cliente de balcao) — comportamento correto,
ver [[feedback_consumidor_final]].

## Pegadinha da UF nessa planilha

A planilha nao tem coluna de UF, so' CIDADE — e as cidades sao mistas
(URUACU/GO na 1a linha, mas o grosso e' BELEM, ANANINDEUA, AURORA DO PARA,
MAE DO RIO, BARCARENA = **PA**, mais DUQUE DE CAXIAS e VARGEM GRANDE
PAULISTA). O `uf` passado vai injetado em TODOS os registros sem estado.
Nao deduzir UF pela primeira linha: perguntar ao usuario.

Ver [[reference_mia_chat_v2]] e [[feedback_consumidor_final]].

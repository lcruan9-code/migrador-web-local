# Excel em múltiplas partes (tabelas de apoio) — estado

- **Objetivo:** o importador de Excel passar a aceitar **cadastros auxiliares em planilha
  separada**, ligados por código: `CATEGORIAS.xlsx` ↔ produto, `CIDADES.xlsx` ↔ cliente.
- **Origem:** 4 planilhas do cliente, em `C:\Users\ruanl\Downloads\`.
- **Escopo:** importador Excel (portal). **Sem tocar no worker** — ver desenho.
- **Etapa atual:** pronto no `/assistente` — lib, interface e testes. Falta rodar com as planilhas reais na tela
- **Atualizado:** 2026-10-23

## Desenho (decidido antes de medir, confirmado no código)

A junção é feita **no portal**, ao montar o JSON — o worker não muda. Confirmei por quê:

| campo | como o worker já resolve | evidência |
|---|---|---|
| `categoria` | `ExcelCategoriaStep` cria a categoria pelo **nome** do registro e monta `mapaCategoriaExcel` | `step/ExcelCategoriaStep.java:18-22` |
| `cidade` + `estado` | `ExcelClienteStep` resolve **por nome**, com UF, via `ReferenceData`; sem casar vai o default do portal | `step/ExcelClienteStep.java:29-30` |

Então basta o portal **trocar o código pelo nome** antes de enviar. Ganhos:

- zero mudança em Java → zero risco para os 68 sistemas e para o importador atual;
- o operador **vê** o resultado da junção antes de enviar, e os órfãos aparecem na tela;
- serve às duas telas se morar em `portal/src/lib/planilha.ts` (lib compartilhada).

O que **não** serve: `juntarPlanilhas` (já existe) junta colunas de dois relatórios do
**mesmo** cadastro, lado a lado (caso DIGISAT). Aqui é *lookup* por código, outra coisa.

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| Resolver no portal, não no worker | o worker já consome nome, não código | os dois steps acima |
| Função nova na lib compartilhada | serve `/excel` e `/assistente` sem duplicar | `planilha.ts` já é compartilhada |
| Órfão não trava a importação | regra da casa: ajustar, não rejeitar | `CONTRATO_MIGRACAO.md` §5 |

## Números medidos nas planilhas do cliente

| planilha | linhas | ligação |
|---|---|---|
| PRODUTOS | 193 | coluna `CATEGORIA`, preenchida em 193/193, 15 códigos distintos |
| CATEGORIAS | 15 | `CODIGO` + `NOME` |
| CLIENTES | 6.923 | coluna `CIDADE`, preenchida em 6.923/6.923, 15 códigos distintos |
| CIDADES | 20 | `CODIGO` + `CIDADE` + `IBGE` (**sem UF**) |

**Os códigos fecham: 0 órfãos nos dois lados.** O código da cidade é interno (001…077), não
o IBGE — o IBGE vem em coluna separada, 7 dígitos, todos começando em 23 (CE).

Daí a decisão da UF: `CIDADES.xlsx` não tem coluna de UF, e **1.916 dos 6.923 clientes
(27,7%) estão com UF vazia**. A UF é derivada dos 2 primeiros dígitos do IBGE da cidade, e
só entra quando o cadastro não trouxe a dele. Sem isso, esses 1.916 cairiam na cidade
padrão da tela mesmo tendo cidade informada.

## Pendências e bloqueios

- **Falta a prova na tela:** subir as 4 planilhas de verdade no `/assistente` e conferir que
  produto sai com `POPULAR` e cliente com `FORTALEZA`/`CE`. Os testes cobrem a lógica, não o
  clique.
- A tela `/excel` **não foi tocada** — está descontinuada (decisão do operador em 23/10).
- **Três IBGEs suspeitos** na planilha do cliente, achados na conferência contra o
  `cidades.csv` do repositório (não contra a tabela oficial): `003 MARACANAU` traz
  2307700, que é de Maranguape (o `007` da mesma planilha) — pelo CSV, Maracanaú é
  2307650; `077 BARREIRAS` traz 2301950, que é Barreira/CE, enquanto Barreiras é da Bahia;
  `019 CANIDE` é grafia de Canindé, com o código certo. **Isso não quebra a UF** (todos dão
  23 = CE), mas o nome é o que casa no worker — vale conferir com o operador.
- Estoque negativo em PRODUTOS: não medido quantos. O `AjusteGeralStep` zera negativo no
  fim, para todos os sistemas — então não trava nada, mas vale saber o tamanho.

## Decisões do operador (23/10)

| pergunta | resposta | o que mudou |
|---|---|---|
| migrar o cliente `00028` "BALCAO BALCAO…"? | **migra** — foi cadastrado à mão, é cliente de verdade | **nada**: o filtro do `ExcelClienteStep` é por igualdade exata (`"CONSUMIDOR FINAL"`, `"CONSUMIDOR"`), e esse nome não bate. Já migrava |
| os preços de `CATEGORIAS` entram? | **não** — só o nome | `montarApoio` já lia só código+nome; virou comentário no código |
| e quando não tem nome / não resolve? | **vai para a PADRÃO** | órfão agora vira **campo vazio**, não o código cru. O `ExcelAjusteGeralStep` já põe `id_categoria = 1` quando fica nulo |

## PRÓXIMA AÇÃO EXATA

Subir as 4 planilhas no `/assistente` (blocos **Categorias (de-para)** e **Cidades
(de-para)**, os dois últimos) e conferir na prévia: produto com `POPULAR`, cliente com
`FORTALEZA` e UF `CE`. Se aparecer o aviso laranja de códigos sem correspondência, algo
está errado — na base medida são 0 órfãos.

## Último ponto seguro

Commit `b1ad83c` — lib, interface e testes.

# Excel em múltiplas partes (tabelas de apoio) — estado

- **Objetivo:** o importador de Excel passar a aceitar **cadastros auxiliares em planilha
  separada**, ligados por código: `CATEGORIAS.xlsx` ↔ produto, `CIDADES.xlsx` ↔ cliente.
- **Origem:** 4 planilhas do cliente, em `C:\Users\ruanl\Downloads\`.
- **Escopo:** importador Excel (portal). **Sem tocar no worker** — ver desenho.
- **Etapa atual:** medição delegada; desenho definido, aguardando os números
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

## Pendências e bloqueios

- Falta saber se os códigos **fecham** entre produto×categoria e cliente×cidade. Se houver
  muito órfão, o desenho continua, mas a tela precisa avisar bem.
- Falta decidir se `CIDADES.xlsx` traz IBGE. Se trouxer, dá para casar por IBGE em vez de
  nome — mais exato. O worker hoje só casa por nome no Excel; mudar isso **seria** mexer no
  Java, então fica como pergunta ao operador.

## PRÓXIMA AÇÃO EXATA

Ler o relatório da medição das 4 planilhas e, com os nomes reais das colunas, escrever a
função de junção em `portal/src/lib/planilha.ts` + o teste em
`portal/scripts/teste-planilha.mjs`.

## Último ponto seguro

Commit `1bf4f50`.

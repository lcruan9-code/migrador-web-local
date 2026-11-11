# CONECT PDV — contas a receber migrava só 7 títulos

**Tarefa:** o cliente SEBASTIAO ELETROMOVEIS (PARAIBANO/MA) recebeu a migração com **7 títulos**
a receber e relatou ter "mais de 100 em aberto". Corrigir e provar.

**Origem:** `DADOS.FDB`, 23 MB, **ODS 11 → Firebird 2.5.9**. Pacote
`br.com.lcsistemas.syspdv.conectpdv`. No portal é `conectpdv`, grupo firebird.

**Entregue e provado em 11/11/2026.**

## A causa

O `ConectPdvReceberStep` lia **só a tabela `CONTA`**, sem filtro nenhum. A `CONTA` tem
**exatamente 7 linhas** (R$ 1.148,32): é a venda a prazo avulsa. O crediário do CONECT PDV
está em **`PARCELAS`** — 1.236 linhas, 187 clientes — e o step nunca a leu.

Não houve perda no caminho: os 7 títulos eram tudo o que a tabela lida continha.

## A evidência que fechou o caso

O próprio CONECT PDV emite o "EXTRATO DE CONTAS A RECEBER POR CLIENTES". O cliente mandou
dois, dentro do .rar, e eles são a fonte de verdade:

| relatório | filtro | clientes | total |
|---|---|---|---|
| `receber.pdf` / `receber1..6.html` | TODAS AS CONTAS A PRAZO + PARCELAMENTOS | **190** | **R$ 227.083,03** |
| `receber em aberto.pdf` | A PRAZO + PARCELAMENTOS **VENCIDOS** | 131 | R$ 106.291,63 |

O segundo explica o "mais de 100" do cliente: são os **vencidos**, não o total em aberto.

A conta bate no centavo contra a base:

```
  SUM(PARCELAS.DIVIDA) onde DIVIDA > 0  =  225.934,71   (187 clientes)
+ SUM(CONTA.TOTALLINHA)                 =    1.148,32   (  7 clientes)
= 227.083,03                                            (190 clientes, 4 em comum)
```

Foi isso que decidiu usar `DIVIDA` e não `VALOR`: `VALOR` é a parcela cheia e soma
R$ 232.640,41. Quem definiu a regra foi o relatório que o sistema entrega ao lojista.

Confirmação cruzada independente: `CADASTROCLIENTE.VALORPARCELAMENTO` soma **225.782,39**,
que é exatamente `SUM(DIVIDA)` menos os R$ 152,32 do cliente sem cadastro.

## Números medidos na origem

| tabela | linhas | o que é |
|---|---|---|
| `PARCELAS` | 1.236 | o crediário em aberto (187 clientes) |
| `PARCELASQUITADAS` | 3.761 | parcela paga **muda de tabela** nesta origem |
| `PARCELASAPAGADAS` | 343 | apagadas |
| `PARCELASTEMP` | 12 | rascunho — fora do total do relatório |
| `CONTA` | 7 | venda a prazo avulsa |
| `CONTASQUITADAS` | 316 | idem, já pagas |
| `CADASTROCLIENTE` | 584 | chave `CODIGO` |

`CONTA.CODIGO` e `PARCELAS.CODCLIENTE` são o **código do cliente** (conferido: 7 de 7 e 186
de 187 casam com `CADASTROCLIENTE.CODIGO`).

## Decisões confirmadas (com evidência)

- **O título sai por `DIVIDA`**, não por `VALOR` — é o que o relatório do sistema soma.
- **Juros não se somam ao título**: `SUM(JUROS)` é 8.158,14 e já está dentro da `DIVIDA`;
  somar de novo cobraria duas vezes. Vai para a `obs`, junto com valor cheio e recebido.
- **`DIVIDA <= 0` não migra** (2 das 1.236 linhas) — contrato §5.
- **`CODCLIENTE` 0 fica de fora.** São 2 parcelas, R$ 152,32, e o código **não existe no
  CADASTROCLIENTE**. O relatório do sistema imprime como "000000" sem nome. Título no LC
  exige cliente, e inventar cadastro é pior do que o operador ver o número no log.
- **`valor_arec` e `valor_rec` passam a ser gravados como 0,000** em vez de ficarem nulos —
  é o que fazem 60 dos 69 steps de receber.

## Resultado real dos testes

Portão parcial (o completo roda antes de subir): build OK · **772 testes, 0 falhas**
(768 + 4 novos em `ConectPdvReceberRegrasTest`).

**Prova contra a base real (11/11/2026), 0 erros em 10 steps:**

| métrica | esperado | obtido |
|---|---|---|
| títulos | 1.239 | **1.239** |
| soma | R$ 226.930,71 | **R$ 226.930,71** |
| clientes distintos | 189 | **189** |
| ignorados | 4 | **4** |
| erros | 0 | **0** |

Linha do log: `1239 titulo(s): 1232 de PARCELAS (R$ 225782,39) + 7 de CONTA (R$ 1148,32);
4 ignorado(s)`.

Conferência cliente a cliente contra o relatório do lojista, todas exatas: sebastião
R$ 4.515,00 (10 títulos) · MARIA FRANCISCA R$ 1.391,82 (14) · ADRIANA TEREZA R$ 719,84 (4) ·
ALANA VITÓRIA R$ 2.668,93 (20).

Outros steps na mesma execução: Fornecedor 54 · Fabricante 52 · Produto 625 · Cliente 584 ·
GrupoTributacao 1. Todos com 0 erros.

## Arquivos criados/alterados

- `worker-java/src/.../conectpdv/step/ConectPdvReceberStep.java` — reescrito: lê PARCELAS e
  CONTA, grava `parcela`, `valor_rec` e `valor_arec`, e separa os contadores por origem.
- `worker-java/test/.../conectpdv/step/ConectPdvReceberRegrasTest.java` — novo, 4 testes.

## Pendências e bloqueios

- ~~**Outros 8 steps de receber não gravam `valor_arec`**~~ — **fechado em 11/11/2026.** Cmm,
  Cplus, Gfil, Moderniza, Prodo, Rm, Sga e Sw passaram a gravar o bloco zerado
  (`valor_rec`, `juros_rec`, `multa_rec`, `retencao_rec`, `valor_arec`, `valor_desconto` =
  0.000, `data_rec` NULL), igual aos outros 60. A medição mudou o tamanho do problema: na base
  LC em uso diário o `valor_arec` está preenchido em 0% dos títulos, então o NULL **não estava
  errado** — era falta de uniformidade, não defeito. Detalhe em `docs/MEMORIA_MIGRACAO.md`.
- **`DIVIDA` não decresce de forma monotônica** entre as parcelas de um mesmo cliente (há
  parcelas com saldo parcial em valores irregulares). A soma fecha com o relatório, mas a
  semântica linha a linha não foi validada com o setor.
- A migração anterior deste cliente já está no LC dele com os 7 títulos — **refazer**.

## PRÓXIMA AÇÃO EXATA

Rodar o portão completo, commitar, subir e **refazer a migração do SEBASTIAO ELETROMOVEIS**.
Conferir no LC: 1.239 títulos somando R$ 226.930,71.

## Último ponto seguro

Commit anterior a esta tarefa: `aa9a80e` (busca por nome exato + correções do HOS).

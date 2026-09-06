# Extração para novo CNPJ — design

> Terceira opção do LC Sistemas, ao lado de "Unificar empresas".
> Aprovado em 2026-09-06.

## O problema

O cliente vai começar noutro CNPJ e quer levar consigo o cadastro, o estoque e o
que ainda está em aberto no financeiro — sem arrastar venda, NF-e e histórico do
CNPJ antigo, que não pertencem à empresa nova.

Hoje isso é um script SQL rodado à mão, bloco a bloco, por quem conhece as
armadilhas. O guia de referência está em `docs/gabaritos/` junto com o da
unificação.

## O que entra e o que sai

**Entra:** um dump LC (`.sql`, `.zip` ou `.rar`), pelo mesmo upload em partes que
a unificação já usa.

**Sai:** um `.zip` com **18 tabelas** no padrão `MySQL Administrator dump 1.4` —
as 16 da unificação mais `usuario` e `funcao`:

```
produto, unidade, categoria, subcategoria, fabricante,
cst, ncm, cest, grupotributacao,
fornecedor, cliente,
ajusteestoque, estoquesaldo, estoque,
receber, pagar,
usuario, funcao
```

## Decisões

### Todas as empresas são preservadas

O banco novo mantém a estrutura multiempresa da origem. Isso separa esta
funcionalidade do guia original, que consolidava tudo na empresa 1 — e por isso
**a linha `delete ... where id_empresa = 2` do guia não é reproduzida**: ali ela
existia para descartar a segunda empresa; aqui apagaria dados de propósito.

### O CNPJ não é alterado pelo sistema

A troca fica com o suporte, direto no LC. A extração só sanea os dados. O nome da
funcionalidade descreve o caso de uso, não uma alteração que ela faça.

### Local de estoque = número da empresa

Empresa 1 → local 1, empresa 2 → local 2. O banco de saída é **normalizado**, e a
`localestoque` é ajustada para que o local N pertença à empresa N.

Isto difere da unificação de propósito. Lá o destino é um banco vivo, cuja
numeração precisa ser respeitada — na MDV a empresa 2 usava o local 3, e assumir
local = empresa gravaria estoque no lugar errado. Aqui o destino é um banco novo,
onde normalizar é o resultado desejado.

### `produto.estoque` é da empresa 1; as outras usam coluna de trabalho

`produto.estoque` é um número só por produto e representa a empresa 1 — é o que o
LC lê. Para cada empresa além da primeira, o step cria uma coluna temporária
(`estoque2`, `estoque3`…), preenche com o saldo daquela empresa, gera o trio de
estoque e **dropa a coluna antes de exportar**.

São andaime, como o `mig_id_origem` da unificação: não aparecem no arquivo
entregue.

## Steps

Em `unificador/extracao/step/`. Cada um em transação própria, com conferência
antes do commit; a primeira falha faz rollback e para tudo.

| # | Step | Regra |
|---|---|---|
| 1 | `PreparoStep` | Remove os triggers `AtualizaProdutoBuscaPreco` e `AdicionaProdutoBuscaPreco`; carimba `produto.obs` e `datahora_alteracao` com a data da extração |
| 2 | `EstoqueStep` | Por empresa: coluna temporária a partir do `estoquesaldo`, negativos zerados, reconstrói `ajusteestoque` → `estoque` → `estoquesaldo` em empresa N / local N; normaliza `localestoque`; dropa as temporárias |
| 3 | `ReceberStep` | Mantém só `status='CA'`, descarta `tipo='CC'`; `n_documento = documento` **antes** de `documento='00'`; `tipo='FD'`, cobrador/vendedor/operador zerados, `id_planocontas=29`, `id_contamovimento=1`, obs carimbada; renumera ids a partir de 1 |
| 4 | `PagarStep` | Mantém só `status='CA'`, descarta `tipo='PC'`; obs recebe Documento e NF-e **antes** de `documento='00'`; `tipo='FP'`, `id_planocontas=109`, `id_contamovimento=1`; renumera ids |
| 5 | `TributacaoStep` | Aplica o `grupotributacao` sobre o produto com os defaults do guia; PIS vazio → `'07'`, COFINS = PIS; `id_cst` 1 → 14; CFOP por CST (10 e 21 → 355, demais → 289) |
| 6 | `ConferenciaStep` | Relatório final e as travas abaixo |

**A ordem dentro dos steps 3 e 4 importa.** O `documento` original é copiado para
`n_documento` (receber) ou para a obs (pagar) antes de ser sobrescrito por `'00'`.
Inverter perde o número para sempre.

**Por que `documento = '00'`:** o campo guarda o id da venda ou da entrada, que
não vai no arquivo. Mantido, apontaria para registro inexistente.

## Conferências que travam

- Soma do `estoquesaldo` por empresa igual à da origem
- Nenhum título fora de `status='CA'`
- Nenhum `documento` diferente de `'00'`
- Nenhum produto apontando para `grupotributacao` inexistente
- Nenhum título órfão em receber ou pagar
- Nenhuma coluna de trabalho (`estoque2`…) sobrando no arquivo

## Fora do escopo

- **Troca de CNPJ** — decisão registrada acima.
- **`fidelidade`** — o guia a limpa, mas ela não vai no arquivo entregue. Sem
  tabela na saída, o tratamento não tem efeito.
- **`lote` / `lotedet`** — o guia as consulta, mas ficaram de fora da lista de
  entrega.

## Reuso

Aproveita, sem alterar: `GerenciadorMysqlDump` (container, restauração,
exportação no padrão LC), `Compactador`, o par de endpoints assíncronos
(`POST` responde na hora, `GET` acompanha) e o `DownloadHandler` com pasta de
entrega previsível.

O pacote é separado do unificador de propósito: os dois se parecem por fora, mas
a unificação junta dois bancos e a extração sanea um. Compartilhar o executor
faria cada mudança futura num arriscar o outro.

## Tela

Terceira opção do LC Sistemas, hoje `Unificar empresas` · `Extrair para novo CNPJ`
(a "Migração simples" saiu: trazer um banco LC para outro LC é sempre uma das
duas). Trilha: **Sistema · Empresa · Banco · Tabelas · Extração**, um banco só.
Passo único, como a unificação — upload, executa, entrega o `.zip`.

Enquanto não estiver implementado, escolher a opção falha com aviso explícito, em
vez de cair no fluxo da migração comum sem avisar.

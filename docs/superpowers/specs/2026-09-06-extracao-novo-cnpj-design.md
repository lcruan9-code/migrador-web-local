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

### Locais de estoque preservados

Ver "Estoque fica nos locais de origem", mais abaixo — esta decisão foi revista
durante a implementação e é a que vale.

### `produto.estoque` é da empresa 1

`produto.estoque` é um número só por produto, e o LC o lê como o estoque da
empresa 1. Recebe o saldo do **local 1 da empresa 1**, como no script manual.
Produto sem saldo ali fica zerado — a verdade por empresa e local vive em
`estoquesaldo`.

## Steps

Em `syspdv/extracao/step/`. Cada um em transação própria, com conferência
antes do commit; a primeira falha faz rollback e para tudo.

| # | Step | Regra |
|---|---|---|
| 1 | `PreparoStep` | Remove os triggers `AtualizaProdutoBuscaPreco` e `AdicionaProdutoBuscaPreco`; carimba `produto.obs` e `datahora_alteracao` com a data da extração |
| 2 | `EstoqueStep` | Congela o `estoquesaldo` (só positivo, só `tipo_produto = 'PRODUTO'`) e regrava `ajusteestoque` → `estoque` → `estoquesaldo` **preservando empresa e local de origem**; atualiza `produto.estoque` com o saldo da empresa 1 / local 1 |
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

- Contagem e soma do `estoquesaldo` iguais às do saldo de partida
- Nenhum saldo em empresa ou local diferente do que tinha na origem
- Nenhum título fora de `status='CA'`
- Nenhum `documento` diferente de `'00'`
- Nenhum produto apontando para `grupotributacao` inexistente
- Nenhum título órfão em receber ou pagar
- Nenhuma coluna de trabalho (`estoque2`…, `estoque_ajuste`) sobrando em `produto`

## Decisões tomadas durante a implementação

### Estoque fica nos locais de origem

Revisto em 2026-09-06, depois do primeiro teste: **não** há normalização
(empresa N → local N) nem soma entre locais. Se a empresa 1 tem os locais 1, 2 e 3,
ela continua com os três, e cada saldo fica onde estava.

A ideia de normalizar vinha do unificador, onde faz sentido porque a filial que
chega precisa de um destino. Aqui é o mesmo banco sendo saneado: mudar a lotação do
estoque inventaria uma reorganização que ninguém pediu, e quem confere o estoque por
loja veria divergência. Uma conferência reprova o step se qualquer saldo mudar de
empresa ou de local.

Como consequência, as colunas de trabalho `estoque2`/`estoque3` deixaram de existir —
não há mais o que agregar. `produto.estoque` continua espelhando empresa 1 / local 1.

### Nada é apagado por empresa

O banco sai com todas as empresas. A segunda empresa é criada depois, no LC de
destino, e passa a usar o `.sql` normalmente. Por isso `localestoque` não precisa ir
no arquivo.

### Título órfão é apagado

Receber ou pagar que aponte para cliente/fornecedor inexistente é **removido**,
contado e registrado na amostra de erro.

É exceção deliberada à regra §3.5 da `MEMORIA_MIGRACAO` ("registro que não casa FK vai
para o padrão, não some"). Ali a regra protege cadastro; aqui é financeiro, e apontar
um título para o cliente ou fornecedor padrão criaria cobrança ou dívida no nome de
quem não deve. O LC também recusaria a linha na importação.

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

Implementada e validada com um dump real de cliente em 2026-09-06.

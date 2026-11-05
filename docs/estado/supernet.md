# SUPERNET — estado

- **Objetivo:** mapear o SUPERNET no worker, conferindo o script do setor
  (`0 - SCRIPT BANCO.txt`), e publicar.
- **Origem:** PostgreSQL **9.1.24**, banco `supernet`, schema `public`. 1.125 tabelas em
  **dois prefixos**: `supernet_` (627) e `deposito_` (486) — duas empresas no mesmo banco.
  Só o `supernet_` tem cadastro.
- **Escopo confirmado:** produto, cliente, fornecedor, **receber**. Não há contas a pagar.
- **Etapa atual:** publicado
- **Atualizado:** 2026-11-05

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| ler o prefixo `supernet_`, não `deposito_` | só ele tem cadastro | `deposito_produtos/clientes/fornec` não existem; `supernet_produtos` 6.314 |
| tanto faz qual dos dois backups do RAR | mesmo conteúdo | TOC idêntico menos `*_baseupdate`; restaurei os dois: produtos 6.314 / clientes 283 / faturas 28.605 nos **dois** |
| filtrar `sr_deleted = ''` em **todo** cadastro | é o apagado lógico da origem; o script do setor só usa no financeiro | 45 produtos e 3 clientes com `'T'` |
| tributação pelo **regime do portal**, fixa | a origem não guarda CST/CSOSN/CFOP | `cstpis`/`nat_pis`/`origemmercadoria` vazios em 5.350 e NULL em 964 = 100%; não existem colunas `cst`/`csosn`/`cfop`. O script do setor resolve com `15, 289` / `-- 1, 289` escolhido à mão |
| resolver o CST por **código** ('102' / '00'), não pelo id 15/1 do script | id depende da versão do banco do LC | `SupernetTributacaoTest` |
| `codfisc` fica de fora | '06' em 5.466, '00' em 25, '' em 823 — não é CST nem CSOSN e não acompanha NCM nem preço | distribuição medida |
| receber: saldo = valor − (vlpago+parcial+devoluc+desconto), **> 0,01** | é a única combinação que reproduz o relatório do operador | ver "o centavo" abaixo |
| título → cliente por `clientes.codigo` | casamento medido | `codigo` 28.605/28.605; `sr_recno` **0**/28.605 |
| estoque de `produtos.saldo`, não de `saldofil` | as duas discordam e o script usa produtos | saldo −565.075,28 (6.314 linhas) × saldofil −540.214,32 (5.999) |
| siglas de unidade **não** são normalizadas | corrigir "UMD" para "UND" seria inventar dado | 24 siglas; UND 6.115, UMD 75, UM 38, UN 23, UNT 18, KG 17… |
| excluir os 2 clientes com `consumidor='S'` | são contas de balcão/casa | `000000` "XXX" e `000060` " ANTONIO PATRAO": **sem CPF, sem telefone, sem endereço**, únicos 2 de 280 com a marca, e **nenhum título em aberto** |
| não criar step de subcategoria | o próprio script do setor declara e nunca popula; `supernet_subgrupo` vazia | linhas 20-26 do script |

### O centavo (a decisão mais delicada)

O relatório que o operador tirou no mesmo dia do backup (`RelFatAb-20261105_103726.xlsx`)
fecha em **533 títulos / R$ 36.463,88**. A fórmula com `saldo > 0` dá **535 / R$ 36.463,90**.
A diferença são dois títulos de **R$ 0,01**, de causas diferentes:

- `sr_recno=11338`, cliente 000046: o título **inteiro** vale 0,01;
- `sr_recno=11728`, cliente 000094: valor 36,50 com 36,49 de baixa parcial — resíduo.

Corte adotado: **maior que um centavo**. É o que o sistema antigo mostra ao lojista.

Outras combinações testadas: `vlpago < valor` → 4.257 títulos (ignora parcial/devolução/
desconto); `dtpago IS NULL` → 535 (coincide aqui, mas é data de baixa, não saldo).

## Números medidos na origem × destino

| entidade | origem | destino | bate |
|---|---|---|---|
| produtos | 6.314 (−45 apagados) = 6.269 | 6.269 | ✅ |
| clientes | 283 (−3 apagados, −2 balcão) = 278 | 278 | ✅ |
| fornecedores | 2 | 2 | ✅ |
| **receber** | **533 / R$ 36.463,88** | **533 / R$ 36.463,88** | ✅ |
| estoque negativo | 5.907 produtos | 0 (zerado pelo `AjusteGeralStep`) | ✅ esperado |
| produtos com NCM real | 1.645 | 1.645 (o resto cai no NCM 1 do LC, padrão) | ✅ |
| produtos com CEST real | 141 | 141 | ✅ |
| NCM distintos | — | 201 | — |
| CEST distintos | — | 50 | — |
| unidades novas | 24 siglas (4 já existiam) | 20 | ✅ |
| categoria / fabricante | 0 (origem vazia) | 0 | ✅ esperado |
| grupos de tributação | — | 270 (`GrupoTributacaoStep`, compartilhado) | — |
| receber órfão | — | **0** | ✅ |

Os 3 primeiros títulos do destino conferem linha a linha com o Excel do operador:
`079866 / 17,98`, `001433 / 4,68`, `001440 / 78,80`.

## Arquivos criados/alterados

- `worker-java/src/br/com/lcsistemas/syspdv/supernet/` — `MigracaoSupernet` + 13 arquivos em
  `step/` (SnUtil, SupernetTributacao, CstCfop, Unidade, Categoria, Ncm, Cest, Fabricante,
  CidadeResolver, Fornecedor, Produto, Cliente, Financeiro, Receber).
- `worker-java/test/.../supernet/step/SupernetRegrasTest.java` (10 testes) e
  `SupernetTributacaoTest.java` (6 testes).
- `config/RegistroSistemas.java`, `adaptador/FabricaMigracao.java`.
- `portal/src/lib/catalogoSistemas.ts` (+ `SISTEMAS_POSTGRES`),
  `portal/src/lib/sistemasCatalogados.ts` (linha removida — deixou de ser "incompleto").
- `docs/CATALOGO_STEPS.md`, `docs/MEMORIA_MIGRACAO.md`, este arquivo.

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | SUCESSO | 05/11/2026 |
| `run-tests.bat` | **688 testes, 0 falhas**; `SupernetRegrasTest` e `SupernetTributacaoTest` [OK] | 05/11/2026 |
| `validar_colunas.ps1` | **48 linhas** (a linha de base), **0** menções a supernet | 05/11/2026 |
| `npx tsc --noEmit` | OK | 05/11/2026 |
| `npx next build` | OK | 05/11/2026 |
| `teste-sistemas-registrados.mjs` | OK — 104 sistemas na tela, 46 exigem registro | 05/11/2026 |
| `teste-planilha.mjs` / `teste-velo-grade.mjs` | OK | 05/11/2026 |
| **prova contra a base real** (Postgres 9.1 → H2 modo MySQL) | tabela acima; **0 erros em todos os steps** | 05/11/2026 |
| prova real no regime **NORMAL** | `id_cst=1` (CST '00'), cfop 289, mesmos 533 títulos | 05/11/2026 |
| prova real no regime **SIMPLES** | `id_cst=15` (CSOSN '102'), cfop 289 | 05/11/2026 |

## Pendências e bloqueios

- **As 24 siglas de unidade** vão como estão. Se o operador confirmar que UMD/UUN/UBD/UNN são
  erro de digitação de UND, dá para normalizar — mas é decisão dele, não adivinhação nossa.
- **PAGAR na tela não faz nada** neste sistema (não há step). O log avisa.
- Os 2 clientes de balcão excluídos: se o operador quiser " ANTONIO PATRAO", recadastra no LC.
  Não mexe em um centavo do contas a receber.
- `supernet_saldofil` ficou sem uso; a diferença de R$ 24.860,96 para `produtos.saldo` não foi
  reconciliada (ambas negativas, loja sem controle de estoque).

## PRÓXIMA AÇÃO EXATA

Nenhuma. Sistema publicado. Na primeira migração real, conferir produto/cliente/receber com
o operador — o relatório de faturas em aberto do sistema antigo é o gabarito do financeiro.

## Último ponto seguro

Commit do mapeamento do SUPERNET (ver `git log`).

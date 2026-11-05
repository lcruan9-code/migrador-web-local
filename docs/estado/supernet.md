# SUPERNET — estado

- **Objetivo:** mapear o SUPERNET no worker, conferindo o script do setor
  (`0 - SCRIPT BANCO.txt`), e publicar.
- **Origem:** PostgreSQL **9.1.24**, banco `supernet`, schema `public`. 1.125 tabelas em
  **dois prefixos**: `supernet_` (627) e `deposito_` (486) — duas empresas no mesmo banco.
  Só o `supernet_` tem cadastro.
- **Escopo confirmado:** produto, cliente, fornecedor, **receber**. Não há contas a pagar.
- **Etapa atual:** publicado; 1ª migração real falhou na subida do Docker e foi corrigida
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

## A falha da 1ª migração real (05/11, mesmo dia da publicação)

O operador subiu o backup pelo portal e a migração morreu antes de ler uma linha:

```
[Postgres] Versão do backup: 9.1.14 → imagem postgres:9.1
[Postgres] Subindo container migrador-pg-4f97df1b988dc (porta 53545)...
    Status: Downloaded newer image for postgres:9.1
[Postgres] ❌ Servidor não ficou pronto a tempo.
```

**Causa:** `esperarPronto()` sondava com `docker exec … pg_isready`, e o **`pg_isready` só
existe a partir do PostgreSQL 9.3**. O javadoc do `GerenciadorPostgres` até dizia "cobre todas
as versões (9.3 → 17)" — o SUPERNET é o primeiro cliente em 9.1 do catálogo. Medido no
container:

```
$ docker exec c pg_isready -U postgres
Error: pg_wrapper: pg_isready was not found in /usr/lib/postgresql/9.1/bin   (exit 1)
$ docker exec c psql -U postgres -c "SELECT 1"                               (exit 0)
```

O servidor estava de pé em **12 s**; o worker gastou os 120 s do timeout perguntando por um
binário ausente.

**Por que o portão não pegou:** a prova contra a base real foi feita com o Postgres subido à
mão e os steps chamados direto (`SupernetE2E`), **pulando o `GerenciadorPostgres`** — que é o
caminho de produção para toda origem Postgres. Provar os steps não prova a subida.

**Correção:** a sonda virou uma **conexão JDBC de verdade na porta do host** — a mesma que a
engine abre logo depois. Funciona em qualquer versão, e é mais fiel: durante o `initdb` a
imagem oficial sobe um servidor temporário que escuta só no socket unix, então uma sonda de
dentro do container diria "pronto" cedo demais. Também passou a abortar na hora se o container
morreu, e a despejar `docker logs --tail 20` quando a espera estoura — a falha não some mais
em silêncio.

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
| **subida pelo caminho de produção** (`GerenciadorPostgres.prepararInstancia`, backup de 152 MB do cliente) | `true` em **67 s**; restore concluído; 6.269 produtos, 533 títulos / R$ 36.463,88 lidos por JDBC | 05/11/2026 |
| sonda nova contra 9.1 / 9.5 / 17 reais | PRONTO em 401 / 400 / 502 ms; porta fechada devolve erro em 317 ms | 05/11/2026 |
| `run-tests.bat` depois da correção | **691 testes, 0 falhas**; `GerenciadorPostgresTest` [OK] | 05/11/2026 |

## Pendências e bloqueios

- **As 24 siglas de unidade** vão como estão. Se o operador confirmar que UMD/UUN/UBD/UNN são
  erro de digitação de UND, dá para normalizar — mas é decisão dele, não adivinhação nossa.
- **PAGAR na tela não faz nada** neste sistema (não há step). O log avisa.
- Os 2 clientes de balcão excluídos: se o operador quiser " ANTONIO PATRAO", recadastra no LC.
  Não mexe em um centavo do contas a receber.
- `supernet_saldofil` ficou sem uso; a diferença de R$ 24.860,96 para `produtos.saldo` não foi
  reconciliada (ambas negativas, loja sem controle de estoque).

## PRÓXIMA AÇÃO EXATA

Nenhuma no código. Pedir ao operador que **repita a migração** que falhou (job 25b616b1) e
conferir produto/cliente/receber com ele — o relatório de faturas em aberto do sistema antigo
é o gabarito do financeiro (533 / R$ 36.463,88).

## Último ponto seguro

Commit do mapeamento do SUPERNET (ver `git log`).

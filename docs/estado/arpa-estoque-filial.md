# ARPA — estoque das filiais (opção do portal) — estado

- **Objetivo:** num cliente ARPA com várias lojas, trazer o **estoque de cada filial** junto
  com o cadastro da matriz, sem cadastrar a empresa da filial. Opção na tela: *"Migrar
  estoques das filiais?"*.
- **Origem de referência:** `control_20261201_083721.backup` — **CEARA GAS** (DISTRIBUIDORA
  MOTA LTDA, Porto Seguro/BA), PostgreSQL **9.6.6**, banco `control`, 178 MB, 838 tabelas.
- **Etapa atual:** implementado, portão verde, **prova do mecanismo feita** (ressalva abaixo)
- **Atualizado:** 2026-12-01

## Decisões do operador (01/12/2026)

| decisão | o que vale |
|---|---|
| estoque negativo | **zerar**, como nos outros sistemas |
| ligar produto da filial ao da matriz | pelo **`produtos.codigo`** |
| empresa da filial | **não é cadastrada** — só `estoquesaldo` e `localestoque` |

## O que a base mostrou

**Cada loja do ARPA é um banco separado.** Não há tabela de empresas, nem coluna de filial no
estoque, nem schema por loja: `registro` tem 1 linha e `produtos.quantidade` é uma coluna só.
As colunas `filial`/`codfilial` que existem estão em `notas` e `transferencia`, não no
cadastro.

**O estoque desta base é quase todo negativo** — perfil de distribuidora de gás, em que o
vasilhame fica em comodato:

| | |
|---|---:|
| produtos | **16** |
| com saldo positivo | 5 (**369** unidades) |
| com saldo negativo | 5 (**−69.293**) |
| zerados | 6 |

Os maiores negativos são `GLP EM BOTIJAO P13` (−59.484) e `AGUA 20LTS` (−6.198). Com a regra
de zerar, **só 5 produtos levam estoque**. O operador foi informado antes de decidir.

## Como funciona

1. O operador marca **"Migrar estoques das filiais"** na tela (só aparece para os sistemas de
   `SISTEMAS_ESTOQUE_FILIAL`, hoje `arpa`, e só quando o grupo estoque está sendo migrado).
2. Manda **um .zip/.rar com uma pasta por loja**. O `AppWorker` acha os bancos irmãos na
   árvore de extração — o mesmo mecanismo criado para o iMendes — e põe os extras em
   `config.arquivosExtras`, do maior para o menor.
3. O **engine** restaura cada backup extra **no mesmo container** do principal
   (`GerenciadorPostgres.restaurarBancoAdicional`), com um banco por loja, e guarda os nomes em
   `config.bancosFiliais`. Falha aqui **não derruba** a migração da matriz.
4. O **`ArpaEstoqueFilialStep`** roda **depois do `AjusteGeralStep`**, casa o produto pelo
   código e grava `ajusteestoque`/`estoque`/`estoquesaldo` com o `id_empresa` da filial e um
   `localestoque` próprio, batizado com o nome da pasta.

**A ordem é a parte frágil:** o `AjusteGeralStep` compartilhado apaga a `estoquesaldo` inteira
e a reescreve com `id_empresa = 1` fixo. Se o step da filial viesse antes, o ajuste apagaria o
que ele gravou — foi o que aconteceu no iMendes quando a ordem estava invertida.

## Prova (01/12/2026)

PostgreSQL 9.6 em container → H2 em modo MySQL, regime SIMPLES, 0 erros.

| medida | resultado |
|---|---|
| **empresas cadastradas** | **só a 1** — a filial não foi criada ✅ |
| locais de estoque | 1 (LOJA, empresa 1) e 2 (**LOJA 2**, empresa 2) ✅ |
| `estoquesaldo` | 5 (empresa 1) + 5 (empresa 2), **2 locais distintos** ✅ |
| `ajusteestoque` | 10, sendo 5 da filial ✅ |
| estoque negativo no destino | **0** ✅ |
| soma do estoque | 369 na matriz (= os 5 positivos da origem) ✅ |
| cadastro da matriz | 16 produtos, 39 clientes, 96 fornecedores ✅ |

**RESSALVA IMPORTANTE:** o cliente mandou **um banco só** (a matriz). A "filial" da prova é uma
**cópia do próprio banco da matriz**, restaurada num segundo banco. Isso prova o **mecanismo**
ponta a ponta — restaurar o segundo banco, casar por código, gravar com `id_empresa = 2` e
local próprio —, **não** os dados de uma segunda loja real. Quando chegar o backup de uma
filial de verdade, rodar de novo e conferir os números dela.

## Portão

build ✅ · 982 testes, 0 falhas (8 novos) ✅ · `validar_colunas.ps1` na baseline de 39, `arpa`
zero vezes ✅ · `tsc --noEmit` ✅ · `next build` ✅ · os três testes de contrato ✅

## Limitações registradas

- **Produto que só existe na filial não entra.** O step conta e loga; criar o cadastro ali
  contrariaria o pedido, que é trazer só estoque.
- **A empresa da filial não existe no destino**, de propósito: o `estoquesaldo` aponta para
  `id_empresa = 2` e quem montar o LC é que a cadastra.
- Vale **só para o ARPA** por ora (`SISTEMAS_ESTOQUE_FILIAL`). O mecanismo é genérico; outro
  sistema PostgreSQL de um banco por loja entra no conjunto e num `if` do seu adapter.
- Se o operador marcar a opção e mandar **um banco só**, a migração segue normal e o step
  **avisa no log** que nenhum estoque de filial veio.

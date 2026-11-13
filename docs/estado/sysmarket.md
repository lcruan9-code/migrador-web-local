# SYSMARKET — estado

- **Objetivo:** implementar o sistema `sysmarket` no worker. Hoje está no catálogo do portal
  como **"incompleto"** (a guarda impede migrar), com **6 migrações** já feitas à mão pelo
  script do setor.
- **Origem:** `.rar` de 145 MB com **`SYSMARKET_Data.MDF` (2,09 GB)** + `SYSMARKET_Log.LDF`
  (5 MB). SQL Server por **attach de MDF**, não restore de `.bak`. O attach recria o log — o
  `.LDF` não se anexa junto (ver `reference_mssql_imagem`).
- **Escopo pelo script:** produto, categoria, cliente. **Fornecedor e CEST o script declara e
  não preenche.** Sem financeiro.
- **Etapa atual:** **BLOQUEADO** — o `.MDF` é de SQL Server 2000 e não abre em container nenhum. Implementação não começou e não pode começar sem dado.
- **Atualizado:** 13/11/2026

## O que o script do setor diz (lido antes de medir)

Mapeamento do produto → `lc_sistemas.produto`:

| origem | destino | observação |
|---|---|---|
| `codigo` | `codigo` | |
| `descricao` | `nome` | filtra `length(trim(descricao)) >= 1` |
| `impressao` | `descricao` | |
| `codigobarra` | `codigo_barras` | **só se tiver ≤ 14 caracteres** |
| `codigobarra` | `referencia` | **quando tem > 14** — senão vai `referencia` |
| `valor_compra` | `preco_compra` **e** `preco_custo` | a mesma coluna nos dois |
| `valor_venda` | `preco_venda` | |
| `valor_venda_prazo` | `preco_venda2` | |
| `valor_venda_atacado` | `preco_venda3` | |
| `estoque` / `estoqueminimo` | `estoque` / `estoque_minimo` | |
| `localizacao` | `local` | |
| `origem` | `origem_produto` | |
| `aliquota_icms/pis/cofins/ipi` | `trib_*aliqsaida` | |
| `codigo_ipi` | `trib_ipisaida` | **só se tiver exatamente 2 caracteres**, senão NULL |
| `ultimoreajuste` | `datahora_cadastro` | `date(ultimoreajuste)` + hora de agora |

Categoria: liga por `produto.categoria = categoria.codigo` e descarta
`'NOVOS PRODUTOS'`, `'GERAL'` e `'PADRAO'`. NCM: de `produto.ncmsh`, **só os de 8 dígitos**.

Cliente: o `endereco` é **texto de várias linhas** e o script o fatia com `substring_index`
por quebra de linha — linha 1 vira logradouro + número, linha 2 vira `bairro - cidade / uf`, e
o CEP sai do sufixo `'CEP: '`. IE só entra quando `length(cpf) = 18`, ou seja, quando é CNPJ.

## As três coisas do script que NÃO se copiam

1. **Tributação fixa em `tabela = 'A'` (NORMAL).** O script amarra o CST na tabela A sempre.
   O contrato, seção 5, manda ramificar pelo **regime que o portal envia**: `SIMPLES` → tabela
   B (CSOSN), `NORMAL` → tabela A (CST). Copiar o script entregaria CST de regime Normal a
   cliente do Simples.
2. **A regra de CFOP do script está presa num seed velho.** Ele faz
   `CASE id_cst WHEN 10 THEN 355 WHEN 22 THEN 355 ELSE 289` — ids, não códigos. No seed atual
   id 10 é CST `'61'` (monofásica de combustível) e **o id 9, que é o CST `'60'` (ICMS já
   cobrado por ST), fica de fora**. A convenção do worker ancora no **código tributário**
   (`'60'` / `'500'`), não no id — é a mesma armadilha registrada no motor white-label.
3. **Telefone na `obs`.** O script monta
   `concat('FONE: ',telefone,'\nCEL: ',celular,'\nFAX: ',fax,'\nCONTATO: ',contato,...)` e joga
   tudo na observação. O contrato manda **campos próprios** (`telefone`, `tel_comercial`,
   `fax`), com a `obs` só como complemento — ver `feedback_telefones_campos_proprios`.

E mais uma, menor: o script tem `update sysmarket.cliente set id_cidade = 1457, id_estado = 15
where id_cidade is null` — JOÃO PESSOA / PB **chumbado**. Isso é do cliente de referência
daquela migração, não regra do sistema: no worker, cidade e UF de fallback vêm do portal.

## O de-para de CST do script (a parte aproveitável)

`null` / `''` / `'0'` → `'00'` · `500` → `'60'` · `400` → `'41'` · `300` → `'40'` ·
qualquer outro → o próprio valor. Vale conferir contra a distribuição real medida na base
antes de fixar.

## BLOQUEIO: o .MDF é de SQL Server 2000

A medição **não aconteceu**. O attach falhou:

```
Msg 950, Level 20 — Database 'SYSMARKET' cannot be upgraded because its
non-release version (539) is not supported by this version of SQL Server.
```

**Confirmado no próprio arquivo**, não só pela reclamação do engine: a *boot page* (página 9)
traz **539** nos dois campos de versão (offsets 0x64 e 0x66), e o nome `SYSMARKET`. Os dois
iguais significam banco **criado** nessa versão e nunca atualizado.

**539 = SQL Server 2000** (nível de compatibilidade 80). O mapeamento número → produto não é
documentado pela Microsoft; é consolidado pela comunidade e bate com o erro do engine.

**Por que não há caminho dentro do worker:**

- a imagem `mssql/server:2022-latest` (e a 2025) só anexa banco de **2008 (655)** em diante;
- o **SQL Server para Linux só existe a partir de 2017** — não existe imagem de container de
  2000, 2005 ou 2008 para servir de degrau;
- a cadeia de upgrade 2000 → 2005/2008 → 2022 exigiria uma instância **Windows** no meio, que
  o worker não tem e não pode automatizar.

**O que pedir ao setor** (está no recado que o worker agora emite): um `.BAK` gerado por SQL
Server **2008 ou mais novo**, ou o dump que eles já usam para rodar o script à mão — o script é
MySQL (`sysmarket.produto`, `substring_index`), então em algum momento das **6 migrações
anteriores** eles converteram esses dados. Esse caminho é o mais barato: já existe.

## Números medidos na origem

Nenhum. Sem banco aberto não há contagem, e não se estima número de migração.

## Arquivos criados/alterados

O sistema não foi implementado — não há dado para mapear. O que saiu desta rodada foi o
conserto de um defeito que o caso expôs:

- `syspdv/mssql/DetectorMdf.java` — **novo**. Lê a versão de formato da boot page do `.MDF`
  **antes de subir container** e barra o que nenhuma imagem abre, com um recado que diz ao
  operador o que pedir ao setor.
- `syspdv/mssql/GerenciadorSqlServer.java` — chama o detector no caminho do MDF, e para de
  classificar "antigo demais" como "mais novo que a imagem".
- `test/.../mssql/DetectorMdfTest.java` — **novo**, 7 testes.

### O defeito que este caso expôs

O `isVersaoMaisNova` casava com o par `"upgrade"` + `"not supported"` — que é **exatamente o
texto do Msg 950 do banco velho demais**. O worker classificava "antigo demais" como "mais novo
que a imagem" e, para este arquivo, gastaria nesta ordem: um attach com rebuild de log, a cópia
do `.LDF` (5 MB aqui, GBs no caso geral), um segundo attach, e o **download da imagem 2025
(~1 GB)** — tudo para terminar no mesmo Msg 950 cru, que não diz ao operador o que fazer.

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| `build.bat` | OK | 13/11/2026 |
| `run-tests.bat` | **819 testes, 0 falhas** (+7) | 13/11/2026 |
| `validar_colunas.ps1` | 725 INSERTs, baseline de 39 | 13/11/2026 |
| **detector contra o MDF real de 2,09 GB** | **lê 539, nomeia "SQL Server 2000", barra** | 13/11/2026 |
| portal | não tocado nesta rodada | — |

## Pendências e bloqueios

- **O catálogo do portal diz que a cobertura inclui `receber`**, mas o script do setor não tem
  bloco nenhum de financeiro. Ou o catálogo está otimista, ou existe um segundo script. Está
  na medição da base: se houver tabela de contas com dados, é escopo; se não houver, o
  catálogo é que se corrige.
- `fornecedor` e `cest`: o script cria a coluna de ligação no produto e **nunca a preenche**.
  Se a base tiver os dados, são duas entidades que o script perdia e a migração nova pode
  entregar.

## PRÓXIMA AÇÃO EXATA

**Pedir ao setor a base convertida** — `.BAK` de SQL Server 2008+ ou o dump MySQL que eles usam
para rodar o script. Com ela em mãos: medir (as perguntas já estão escritas acima, inclusive os
8 exemplos crus do `cliente.endereco`) e então criar o pacote `syspdv/sysmarket/`.

Não implementar antes disso: sem a base não há como mapear coluna nem provar contagem, e o
script do setor sozinho não serve de fonte — ele tem três regras que não se copiam.

## Último ponto seguro

Commit `acdcb02` (entrada única do Clipp — outra tarefa). Nada desta tarefa foi commitado.

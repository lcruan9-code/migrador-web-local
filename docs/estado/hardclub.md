# HARDCLUB AUTOMAÇÃO — estado

- **Objetivo:** sistema novo no worker (chave `hardclub`): produto, cliente, fornecedor,
  contas a receber e contas a pagar.
- **Origem:** dump mysqldump 5.5 do banco `cumbica` (11 tabelas, 53 MB:
  `Downloads/backupJKTCUMBICA/backupJKTCUMBICA.sql`), **sem** CREATE DATABASE/USE. O cliente
  também mandou a pasta crua do MySQL (`cumbica.rar`, .frm/.MYD/.MYI) — o worker **não** lê
  pasta MyISAM; o caminho suportado é o dump.
- **Insumos do setor:** `Migracao_Hardclub_para_LC.pdf` (mapa da DSI System) e o gabarito
  `TabelasParaImportação.sql` (07/12/2026).
- **Etapa atual:** pronto — portão verde e prova contra a base real feita. Commit local.
  Push NÃO feito (push em `main` publica o worker em produção; o portal precisa do
  `Publicar-Producao.ps1`).
- **Atualizado:** 2026-12-14

## O gabarito do setor NÃO é desta base

Nenhum dos 583 nomes de produto do gabarito existe no `cadprod` (o gabarito tem ARROZ,
MARGARINA, TUBO PVC — mercearia/material; a origem é farmácia); 0 de 44 nomes de cliente casam
com `funcconv`/`empconv`; o receber do gabarito (122 títulos, R$ 26.961,61, emissão 2026) não
casa com nada da origem (aberto de 2024). **Confirmar com o setor de qual base ele saiu.** A
conferência foi feita contra a origem, não contra o gabarito.

## Decisões confirmadas (com evidência)

| decisão | por quê | evidência |
|---|---|---|
| ST = `TOTFISCAL` 'FF' **ou** CFOP 540x | decisão do Ruan 14/12. CSOSN é 102 em 19.496 e CST 000 em 17.401 (padrão de tela) | FF 17.122; CFOP 5405 3.930 → 17.405 produtos com ST |
| pagar: migrar os 1.873 em aberto | decisão do Ruan 14/12, mesmo com baixa parada | 0 baixas desde 03/12/2022; 1.676 títulos (R$ 8,09 mi) de 2023+; aviso no log |
| cliente = `funcconv`, chave (COD_EMPCONV, COD_FUNC) | COD_FUNC repete em 714 códigos, outra pessoa em 712 | par casa 49/49 com o fiado |
| `empconv` → convênio + `conveniocliente` | modelo do HOS: fiado é da empresa conveniada | 39 convênios, 4.188 vínculos (493 de empresa fora do empconv) |
| receber = `pdvconv` SITUACAO='A' agrupado por documento, soma do VLR_LIQUIDO | pdvconv é por item; VLR_RECEBIDO repete o total em cada linha | 144 títulos, R$ 7.386,72; 0 parciais |
| `receber.id_convenio` = convênio da empresa | o fiado é cobrado da empresa | 144/144 com convênio, 0 órfãos |
| categoria = `sgrupos` (subcategoria padrão) | COD_GRUPO não tem nome em nenhuma tabela | 48 categorias |
| DEL='S' entra com ativo=0 | 381 têm preço, 41 têm saldo | 380 inativos |
| códigos `! @ #` ficam fora | lançamentos do caixa (arredondamento/convênio só valor) | 3 ignorados |
| duplicata com VALOR 0 fica fora | não é dívida | 8 ignoradas; total bate centavo |

## Números: origem × destino (prova de 14/12/2026)

| entidade | origem | destino |
|---|---|---|
| produto | 19.870 (3 lançamentos de caixa) | 19.867 |
| fornecedor | 134 | 134 (+2 fixos) |
| convênio | 40 linhas, 39 códigos | 39 |
| cliente | 4.683 linhas, 4.681 pares | 4.681 (+2 fixos), 1.104 inativos |
| receber | 144 docs abertos, R$ 7.386,72 | 144, R$ 7.386,72 |
| pagar | 1.873 abertos (8 com valor 0), R$ 9.042.581,06 | 1.865, R$ 9.042.581,06 |
| tributação SIMPLES | — | 102/289: 2.462 · 500/355: 17.405 |
| tributação NORMAL | — | 00/289: 2.462 · 60/355: 17.405 |

## Defeito do núcleo achado na prova (corrigido)

O `SqlFileWriter` só exporta `LcSchema.TABLE_ORDER`: `convenio`/`conveniocliente` ficavam no
H2 e **não iam para o `.sql`** (também no HOS). Agora vão quando preenchidas
(`LcSchema.TABELAS_SE_PREENCHIDAS` + `exportaSePreenchida`). Não entraram na lista fixa porque
cada tabela do dump sai com DROP+CREATE e apagaria os convênios do cliente nos outros sistemas.

## Pendente fora do escopo

- `GrupoTributacaoStep` (compartilhado) loga `SQL INVALIDO` no `DROP TEMPORARY TABLE` (H2 não
  aceita). Só a limpeza da temporária falha; os grupos são gerados (1.054). Defeito antigo.

## Resultado real dos testes

| verificação | resultado | quando |
|---|---|---|
| build.bat | OK | 14/12 |
| run-tests.bat | 1.115 testes, 0 falhas (HardclubRegrasTest, LcSchemaConvenioTest) | 14/12 |
| validar_colunas.ps1 | OK, nenhum problema novo | 14/12 |
| GuardaCatalogoSmoke / XmlFileWriterSmoke | OK | 14/12 |
| portal tsc / next build / teste-sistemas-registrados / planilha / velo / busca | OK | 14/12 |
| prova base real, SIMPLES e NORMAL (worker 8099, dump carregado em MySQL 5.5) | 14/14 steps OK, números acima, 0 FK órfã | 14/12 |

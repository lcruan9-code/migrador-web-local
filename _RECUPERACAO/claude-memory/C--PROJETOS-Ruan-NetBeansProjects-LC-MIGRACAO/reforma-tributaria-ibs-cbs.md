---
name: reforma-tributaria-ibs-cbs
description: Como o IBS/CBS (reforma tributária) é modelado via grupotributacaocclasstrib e o que a migração precisa remapear
metadata: 
  node_type: memory
  type: project
  originSessionId: ac6c875a-06c1-4d48-9525-6744fab631b9
  modified: 2026-07-29T17:29:52.868Z
---

A reforma tributária (IBS/CBS) é armazenada na tabela-ponte **`grupotributacaocclasstrib`** (1 linha por grupotributacao + código cclasstrib). É ela que carrega as alíquotas de IBS/CBS de cada grupo. Quando um grupo de tributação tem reforma, existe linha aqui com `clas.id_grupotributacao = grupotributacao.id` e `ativo='1'`.

**Como o projeto LC_TRIBUTACAO monta** (referência, NÃO alterar — `ProdutoDao.recriarIbsCbs()`): `DELETE` total + `INSERT ... SELECT FROM produto p JOIN tributacaotemp t ON t.id_produto=p.id LEFT JOIN cclasstrib c ON t.cclasstrib=c.cclasstrib LEFT JOIN cclasstribanexo ca ON ca.id_cclasstrib=c.id AND ca.ncm=t.ncm LEFT JOIN cclasstribcst ccst ON ccst.cst=c.cst WHERE LENGTH(t.cclasstrib)>1 AND c.id IS NOT NULL GROUP BY t.cclasstrib, p.id_grupotributacao`. Usa `id_naturezaoperacao = 7` (constante).

**FKs de `grupotributacaocclasstrib` e chaves naturais para remapear na migração:**
- `id_grupotributacao` → `_map_grupotributacao`
- `id_ncm` → `_map_ncm`
- `id_cclasstrib` → tabela `cclasstrib`, chave natural = coluna **`cclasstrib`** (varchar 7)
- `id_cclasstribcst` → tabela `cclasstribcst`, chave natural = coluna **`cst`** (varchar 3)
- `id_cclasstribanexo` → tabela `cclasstribanexo`, chave natural = (**`id_cclasstrib`**, **`ncm`**) — depende do id_cclasstrib já remapeado
- `id_naturezaoperacao` = 7 (manter; naturezaoperacao é padrão, fora do escopo)

`cclasstrib`, `cclasstribcst`, `cclasstribanexo` são tabelas de **referência oficiais** (RTC), já populadas no banco destino (BANCONOVO) — provavelmente não precisam INSERT, só mapear por chave natural; avisar se algum código de origem não existir no destino. Implicação para o motor: ver [[migracao-merge-script-builder]] — migrar `grupotributacaocclasstrib` após o dedup de grupotributacao, só para grupos novos no destino, remapeando todas as FKs acima.

**Dependência no dump de origem:** a única tabela nova que precisa entrar no export para a reforma migrar é **`grupotributacaocclasstrib`** (já que `grupotributacao` e `ncm` já vêm para a migração de produtos, e cclasstrib/cclasstribcst/cclasstribanexo são lidas do destino). Status (2026-06-29): o dump `C:\1-TABELAS\TabelasParaImportação.sql` JÁ inclui `grupotributacaocclasstrib` (79 linhas, coluna `cclasstrib` populada, ex.: '000001'/'200003'). Confirmado que casa com o que o motor espera; reforma migra automático, sem mudança de código. As tabelas de referência (cclasstrib/cclasstribcst/cclasstribanexo) corretamente NÃO vêm no dump. Obs.: campos *_amparolegal vêm com mojibake (UTF-8 lido como ISO-8859-1 pelo StagingLoader) — não afeta o casamento (chaves são ASCII), só o texto descritivo.

VALIDADO em 2026-06-30 (MySQL 5.5 local, root/123456): migração ponta-a-ponta com origem=lc_relatorio (87 grupos/79 reforma) para destino limpo isolado → 66 linhas de reforma copiadas, integridade 100% (0 FK órfã, 0 código divergente), 264 produtos ligados a grupo com reforma, staging removido. Harness de teste: scratchpad/RunMigracaoTeste.java (instancia MigrationEngine real). Obs.: `bancodestino.sql` é na verdade um dump do lc_relatorio (tem `USE lc_relatorio` interno) — usar com cuidado.

ACHADO (pré-existente, não corrigido): a migração NÃO é atômica no MySQL — os vários CREATE/ALTER/DROP TABLE (tabelas _map_, reset de AUTO_INCREMENT) causam commit implícito, então uma migração interrompida deixa o destino parcialmente gravado mesmo com autoCommit=false. Risco de consistência em banco de cliente.

VALIDADO tb contra o banco padrão NOVO do sistema (2026-07-02, `BANCONOVO setup.SQL`, 235 tabelas, cria via `CREATE DATABASE lc_sistemas` interno): cclasstrib=155, cest id1='0000000', naturezaoperacao id7 presente. Origem legada migra limpa (reforma pulada, id_cest=0 normalizado p/ '0000000'); origem com reforma migra 100% íntegro. Motor atende versão atual E nova sem mudança de código. Pendência opcional: normalizar id_cest=0 também em grupotributacao (7 casos no soares).

**Banco padrão v321** (`BANCO NOVO v321.SQL`, 2026-07-29) validado: 235 tabelas, alinhamento 100% com o motor (12 chaves naturais, 22 FKs, 22 colunas da reforma, 5 chaves RTC). Único diff vs setup anterior: `produto.rms_med` varchar(17)→(20). Nenhuma mudança de código foi necessária.

**Bug corrigido (chave natural NULL):** os joins de dedup usavam `=`; com valor NULL na origem o registro era inserido mas NÃO entrava no `_map_`, e a FK do filho mantinha o id antigo → apontava para **outro registro** no destino (tributação errada silenciosa). Corrigido para o comparador NULL-safe do MySQL `<=>` nas 8 chaves + fallback por nome de fornecedor/cliente. Efeito medido (origem lc_relatorio, 21 grupos sem nome): grupos mapeados 66→87, reforma 67→79, produtos com grupo trocado 47→0. As 16 extrações reais de C:\1-TABELAS **não têm chave natural NULL**, então `<=>` é idêntico a `=` nelas (correção defensiva, sem efeito colateral). Limitação conhecida: se a origem tiver vários registros distintos com a mesma chave nula, todos colapsam no `MIN(d.id)` e os demais ficam órfãos no destino.

Obs.: unidades duplicadas no destino (CX×6, PC×2) são do **banco padrão do ERP**, não da migração — o dedup mapeia para o menor id.

Projeto LC_TRIBUTACAO fica em `C:\PROJETOS\Ruan\NETBENAS - COWORK\LC_TRIBUTACAO` (somente leitura).

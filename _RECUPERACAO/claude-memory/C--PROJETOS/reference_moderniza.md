---
name: reference_moderniza
description: "Sistema MODERNIZA (Lojamix, SQL Server .bak, dbo): pacote isolado, entidade cli+forn, tributação flat 15/289 (origem sem CST), fornecedor por código E por nome, cliente=todas entidades"
metadata:
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-08-13T11:29:23.059Z
---

**Sistema MODERNIZA / Lojamix** — origem **SQL Server** (.bak), schema `dbo`, adicionado via `/orquestrador-migracao` (ago/2026). Fonte da verdade do mapeamento: `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script\MODERNIZA OU HUB\2 - SCRIPT.txt`; comparação barata com o `.sql` feito à mão (`C:\1-TABELAS\TabelasParaImportação.sql`).

**Isolamento** (ver [[feedback_isolamento_sistemas]]): pacote próprio `worker-java/src/br/com/lcsistemas/syspdv/moderniza/` (+ `moderniza/step/`), espelhando estruturalmente o RM (SQL Server). Adapter `MigracaoModerniza`; case `"moderniza"` em `FabricaMigracao`. Registro: `RegistroSistemas` → `Origem("sqlserver","dbo","moderniza")`; portal `SISTEMAS` entry (label "Moderniza / Lojamix", `.BAK`, sigla MZ) + `SISTEMAS_SQLSERVER` Set + ícone `portal/public/logos/moderniza.png` (do moderloja_64.ico).

**Steps:** Fornecedor, Unidade, Fabricante, Categoria, Subcategoria, Ncm, Cest, Produto, Cliente, Receber, Pagar + cauda compartilhada (AjustePos/AjusteGeral/GrupoTributacao). CidadeResolver (IBGE `cidade.id_ibge` → lc `cidades.codigocidade`).

**Mapeamentos-chave (literais do .txt):**
- `entidade`: **fornecedor** = flag_fornecedor=1; **cliente** = TODAS as entidades com nome (fornecedor também vira cliente); `numero_cartao = id_entidade` é a chave do join com `documento_receber.id_entidade`. cpf/cnpj/ie/rg/fantasia via LEFT JOIN em pessoa_fisica/pessoa_juridica (worker faz JOIN na origem, NÃO ALTER — substitui as colunas temporárias do .txt por maps em memória).
- **Fornecedor tem 2 chaves de junção distintas**: produto junta por CÓDIGO (id_entidade_fornecedor) → mapa código→id; pagar junta por NOME calculado → mapa nome→id. Ambos preservados (é assim no .txt).
- Categoria e Subcategoria saem da MESMA `hierarquia_produto` (subcategoria com id_categoria=1 fixo).
- Estoque = `SUM(saldo_estoque.quantidade)` por produto (somado, não linha única do .txt).
- **GRADE por código de barras** (ajuste ago/2026, commit f738310): `produto_sinonimo` é 1‑para‑N por produto e a coluna `codigo_barras` empacota até 3 EAN‑13 concatenados em **janelas fixas de 13** (posições 1‑13/14‑26/27‑39 — SUBSTRING do cliente). Une os pedaços de TODAS as linhas do produto, mantém só os de **13 dígitos**, e **cada EAN‑13 distinto vira UM produto no LC** com o **MESMO `codigo` (=id_produto)**, mesmo nome/preços/tributação/**estoque igual em todos** (decisão do Ruan) — muda só o `codigo_barras`. Sem barcode válido → 1 produto com codigo_barras vazio. **Códigos com MENOS de 13 dígitos (EAN‑8/PLU, ex. cigarro id_produto 11609) SÃO mantidos** (fix 859523c): o `split13` espelha o SUBSTRING (slot 1‑13/14‑26/27‑39, mantém cada bloco numérico não‑vazio ≥1 dígito) — antes exigia 13 dígitos e códigos curtos sumiam. `referencia`=`referencia_interna_produto`. Split posicional no Java (`split13`), sobre o valor cru (NÃO remover separadores internos, senão funde 2 códigos curtos). Substituiu a lógica antiga de vírgula + 2º código como referência + correção de 13 dígitos. Telefone nos campos próprios (ver [[feedback_telefones_campos_proprios]]).
- Receber/Pagar: `documento_receber`/`documento_pagar` onde `data_quitacao IS NULL` (em aberto).

**Tributação (IMPORTANTE — exceção ao padrão):** `moderniza.produto` **NÃO tem coluna de CST/CSOSN** (diferente de RM/ESYSTEM). O .txt não seta id_cst/id_cfop no produto; conta com os defaults. O worker deixa id_cst/id_cfop NULL e o `AjusteGeralStep` compartilhado aplica **15/289** → um único grupotributacao (flat). Isso é FIEL ao .sql feito à mão — NÃO aplicar ramificação por regime aqui (não há dado de origem). Contraste com [[reference_tributacao_regime]]: a regra de regime só vale quando existe dado tributário na origem.

**⚠️ Schema real do .bak ≠ .txt/MySQL (fix 847a429):** os steps foram escritos a partir do schema MySQL convertido do Ruan (o `.txt`), mas o worker lê o **.bak SQL Server NATIVO do Lojamix**, cujas colunas diferem. Corrigido após introspecção do schema real (restaurar .bak num container + INFORMATION_SCHEMA.COLUMNS). Diferenças achadas: (1) **`fantasia` NÃO existe em `dbo.entidade`** → está em `pessoa_juridica.nome_fantasia` (Fornecedor/Cliente usam `pj.nome_fantasia`; Pagar ganhou LEFT JOIN pessoa_juridica). (2) **`id_hierarquia_produto` é VARCHAR hierárquico** ("1.102.1"), não int → chaves **String** em Categoria/Subcategoria/Produto (o `getInt` estourava e zerava a categoria). Verificado no .bak real: Fornecedor 74, Cliente 203, Receber 1475, **Pagar 0 (não há contas a pagar em aberto nessa origem)**, produto↔hierarquia 19898/19898. Lição p/ próximos ajustes MODERNIZA: conferir contra o .bak nativo, nunca só contra o .txt. Reutiliza `GerenciadorSqlServer.prepararInstancia` p/ restaurar e introspectar barato.

**Validação usada (economia de token, a pedido do Ruan):** só build (`build.bat`, sem `error:`) + pente fino (`tools/validar_colunas.ps1`, 0 novo) — SEM diff comparativo pesado; o `.sql` à mão serve só p/ spot-check. Ver [[skill_migrador]], [[project_migrador_web]]. Branch local `feature/lcweb-xml` (commits ce8eb82 worker + d06b1df portal); não subir até o Ruan pedir ([[feedback_git_local_only]]).

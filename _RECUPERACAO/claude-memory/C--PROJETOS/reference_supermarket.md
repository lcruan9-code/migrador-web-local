---
name: reference_supermarket
description: "Sistema SUPERMARKET (Sam System, Access 97 protegido): lido via python access-parser, staging dump MySQL, origem mysqldump modelada no STI3"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 90c4ae3b-906a-4cba-8e36-6895a54da659
---

Sistema **SUPERMARKET** (Sam System Informática) migrado como sistema dedicado no worker-java (2026-07).

**Origem:** Access 97 / Jet 3.x (`supermarket.mdb`; vinha como `.sql` com extensão trocada). ACE 16.0 NÃO abre Jet 3.x; Jet 4.0 dá "Not a valid password" (proteção que não é senha de banco — o Password Retrieval diz "No Password"). Único jeito de ler: **Python `access-parser`** (lê páginas cruas, ignora a proteção). `/c/Python314/python`, filtrar stderr com `grep -v chunk`.

**Pegadinha da moeda:** vendaun/custoun/vendacj/custocj/compra são **INTEIRO ×10000** (ex.: 85000 = R$8,50). Confirmado: `lucroun == (vendaun-custoun)/custoun`. NÃO escalar ipi/icms/frete/lucro (já são %). Divisão feita NO STEP (regra G1), não no dump.

**Arquitetura:** origem sem JDBC → converti Access→dump MySQL (`supermarketdb`, tabelas com nomes idênticos ao Access: mercadorias, mercadorias2, clientes, clientes2, fornecedores) → registrado como `Origem("mysqldump","","supermarketdb")`, **modelado no [[reference_sti3]]**. Pacote isolado `br.com.lcsistemas.syspdv.supermarket`.

**Escopo migrado:** produto (mercadorias⋈mercadorias2 por codun, 48.631), cliente (clientes⋈clientes2 por codcli, 31), fornecedor (3). **Sem NCM/CEST** (origem não tem → id_ncm/id_cest NULL), **sem receber/pagar** (fora do escopo). `codun` (EAN) vira `produto.codigo` E `codigo_barras` (só se GTIN 8/12/13/14). Regime **Simples** → CST tabela B (csosn '102'). Telefone em campo próprio ([[feedback_telefones_campos_proprios]]); filtro anti-CONSUMIDOR FINAL ([[feedback_consumidor_final]]).

**Mapeamento oficial (.txt):** `C:\Users\ruanl\Downloads\arquivos\arquivos\SUPERMARKET_mapeamento.txt`. Dump: `worker-java\BASE\supermarket_staging.sql`.

**Status:** build verde + pente fino (validar_colunas.ps1) verde + revisão de código OK. Falta o teste de execução real (Docker disponível; precisa subir lc_sistemas destino + restaurar dump). Ver [[skill_migrador]] e [[feedback_isolamento_sistemas]].

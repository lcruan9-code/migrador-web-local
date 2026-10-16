---
name: reference_hiper
description: "Sistema HIPER (SQL Server .bak, schema dbo): grade/variação, endereço por IBGE, estoque somado, sem contas; backup é SQL Server 2025 (v998)"
metadata:
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
---

**HIPER** — sistema de migração no worker-java (criado jul/2026 via `/orquestrador-migracao`). Origem **SQL Server** via **.BAK** (schema `dbo`), destino lc_sistemas. Ver [[skill_migrador]], [[reference_better]], [[reference_sti3]], [[reference_validador_gtin]], [[feedback_isolamento_sistemas]].

**🔴 SQL Server 2025:** o `Hiper.bak` foi feito em **database version 998 = SQL Server 2025**. O worker subia container `2022-latest` (v958) por padrão e **SQL Server não restaura backup de versão mais nova** → falharia. **Correção aplicada:** `GerenciadorSqlServer` agora usa `mcr.microsoft.com/mssql/server:2025-latest` por padrão (restaura de 2008→2025; vrsystem/sicnet/better continuam OK pois 2025 lê as antigas). Configurável por env `MSSQL_IMAGE`. **Deploy:** o image 2025 é ~2.5GB — pré-puxar no VPS.

**Infra reaproveitada:** SQL Server .bak já suportado (SICNET/BETTER). `RegistroSistemas` `MAP.put("hiper", new Origem("sqlserver","dbo","hiper"))`; `FabricaMigracao` case `hiper`; portal dropdown + `SISTEMAS_SQLSERVER.add("hiper")`. build.bat não precisa editar (glob).

**Pacote isolado** `br.com.lcsistemas.syspdv.hiper` (+ `.hiper.step`): MigracaoHiper + HiperCategoria/Fabricante/Unidade/Ncm/Cest/Fornecedor/Produto/Cliente Step + HiperCidadeResolver. Compartilhados: AjustePos/AjusteGeral/GrupoTributacao.

**Origem (dbo):** `produto` (id_produto, codigo, nome, situacao, preco_custo/aquisicao/venda/minimo_venda, id_ncm[código COM pontos], id_hierarquia_produto, id_marca_produto, id_unidade_medida, id_entidade_fornecedor, referencia_interna_produto, data_hora_cadastro); `produto_variacao` (grade: id_produto, id_variacao, nome, nome_variacao_b, referencia_interna_variacao, id_item_tabela_variacao_a, excluido); `produto_sinonimo` (código de barras por id_produto+id_variacao); `saldo_estoque` (id_produto, id_variacao, id_endereco_estoque, quantidade); `hierarquia_produto`→categoria; `marca_produto`→fabricante; `ncm` (id_ncm COM pontos, codigo_cest); `unidade_medida` (sigla, nome); `entidade` (flag_cliente/flag_fornecedor, logradouro/numero_endereco/bairro/complemento/cep/email, fone_primario/secundario_ddd/numero, id_cidade, limite_credito, documento_estrangeiro) + `pessoa_fisica` (cpf/rg/nome_pai/nome_mae) + `pessoa_juridica` (cnpj/ie/nome_fantasia); `cidade` (id_cidade, id_ibge, uf, nome).

**Mapeamento (fiel ao script "ESPECIFICO COM GRADE"):**
- **Grade:** produto × produto_variacao (excluido=0); se variação de grade real (id_item_tabela_variacao_a≠null e nome≠'Diversos') → nome="produto - varA[ - varB]", 1 linha/variação; senão linha base. produto=12211, **grade=0 neste backup** (todas Diversos) → 12211 linhas 1:1.
- **codigo_barras** via produto_sinonimo (por id_produto|id_variacao, primeiro); >14 díg → blank; o **corretor GTIN** do AjusteGeral valida/realoca ([[reference_validador_gtin]]).
- **estoque** = SUM(saldo_estoque) por produto/variação (todos os locais). **estoque_2 DESCARTADO** (coluna custom do script, fora do schema LC; 2º local vazio aqui — decisão do Ruan).
- pode_balanca/pode_fracionado = (id_unidade_medida=3 ? 'S':'N'); ativo=(situacao=2?0:1); preco_compra←preco_aquisicao; preco_venda2←preco_minimo_venda.
- FKs por mapa: categoria(id_hierarquia), fabricante(id_marca), unidade(id_unidade_medida via sigla), ncm(código sem pontos, 8díg), cest(código NCM COM pontos → ncm.codigo_cest), fornecedor(id_entidade_fornecedor).
- **Endereço por IBGE:** entidade.id_cidade → cidade.id_ibge → lc cidades.codigocidade → id_cidade/id_estado (HiperCidadeResolver; fallback default da tela). Fornecedor: entidade flag_fornecedor + pessoa_juridica; Cliente: entidade flag_cliente + pessoa_fisica/juridica. Estrangeiro: documento_estrangeiro (descarta se tem '(', remove 'X') → cpf_cnpj + tipo='E'. **Telefones nos campos próprios** (fone/fax; telefone/tel_comercial) via limparTelefone ALÉM do bloco em obs (ver [[feedback_telefones_campos_proprios]]).
- **SEM contas** (receber/pagar): decisão do Ruan — 0 em aberto neste backup; o script só previa pagar. Produto NÃO grava CST (tributação por NCM via GrupoTributacao).

**Decisões (Ruan, jul/2026):** (1) subir default do worker p/ 2025-latest; (2) dropar estoque_2, estoque=soma; (3) pular pagar e receber.

**Achados do backup real (Hiper.bak, restaurado em SQL 2025):** produto 12211 (grade 0), fornecedor 144, cliente 1055, categoria 44, fabricante 863, unidade 12, ncm 605, cest 610. saldo_estoque tudo em 1 local (endereco 2). 53 entidades são cliente+fornecedor (entram nos dois). Script é reuso de cliente maior (27561 produtos, cidades PR/PA hardcoded) — generalizado.

**Dois scripts de referência** (versões diferentes do mesmo sistema): "1 - SCRIPT ESPECIFICO COM GRADE.txt" e "2 - SCRIPT SEM GRADE.txt". **O script 2 bate melhor com este backup** e é a estrutura implementada: SEM estoque_2/2-filial, SEM endereco hardcoded, exclui CONSUMIDOR FINAL. Diferenças checadas nos dados reais: (a) **codigo** — script 2 usa id_produto, mas produto.codigo está 100% preenchido e único (12211, sem dup) → mantido **produto.codigo** (melhor); (b) **CONSUMIDOR FINAL** — script 2 exclui; existe 1 no backup → HiperClienteStep exclui `UPPER(nome) NOT LIKE '%CONSUMIDOR FINAL%'` (cliente 1055→1054, ver [[feedback_consumidor_final]]); (c) exclusões categoria/fabricante e estoque = mesmo resultado; (d) script 2 tem receber (0 aberto) — seguimos sem contas. referencia_interna_produto preenchida em 11219/12211.

**Status jul/2026:** build worker verde + pente fino verde (0 novos); SQL de origem de todos os steps executado contra o .bak real (produto 12211 sem multiplicar, cliente 1054 após excluir consumidor final, fornecedor 144). Falta teste E2E no site (Ruan sobe worker rebuildado, seleciona "HIPER", envia .bak — precisa imagem mssql 2025-latest no host).

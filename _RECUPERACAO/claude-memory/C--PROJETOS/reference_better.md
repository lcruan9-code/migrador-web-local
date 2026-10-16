---
name: reference_better
description: "Sistema BETTER DESKTOP (SQL Server .bak, schema dbo): mapeamento, endereço por FK, tipopessoa 'Todos', sem receber/pagar"
metadata:
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
---

**BETTER DESKTOP** — sistema de migração no worker-java (criado jul/2026 via `/orquestrador-migracao`). Origem **SQL Server** via **.BAK** (schema `dbo`), destino lc_sistemas. Ver [[skill_migrador]], [[reference_sief]], [[reference_sti3]], [[feedback_isolamento_sistemas]], [[reference_banco_novo_schema]].

**Infra reaproveitada (ZERO código novo de infra):** SQL Server .bak já era suportado (SICNET/VR System). `GerenciadorSqlServer.restaurarBak` restaura sob o nome de `config.getMsDatabase()` (via `RegistroSistemas`), usando FILELISTONLY — **não precisa** casar o nome interno do .bak (que é "BetterDesktop"). `MigracaoEngine.isOrigemSqlServer()` é genérico. Então BETTER = "só mais um sqlserver".

**Registro:** `RegistroSistemas` `MAP.put("better", new Origem("sqlserver","dbo","better"))`; `FabricaMigracao` case `better` → `MigracaoBetter`; portal `page.tsx` dropdown + `SISTEMAS_SQLSERVER.add("better")` (aceita .bak). `build.bat` NÃO precisa editar (glob recursivo de `syspdv/**`).

**Pacote isolado** `br.com.lcsistemas.syspdv.better` (+ `.better.step`): MigracaoBetter + BetterCategoria/Fabricante/Unidade/Ncm/Cest/Produto/Fornecedor/Cliente Step + BetterCidadeResolver (cópia isolada do SicnetCidadeResolver). **Compartilhados (padrão worker, como SICNET/STI3):** AjustePosMigracaoStep + AjusteGeralStep + GrupoTributacaoStep.

**Tabelas origem (dbo, nomes reais CamelCase mas SQL Server é case-insensitive):**
- `cadastroprodutosbd` (produto): idcadastroprodutos, ean, referencia, nome, precovenda, codigoncm(→ncmbd.idncm), codigocest, grupoprodutos_idgrupoprodutos(→categoria), marcasidmarca(→fabricante), unvenda(→unidade texto).
- `saldosbd` (estoque): codigoproduto, quantidade (1:1 c/ produto neste banco, mas o step usa **SUM por codigoproduto** p/ robustez).
- `grupoprodutosbd` (categoria): idgrupoprodutos, nome. `marcasset` (fabricante): idmarca, descricao. `ncmbd`: idncm, codigo.
- `pessoasbd` (cliente/fornecedor): idpessoas, cpfcnpj, nome, email, celular, fixo, numero, ieidentidade, tipopessoa, codigorua. **Endereço por FK:** codigorua→`ruasbd`(nomes,cep,bairrosbdidbirros)→`bairrosbd`(nome,cidadesidcidades)→`cidadesbd`(nome,ufsidufs)→`ufsbd`(sigla). O JOIN é na origem; `BetterCidadeResolver` resolve id_cidade/id_estado por nome+UF (fallback = defaults da tela em id_cidade/2 e id_estado/2).

**Mapeamento (fiel ao SCRIPT.txt):** produto: codigo←idcadastroprodutos, codigo_barras←ean, referencia, nome, descricao←nome, estoque←SUM(saldos), preco_venda←precovenda, id_empresa=1; FKs por mapa (categoria por idgrupoprodutos, fabricante por idmarca, ncm por idncm, unidade por unvenda-upper, cest por codigocest). **Produto NÃO grava CST/CFOP** — tributação por NCM via GrupoTributacaoStep (NOVOGRUPOTRIB2), fiel ao .txt. Categoria exclui GERAL/DIVERSOS/PADRAO; fabricante exclui PADRAO/NAO IDENTIFICADO/GERAL/DIVERSOS; unidade preserva as 36 fixas (id≤36). Cliente: numero_cartao←idpessoas (padrão código de outro sistema), telefone←celular, tel_comercial←fixo, id_clientecanal=0, id_pais=34. Fornecedor: fone←celular, fax←fixo, endereco←rua. Ambos: ie=IF(ISENTO,'',ie); obs="TELEFONE:/CELULAR:/FAX:" (telefones também em campos próprios via limparTelefone — ver [[feedback_telefones_campos_proprios]]). **SEM contas a receber/pagar** (o .txt termina no grupo tributação).

**Decisões/achados (validados restaurando o .BAK real "MEGA 20 CASTELO", 135 MB):**
- **`tipopessoa='Todos'`** (2 reg.: SAGA LTDA, continental transporte) = cliente E fornecedor. Steps usam `IN ('cliente','todos')` e `IN ('fornecedor','todos')` — **desvio consciente** do .txt literal (`='cliente'`) p/ não perder os 2. Se o Ruan quiser só o literal, tirar 'todos'.
- Cliente id=1 "GERAL" (balcão-like) — o .txt NÃO exclui; mantido (≠ [[feedback_consumidor_final]] pois não se chama CONSUMIDOR). Sem registro "CONSUMIDOR" no banco.
- EANs todos ≤15 díg (sem truncar; sem tratamento de código de barras). NCM já 8 díg (sem ponto). MarcasSet vazia (0 fabricantes). Categoria só GERAL(excl)/OUTROS.

**Contagens esperadas (banco MEGA 20 CASTELO):** produto 2864, cliente 30 (28+2), fornecedor 76 (74+2), ncm ~253, categoria 1 (OUTROS), fabricante 0, cest ≤2.

**Status jul/2026:** build worker verde + pente fino verde (0 problemas novos). SQL de origem de TODOS os steps executado contra o .BAK real (conta certa, sem duplicar produto). **Falta:** teste E2E no site (Ruan sobe worker rebuildado + portal, seleciona "BETTER DESKTOP", envia o .bak, UF=ES) — gera o .sql final (Camada 2 origem×destino é o teste do site).

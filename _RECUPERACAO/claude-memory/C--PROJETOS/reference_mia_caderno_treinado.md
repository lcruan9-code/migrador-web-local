---
name: reference-mia-caderno-treinado
description: "Caderno da MIA populado a partir do migrador-web-local: 32 sistemas, regras de operacao (Firebird por ODS, Docker, engines) e identificacao por schema"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 29cfa763-84bc-4adf-b125-c34f4340ae33
  modified: 2026-08-27T04:09:22.816Z
---

Em 2026-08-26 o caderno da MIA saiu de **1 sistema documentado para 32**, mais
regras de operacao do motor. Feito por extracao mecanica, nao por leitura em
LLM: sao 502 arquivos `.java`, ler isso num modelo custa caro e erra mais que
regex sobre o codigo real.

## Scripts (em `mia/laboratorio/`)

| script | o que faz |
|---|---|
| `extrair_sistemas.py` | Minera `worker-java/src/br/com/lcsistemas` e escreve uma semente por sistema |
| `ensinar_operacao.py` | Grava as regras transversais (engines, Firebird/ODS, Docker, skills) |
| `testar_identificacao.py` | Teste cego: inventa bancos e ve se o caderno aponta o dono certo |
| `aprendizado_banco_desconhecido.py` | Pipeline de banco desconhecido -> mapeamento -> SQL |
| `gravar_no_caderno.py` | Leva o resultado do pipeline para o caderno |

Todos reproduziveis: rodar de novo regenera as sementes.

## O que cada semente tem

`sistema`, `pacote_no_worker`, `origem.sgbd`, `origem.observacao` (a armadilha),
`entidades_suportadas`, `tabelas_de_origem_conhecidas`, `steps`.

**217 tabelas de origem catalogadas** no total.

## Tres armadilhas da extracao (resolvidas)

1. **Tabelas de destino poluindo a lista.** O worker consulta o H2 de destino
   no meio do ETL, entao `produto`, `cliente`, `lc_sistemas` etc. apareciam em
   FROM/JOIN de TODO sistema. Sem filtrar, a identificacao daria empate geral.
   Existe um set `DESTINO_LC` no extrator para isso.
2. **SGBD nao detectado em 27 de 32.** O codigo de conexao mora fora da pasta
   do sistema (conector compartilhado). Resolvido em dois passos: nota curada
   primeiro, depois heranca do pacote pai — sempre com o rotulo da procedencia
   (`"(herdado do pacote syspdv)"`), para a MIA saber que nao e' definitivo.
   Os 15 marcados `Firebird / SQL Server` sao herdados e ambiguos de proposito.
3. **`FabricaMigracao.java` nao e' o registro global.** E' especifica do
   host_hotline e so' trata `clipp`. Nao perder tempo procurando registro
   central de sistema->engine: nao existe.

## Bug real encontrado: JSON truncado chegando ao modelo

`registry.LIMITE_RESPOSTA_CHARS = 4000` fatiava a **string JSON ja
serializada** (`texto[:4000] + " ... [truncado]"`), devolvendo JSON invalido —
`Unterminated string`. O modelo recebia lixo sem ter como saber que faltava
pedaco. Apareceu porque as sementes novas engordaram a resposta de
`consultar_caderno`.

Corrigido em `_serializar_com_limite`: encolhe o **dado** (listas longas perdem
itens do fim e ganham marcador de quantos sumiram), nunca o texto. Se nem assim
couber, devolve envelope valido com previa. **Sempre JSON parseavel.**

## Identificacao de banco desconhecido — numeros medidos

Score = **fracao** das tabelas conhecidas do sistema que aparecem no banco.
Fracao e nao contagem bruta: senao sistema com muita tabela catalogada vence
sempre, so' por ter mais chance de coincidir.

Testado em 19 sistemas (os com 4+ tabelas), com 70% das tabelas reais + ruido:

- **1o lugar correto: 79%**
- **sistema certo no TOP 3: 100%**

Regra pratica gravada no caderno: nunca afirmar o sistema pelo 1o lugar
sozinho — apresentar os 3 primeiros e pedir confirmacao.

## Regras de operacao ensinadas (`_geral.json`, 15 regras)

`engines_por_formato` · `firebird_versao_por_ods` · `firebird_porta_e_docker` ·
`cadeado_de_role` · `transliteracao_firebird` · `leitura_numerica` ·
`isolamento_por_sistema` · `selecao_de_tabelas`

Mapa ODS -> engine: ODS 10.x/11.0/11.1/11.2 -> FB25 · ODS 12 -> FB30 ·
ODS 13 -> FB40. Subir de ODS 11.2 para 12.2 e' `gbak`, nao troca de engine.
Versoes disponiveis no worker: 2.5.9, 3.0.14, 4.0.6, 5.0.3. Porta 3050.

## Teste com banco novo — rodado e aprovado

Com worker (8080) e agente (8090) no ar, dois bancos inventados:

| banco | tabelas | resultado |
|---|---|---|
| `parecido_sti3.sql` | cross, produtos, sti3database | **sti3, score 1.0** em 1o lugar (2o lugar 0.167) |
| `sysnova.sql` | tbl_mercadoria, tbl_parceiro | **nenhum candidato** — correto, e' sistema novo |

Passou nos dois sentidos: reconhece o que conhece, admite o que nao conhece.

## Tres lacunas corrigidas no agente durante o teste

1. **Dump .sql nao tinha leitor de schema.** `analisar_banco_enviado` respondia
   "Leitura de schema para 'dump_sql' ainda nao implementada" e ficava sem
   tabela nenhuma para comparar. Agora `_tabelas_de_dump` extrai CREATE TABLE
   do proprio texto, sem restaurar o banco (restaurar leva minutos e exige
   servidor de pe). Le no maximo 4 MB: o schema mora no comeco do dump.
2. **`PRIMARY KEY` entrava como coluna.** A regex de exclusao tinha escape
   corrompido (`\"` dentro de raw string) e nunca casava. Trocado por
   `linha.strip().upper().startswith(_NAO_COLUNA_INICIO)` — sem regex, obvio.
3. **O identificador nao usava as sementes.** `identificar()` le os
   dicionarios de mapeamento, que cobrem poucos sistemas — chegou a apontar
   `excel` (score 0.333) para um dump em formato STI3. Agora
   `_candidatos_pelo_caderno` ranqueia pelas 217 tabelas das sementes e entra
   na resposta como `candidatos_pelo_caderno`, ao lado do resultado antigo.

Ver [[reference_mia_chat_v2]] e [[reference_mia_planilha_cliente]].

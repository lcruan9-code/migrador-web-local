---
name: reference-catalogo-sistemas
description: "Catalogo dos 836 sistemas com script manual no portal do migrador: tarjas Ok/Mapeado/Incompleto, pipeline de geracao e a guarda que impede migrar sistema nao mapeado"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
  modified: 2026-09-02T03:10:14.640Z
---

Fonte: `D:\servidor\MIGRAÇÃO\1 - PASTA DE MIGRAÇÕES\Arquivo\Script` — **836 pastas**, uma por sistema, com os `.txt/.sql` do script manual (1.447 arquivos, 12 MB) e os `.rar` das migracoes ja entregues (3.570 — o nome do pacote e a fonte confiavel do banco de origem: `MIGRAÇÃO - FIREBIRD - <sistema> - <cliente>.rar`).

**Implementado (2026-09-01, commit `ba29714`):** o seletor da etapa 1 mostra os implementados e os catalogados na MESMA organizacao por banco, cada cartao com tarja de texto colorido no canto (desenho aprovado pelo Ruan): **Ok** (verde) = os 31 que o worker migra · **Mapeado** (azul, 174) = script manual cobre os 6 grupos · **Incompleto** (vermelho, 623) = script parcial/so produto/sem script. Ao mapear um sistema no worker ele sai de `sistemasCatalogados.ts` e entra em `SISTEMAS` — **a tarja sobe para Ok sozinha**. Pipeline versionado em `portal/scripts/catalogo/` (scan_scripts.py → JSON → gerar_catalogo_ts.py → `src/lib/sistemasCatalogados.ts`, 797 entradas, 201 KB).

**Tres pegadinhas da varredura (todas custaram retrabalho):**
1. **Estoque nao e tabela nos scripts** — entra como *coluna* do `insert into lc_sistemas.produto`; o `AJUTES 3.2.1.sql` e que gera ajusteestoque/estoquesaldo depois. Sem tratar, ~600 sistemas apareciam falsamente sem estoque.
2. **Engine pelo nome do `.rar`, nunca por citacao no texto** — script que menciona "FINANCEIRO POR EXCEL" nao e sistema de planilha. Quando o pacote diz EXCEL (187 casos), aquele sistema foi migrado por planilha — rota que o portal **ja atende** pelo fluxo Excel.
3. **Duplicidade com implementados** — 10 pastas sao o mesmo produto de um sistema do contrato (`CLIPSTORE`→clippro, `COMPUFOUR ou CLIPSTORE`→clipp, `VR_SYSTEM_ETRADE`/`ETRADE ou VR_SYSTEM_ETRADE`→vrsystem, `SIEF PDV`→sief, `DIGISAT MONGO DB`→digisat, `YZIDRO POSTGRESQL`/`YZIDRO EXCEL`→yzidro, `BRAJAN GESTORES`→gestores, `AMAZON_AMGERENCIADOR`→esystem). Sem o `ALIAS_IMPLEMENTADO` o mesmo sistema apareceria duas vezes, um Ok e um Incompleto. Cuidado: `VR SOFTWARE`, `LINKO`, `I9_AMAZON`, `ATHENAS_SISTEMAS` e `HIPER MINI` **nao** sao os implementados — sao produtos diferentes.

**Guarda de integridade no worker (essencial):** o `FabricaMigracao` roteia por `if` de sistema e, no fim, caia num `switch(versao) → MigracaoSyspdv`. Com o catalogo no ar, um sistema sem mapeamento rodaria os **steps do SYSPDV num banco de outro sistema** — dado errado com cara de sucesso. Agora ha guarda antes do fallback: so `syspdv` (e sistema vazio) usam o caminho padrao; qualquer outro nome levanta `IllegalStateException` com recado para acionar o setor. Fixado por `GuardaCatalogoSmoke` (rodar de `worker-java/`).

**Busca na etapa 1** virou obrigatoria: com 828 sistemas o Firebird tem 24 paginas de carrossel. Acima de 10 paginas as bolinhas somem; contador/setas/texto continuam. Ver [[reference_portal_assistente]].

**Proximo passo combinado:** usar os scripts para gerar os pacotes Java sistema por sistema (prioridade pelo campo `migracoes` do catalogo — NEX 63, Shop9 58, Interage 48, Clipstore 48...), cada um na sua pasta isolada, pronto para teste. Ver [[reference_mia_gera_java]] (ferramentas `criar_pacote_sistema_novo`/`ensinar_mapeamento`) e [[feedback_isolamento_sistemas]]. Atencao: os pacotes gerados que ja existem em `syspdv/gerado/` (Microtech/Paiva) acusam **39 colunas inexistentes** no pente fino — gerado precisa de validacao antes de virar oferta.

Relacionado: [[project_migrador_web]], [[skill_migrador]], [[reference_portal_assistente]].

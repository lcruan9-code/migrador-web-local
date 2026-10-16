---
name: reference_validador_gtin
description: Lógica de validação/correção de GTIN (código de barras) extraída do VALIDADOR_GTIN.jar + prompt portável com stored procedure MySQL
metadata: 
  node_type: memory
  type: reference
  originSessionId: 82b4278d-fc88-4adb-ad2e-51ee2d96b1f4
---

Lógica do programa legado `VALIDADOR_GTIN.jar` (LC Sistemas, `C:\LC sistemas - Softhouse - reforma\`), descompilada do bytecode e portada.

**Validação GTIN** (`ValidacaoGTIN.GTINvalido` = AND de 4 regras):
1. só dígitos (`^[0-9]+$`); 2. comprimento ∈ {8,12,13,14}; 3. dígito verificador mod-10 GS1 (se len==13: par→peso1/ímpar→peso3; senão par→peso3/ímpar→peso1; check = próximo múltiplo de 10 ≥ soma, menos soma); 4. 3 primeiros dígitos numa lista fixa de prefixos GS1.

**Correção** (varre `produto` com `codigo_barras <> ''`, limpa espaços/aspas): se inválido → codigo vazio? move p/ `codigo`; senão referencia vazia? move p/ `referencia`; senão concatena em `observacoes` (`CHAR(13,10) + 'CODIGO MIGRADO: (barras)'`). Sempre limpa `codigo_barras`, filtra UPDATE por `id`.

Tabela destino `produto`: `codigo` varchar(50), `referencia` varchar(50), `codigo_barras` varchar(15), `observacoes` longtext (ver [[reference_banco_novo_schema]]).

Alteração aplicada no JAR de produção 2026-07-15 (só `Controller/ProdutoController.class` recompilado, Java 8, backup `.jar.bak-2026-07-15`): o ramo "não coube" passou de gravar txt → concatenar em `observacoes`.

**Prompt portável pronto** (spec completa + stored procedure MySQL `fn_gtin_valido`/`sp_corrigir_gtin` + lista de prefixos exata): `C:\PROJETOS\PROMPT_VALIDADOR_GTIN_MIGRADOR_WEB.md`.

**IMPLEMENTADO no worker (jul/2026, [[project_migrador_web]] MIGRADOR_WEB_LOCAL):** como a origem do worker é o `SqlMemoryStore` (→ `.sql`), foi feita a **Implementação B (Java)**, não a stored procedure. Arquivos:
- `worker-java/src/br/com/lcsistemas/syspdv/step/GtinValidator.java` — util PURO/núcleo, `static boolean valido(String)`, com as 4 regras + lista de prefixos GS1 (HashSet). Testado contra os casos da seção 7 do prompt (todos OK).
- Chamado dentro do **`AjusteGeralStep`** (o pós-processador de produto **compartilhado, roda em TODOS os sistemas** — decisão do Ruan: sempre ligado, sem checkbox). Método `corrigirGtinMem(Map)` (caminho memória, o que roda no fluxo web) + `corrigirGtinSql(Connection,tabela)` (caminho destino real MySQL/H2). Roda **depois** do carimbo de `observacoes`, então mantém o "MIGRADO DO SISTEMA X" e anexa `\r\n CODIGO MIGRADO: (barras)` no caso "ambos cheios".
- **Espelhado** no `ExcelAjusteGeralStep` (cópia isolada do Excel; importa o `GtinValidator` compartilhado — validador é núcleo, ver [[feedback_isolamento_sistemas]]).
- Realocação (fiel ao legado): inválido → codigo vazio? codigo; senão referencia vazia? referencia; senão observacoes. Sempre limpa codigo_barras (idempotente). Limpa espaço/aspas antes. Só mexe em barras INVÁLIDO; válido fica.
- Complementa o `codigosBarrasValidos` do Excel (length-only no insert) — o GtinValidator faz a validação GS1 completa no pós.

**Status jul/2026:** build worker verde + pente fino verde; GtinValidator + lógica de realocação testados standalone (6/6 casos, incl. idempotência). Falta teste E2E no site (Ruan sobe worker rebuildado; qualquer migração com produto passa a corrigir GTIN).

**Normalização de zeros de enchimento (set/2026):** sistemas antigos completavam TODO código de barras com '0' à esquerda até 13 dígitos — valido/invalido, real ou id interno. O dígito verificador **não** resolve: no mód-10 GS1 zero à esquerda tem peso 0, então um GTIN válido continua válido com qualquer quantidade de zeros (nos 21.195 produtos do dump `C:\1-TABELAS\TabelasParaImportação.sql`, 100% passavam no DV como estavam). O critério que funciona é **comprimento físico do símbolo**: contar dígitos significativos `n` (valor sem zeros à esquerda) e arredondar `n` PARA CIMA em {8, 12, 13} — `n=13→13`, `n=9..12→12` (UPC-A), `n=8→8` (EAN-8), `n≤7→` não é GTIN (id interno; devolve o número cru e cai na realocação), `n=0→` vazio. Casos reais conferidos na etiqueta: `0095188878572`→`095188878572` (SUCO TAMPICO, UPC-A, o 1º zero é real) e `0000078942653`→`78942653` (LM FIRST, EAN-8).
Implementado como `GtinValidator.normalizar(String)` (núcleo puro, idempotente, só age se todo-numérico + comprimento 12/13/14 + começa com '0'), chamado ANTES de `valido()` em `AjusteGeralStep.corrigirGtinMem/Sql` (syspdv, vale para todos os sistemas), espelhado no `ExcelAjusteGeralStep`, e no `host_hotline/AjusteGeralStep` só na versão conservadora (troca apenas se o resultado continuar GTIN válido — esse pacote isolado NÃO tem o corretor/realocador de GTIN, gap pré-existente). Teste: `worker-java/test/br/com/lcsistemas/syspdv/step/GtinValidatorTest.java` (16 casos) + conferência contra os 21.195 códigos reais (21.195/21.195 iguais ao modelo, 0 não-idempotente). SQL avulso equivalente para base já importada: `C:\1-TABELAS\corrige_barras_zeros.sql`.

**Prefixo GS1 deixou de condenar (set/2026, decisão do Ruan):** a regra 4 do legado (3 primeiros dígitos numa lista fixa) tirava do `codigo_barras` código que escaneia — a lista envelhece (faixas GS1 novas, circulação restrita, EAN-8 interno). Agora o critério de PERMANÊNCIA no campo é `GtinValidator.escaneavel()` = regras 1-3 (só dígitos + comprimento 8/12/13/14 + DV mód-10). `GtinValidator.valido()` segue intacto com as 4 regras, para relatório/classificação. Efeito medido no dump de 21.195 produtos: 256 códigos que seriam realocados agora ficam; a realocação para codigo/referencia/observacoes sobra só para os 422 ids internos (n<=7) + 1 que era só zeros.

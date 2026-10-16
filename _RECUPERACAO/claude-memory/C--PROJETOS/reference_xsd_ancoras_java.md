---
name: reference-xsd-ancoras-java
description: XSDs fiscais BR (NFe/NFS-e) usam ^$ nos patterns (semântica .NET) e o Xerces do Java rejeita — sanear antes de validar
metadata: 
  node_type: memory
  type: reference
  originSessionId: 64ae0e06-3983-4fa1-8899-c054e8eb653f
  modified: 2026-08-13T20:31:33.364Z
---

**Pegadinha ao validar XML fiscal brasileiro no Java (Xerces).** Os XSDs oficiais (NFS-e Nacional,
e vários da SEFAZ) escrevem `<xs:pattern value="^0{0,4}\d{1,5}$"/>` — âncoras `^`/`$` no estilo
**regex .NET/PCRE**. Mas na spec do **XML Schema**, `^` e `$` são **caracteres literais** (o pattern
já é implicitamente ancorado). O **Xerces (validador padrão do Java)** segue a spec → rejeita valores
válidos com erro tipo `cvc-pattern-valid: Value '1' is not facet-valid with respect to pattern
'^0{0,4}\d{1,5}$'`. .NET aceita porque trata `^`/`$` como âncoras; Java não.

**Correção:** antes de compilar o schema, **remover a âncora inicial `^` e a final `$`** de cada
`<xs:pattern>` (regex `(<xs:pattern\s+value=")([^"]*)(")`, tira `^` do começo e `$` do fim do valor).
Escrever os XSDs saneados num diretório temp e compilar de lá (preservando nomes p/ resolver
includes/imports). Não alterar o meio do pattern nem char classes `[^...]`.

Implementado em `DpsValidator` do projeto [[project-nfse-nacional]]. Vale para qualquer validação de
NFe/NFCe/NFS-e/CTe em Java — inclusive nos migradores. Alternativa ruim: desligar secure validation
(não fazer).

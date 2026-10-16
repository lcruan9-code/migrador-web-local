---
name: reference-siscomercio
description: SISCOMERCIO - Firebird é mais uma marca do whitelabel cXXXXXX (1 linha, não pacote); base do cliente é CP850, não WIN-1252
metadata:
  type: reference
---

**SISCOMERCIO - FIREBIRD** (14/10/2026, commit `7cf6608`) — **não precisou de pacote**. A base do cliente tem as nove tabelas do padrão `cXXXXXX` (C000007 cliente, C000009 fornecedor, C000017 grupo, C000018 subgrupo, C000019 marca, C000025 produto, C000046 pagar, C000049 receber, C000100 estoque), conferidas uma a uma. É mais uma marca do motor que já atende 29 — **uma linha no `MarcaWhitelabel`**, como [[reference-whitelabel-cxxxxxx]] previa. Chave no portal: `siscomerciofirebird`.

**O script que vem junto não serve para o .FDB.** Ele fala de `produto`, `grupo`, `pessoa` (com `cli='S'`/`forn='S'`), `cpagar` e `creceber` — nomes do staging MySQL de **outra variante** do Siscomercio (há `siscom` em DBF, `siscommysql` e `siscomecio` em Postgres no catálogo). Nenhum desses nomes existe no Firebird. Sempre conferir os nomes na base antes de seguir o script.

Base de referência (`BASE.FDB`, 60 MB): **7.499 produtos**, 41 clientes, 7.499 linhas de estoque (só 227 com saldo ≠ 0, somando 62.584). Fornecedor, grupo, subgrupo, marca, pagar e receber vêm com **zero** linhas — step com `ins=0` ali é fiel.

---

**PENDENTE — a base é CP850, e o worker lê como Cp1252.** O charset do banco é `NONE`, então o Firebird devolve o byte cru e quem decide é o charset da conexão. Medido nos 668 produtos com acento (729 bytes altos, só 10 distintos):

| codepage | bytes que viram letra portuguesa |
|---|---|
| **cp850** | **703 / 729 (96,4%)** |
| cp860 / cp437 / cp865 | 164 (22,5%) |
| cp1252 (o que o worker usa) | **2 (0,3%)** |

Em CP850, `0xB5`→Á, `0xD6`→Í, `0xD2`→Ê, `0xB6`→Â, `0xB7`→À. Lido como Cp1252 vira `ANIVERSµRIO`, `FLEXÖVEIS`, `PAO SUÖO`. **Os 668 nomes saem errados** — não é perda de registro, é nome torto no catálogo do cliente.

Conserto natural: reconectar com `charSet=Cp850` quando a detecção apontar isso. A detecção é a mesma medição acima (contar quantos bytes altos viram letra portuguesa) e combina com o jeito do motor, que já escolhe a coluna de NCM **contando os válidos**. Não foi feito ainda porque mexe no motor de 29 marcas e as outras foram provadas com Cp1252 — precisa de uma conferida contra outra marca antes de virar padrão.


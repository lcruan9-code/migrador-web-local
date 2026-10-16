---
name: Projetos Java Standalone — Legados de Migração
description: Projetos Java 8 + Swing (NetBeans) standalone por cliente — LEGADOS, não editar para produção
type: reference
updatedAt: 2026-05-07
originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
---
## ATENÇÃO — STATUS LEGADO

Estes projetos standalone eram a abordagem anterior (um NetBeans por sistema).
**O desenvolvimento atual está consolidado em:**
```
C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\worker-java\
```

Os projetos abaixo servem apenas como **referência histórica** para lógica de negócio
e mapeamentos de campos que ainda não foram integrados ao worker-java.

---

## Projetos Standalone (Legados)

| Pasta | Sistema | Integrado ao worker-java? |
|-------|---------|--------------------------|
| `sgbr-migration/` | SGBR Firebird | ✅ Sim — steps Sgbr* completos |
| `gdoor-migration/` | GDoor Firebird | ✅ Sim — steps Gdoor* completos |
| `LC_MIGRACAO_SGBR/` | SGBR alternativo | ✅ Substituído |
| `clipp-migration/` | Clipp Firebird | ✅ Sim — steps Clipp* completos |
| `host-migration/` | Host Manager | ✅ Sim — pacote host_hotline |
| `amazon-migration/` / `amazon-migration2/` | Amazon Legacy | ❌ Ainda standalone |
| `arpa-postgres-migration/` | ARPA (Firebird→PostgreSQL) | ❌ Destino diferente |
| `galago-migration/` | Galago | ❌ Ainda standalone |
| `prodo-migration/` | PRODO | ❌ Ainda standalone |
| `sismoura-migration/` / `sismoura-migration2/` | SisMoura | ❌ Ainda standalone |
| `shop9 - migration/` | Shop9 | ❌ Ainda standalone |
| `migration-engine/` / `migration-engine-jframe/` | Motor genérico | Referência apenas |
| `LC_TRIBUTACAO/` | Tributação | Utilitário pontual |

---

## Padrões dos Projetos Standalone (apenas para leitura de referência)

- Java 8 + Swing (javax.swing.*)
- NetBeans GUI Builder (.form + .java)
- JDBC: Jaybird (Firebird), MySQL, PostgreSQL
- SwingWorker para async

**NUNCA editar blocos `initComponents()`** — NetBeans regenera automaticamente.

---

## Quando Integrar ao worker-java

Ao receber solicitação para um sistema standalone, integrar seguindo:
`migrador-web-local/MEMORIA.md` — seção "Como Adicionar Novo Sistema"

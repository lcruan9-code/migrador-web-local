---
name: Skill /migrador — Adicionar novo sistema ao worker-java
description: Protocolo completo para criar novo pacote de migração no worker existente, com todas as correções Firebird aplicadas desde o início
type: reference
originSessionId: 402a1d55-725e-4e8c-913c-b842dbe3ff84
---
## Localização

Skill em: `C:\PROJETOS\Ruan\NETBENAS - COWORK\.claude\skills\migrador\SKILL.md`

## O que faz

Diferente da skill `criador-migracao` (projetos standalone NetBeans), a skill `/migrador`
adiciona um novo sistema de migração **dentro do worker-java existente**, ao lado de
`syspdv` e `host_hotline`.

## Entradas necessárias do usuário

1. Nome do sistema (ex: SHOP9, ARPA, PRODO)
2. Arquivo TXT com descrição de colunas/tabelas do banco de origem
3. Tipo de banco de origem (Firebird, MySQL, SQLServer)

## Template base

O pacote `host_hotline` é o template para sistemas Firebird — já corrigido e validado.
Ver `worker-java/src/br/com/lcsistemas/host_hotline/DIRETRIZES.md` para histórico.

## Estrutura de pacote obrigatória (atualizado 2026-06-22)

**Cada sistema deve ter seu próprio pacote isolado** dentro de `syspdv/`:

```
syspdv/[sistema]/step/       ← todos os steps de negócio do sistema
syspdv/[sistema]/Migracao[Sistema].java  ← adaptador do sistema
```

**IMPORTANTE:** A regra antiga "NÃO criar pacote separado" foi revogada. A reorganização
completa foi aplicada em 2026-06-22 a todos os 13 sistemas. Todo novo sistema DEVE seguir
esta estrutura com pacote próprio isolado.

- Steps de negócio nunca são compartilhados entre sistemas
- Reutilizar apenas `StepBase` e interfaces do núcleo (`MigracaoStep`, `MigracaoContext`, etc.)
- `FabricaMigracao` deve referenciar os adaptadores com nomes completamente qualificados
  (ex.: `br.com.lcsistemas.syspdv.gfil.MigracaoGfil`)

## Pontos de registro obrigatórios

1. `syspdv/adaptador/FabricaMigracao.java` — novo case com nome completamente qualificado
2. `portal/src/app/page.tsx` — nova opção no dropdown (label sem "(MySQL)" ou ".FDB")
3. `worker-java/build.bat` — adicionar pacote na lista de compilação

## Why

Criada na sessão de 07/05/2026 após integração completa do host_hotline.
Atualizada em 2026-06-22 para refletir a conclusão da reorganização de isolamento de todos
os 13 sistemas e corrigir a regra de pacotes.
Objetivo: agilizar entregas futuras encapsulando todas as lições aprendidas
(BOM, GROUP BY Firebird, SUBSTRING, ODS, bootstrap H2, isolamento por pacote).

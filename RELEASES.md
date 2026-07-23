# Migrador Web — LC Sistemas
## Release Notes / Visão de Produto
> **Migration Engine v2.1** — o que o sistema faz e entrega hoje.

---

## 1. O que é

Plataforma web que **migra os dados de sistemas legados** (ERPs/PDVs de terceiros) **para o banco do LC Sistemas**. O cliente envia o backup/arquivo do banco antigo pelo navegador; o sistema lê esses dados, converte para o formato do `lc_sistemas` e devolve um **arquivo SQL pronto para importar** (`TabelasParaImportacao.sql`).

Objetivo: tirar a migração das mãos de scripts manuais e torná-la **repetível, isolada por sistema e validável**.

---

## 2. Arquitetura (alto nível)

| Componente | Tecnologia | Papel |
|---|---|---|
| **Portal** | Next.js (web) | Cliente envia o arquivo e acompanha o progresso |
| **Worker (motor)** | Java 17 | Lê a origem, converte e gera o `.sql` |
| **Staging** | H2 (embarcado) | Banco temporário interno onde a migração é montada |
| **Docker** | sob demanda | Sobe Postgres/SQL Server para ler backups desses bancos |
| **Destino** | MySQL `lc_sistemas` | Formato final, entregue como `.sql` |

---

## 3. Bancos de origem suportados

| Origem | Formato aceito | Como é lido |
|---|---|---|
| **Firebird** | `.FDB` / `.FBK` | Servidor Firebird **embarcado** (2.5 / 4.0 / 5.0) — versão (ODS) detectada automaticamente |
| **PostgreSQL** | `.backup` | Container **Docker** efêmero, versão detectada do backup (**até PG 17**), `pg_restore` |
| **SQL Server** | `.BAK` ou `.MDF`+`.LDF` | Container **Docker** efêmero (SQL Server 2022), `RESTORE` / `ATTACH` |

A engine ramifica só na etapa de conexão à origem; o resto do pipeline é igual para os três.

---

## 4. Sistemas migrados (14)

| Origem | Sistemas |
|---|---|
| **Firebird** | Syspdv · GDoor · Clipp · CLIP PRO / CLIPP STORE · PRODO · SALEPRO · SGBR · CONECT PDV · Host-Hotline |
| **PostgreSQL** | ARPA · GESTORES / BRAJAN · TRIDO · LC WEB |
| **SQL Server** | E-Trade / VR System |

> Cada sistema tem **tratamento próprio e isolado** (classes/steps separados): mexer em um não afeta os outros.

---

## 5. Funcionalidades do portal (cliente)

- **Upload** do arquivo do banco, com **envio em partes** para arquivos grandes (>80 MB).
- Seleção do **sistema de origem** + seleção de **tabelas** a migrar.
- **Modal de progresso em tempo real**: enviando → fila → processando → concluído / erro / cancelado.
- **Posição na fila** + **ETA** (tempo estimado).
- **Cancelamento** da migração em andamento (pelo cliente e pelo admin).

---

## 6. Motor de migração

- **Fila** com até **2 migrações simultâneas** + dispatcher + ETA.
- Por sistema: um **adaptador** + **steps por tabela** (categoria, unidade, NCM, CEST, CST/CFOP, fabricante, produto, fornecedor, cliente, receber, pagar, grupo de tributação…).
- **Resolução de chaves estrangeiras** por mapas em memória (cliente→receber, fornecedor→pagar, etc.).
- **Robustez** (aprendida em produção):
  - `try/catch` **por registro** — um dado ruim não derruba o step inteiro;
  - **truncamento automático** de campos ao tamanho da coluna de destino;
  - **normalização de telefone** (DDD, prefixos legados);
  - **amostra dos primeiros erros** exibida no log;
  - **estatísticas por step** (inseridos / ignorados / erros).

---

## 7. Painel administrativo (`/admin`)

- **Métricas** e **configuração** (protegido por senha).
- **Histórico de migrações** com **log completo** + botão "copiar log".
- **Cancelar** job individual ou **parar tudo**.
- **Logs de todas as migrações** persistidos em pasta.
- **Limpeza automática** de jobs/arquivos antigos (configurável, padrão 48h) + remoção dos containers Docker.

---

## 8. Qualidade & processo de engenharia

- **Validador estático de colunas** (`tools/validar_colunas.ps1`): varre **todos** os `INSERT` e confere que cada coluna existe no schema de destino — pega regressão (coluna trocada/inventada) **antes** de rodar.
- **Skill `/migrador`**: protocolo padronizado para adicionar um sistema novo — segue **exclusivamente** o `.txt` do cliente + o schema `banco_novo.sql`; **nunca copia SQL de outro sistema**.
- **Skill `/orquestrador-migracao`**: protocolo de produção que conduz **criação → validação → correção** com papéis separados e **aprovação só "no verde"**.

---

## 9. Privacidade dos dados

Cada migração recebe o **banco completo do cliente** (dado sensível). Hoje o sistema roda em ambiente **local/controlado**; arquivos enviados, staging e containers têm **limpeza automática**. (A versão online exigirá HTTPS, controle de acesso e exclusão automática reforçada — ver roadmap.)

---

## 10. Evolução (resumo)

1. **Núcleo Firebird** — portal + motor + geração do `.sql`; primeiros sistemas (Syspdv, GDoor, Clipp, SGBR, Host-Hotline).
2. **Multi-engine** — suporte a **PostgreSQL** e **SQL Server** via Docker; fila, painel admin, cancelamento, limpeza automática.
3. **Atual (v2.1)** — novos sistemas (CONECT PDV, CLIP PRO, PRODO, SALEPRO, LC WEB) + **orquestrador** e **validador** de qualidade.

## 11. Próximos passos (roadmap)

- **Publicação online** (servidor + HTTPS + controle de acesso + exclusão automática / LGPD).
- **Validação dinâmica** origem × destino (conferência por contagem de registros) — "Camada 2" de testes.

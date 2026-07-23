# Migrador Web — LC Sistemas
### Migração automática de sistemas legados para o LC, direto pelo navegador.

---

**O problema** → Trazer os dados do sistema antigo de cada cliente para o LC era manual, lento e sujeito a erro.

**A solução** → O cliente envia o backup do banco antigo pelo site. O Migrador lê, converte e devolve **tudo pronto para importar** no LC Sistemas.

---

## Em números

|  |  |  |  |
|:--:|:--:|:--:|:--:|
| **14** | **3** | **2** | **1** |
| sistemas de origem suportados | bancos lidos (Firebird · PostgreSQL · SQL Server) | migrações simultâneas (fila + ETA) | arquivo final pronto p/ importar |

---

## Como funciona — 4 passos

1. **Envia** → cliente escolhe o sistema e sobe o arquivo do banco antigo.
2. **Lê a origem** → o motor sobe o banco certo (Firebird / Postgres / SQL Server) automaticamente.
3. **Converte** → tabela a tabela para o formato do LC: produtos, clientes, fornecedores, NCM/fiscal, contas a pagar/receber.
4. **Entrega** → gera o `.sql` pronto, com acompanhamento em tempo real e log completo.

---

## Por que é confiável

- 🧩 **Cada sistema tem seu próprio tratamento** — isolado; mexer em um não quebra os outros.
- 🛡️ **À prova de dado sujo** — um registro com problema não derruba a migração; tudo fica registrado.
- ✅ **Qualidade automatizada** — validador que pega erro de coluna *antes* de rodar + protocolo padrão para adicionar um sistema novo.
- 📊 **Painel admin** — métricas, histórico, logs e cancelamento da migração.

---

## Status & próximos passos

- ✅ **Em operação** (motor v2.1) — 14 sistemas migrando.
- 🔜 **Publicar online** — HTTPS, controle de acesso e exclusão automática (LGPD).
- 🔜 **Validação automática** origem × destino (conferência por contagem).

---
*LC Sistemas — Migrador Web · Migration Engine v2.1*

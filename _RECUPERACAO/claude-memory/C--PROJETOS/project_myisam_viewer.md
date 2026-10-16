---
name: project_myisam_viewer
description: MyISAM Viewer — app Python que abre arquivos .frm/.MYD/.MYI sem restaurar banco (MariaDB portátil embutido)
metadata: 
  node_type: memory
  type: project
  originSessionId: 1ac5c2a0-6513-4739-9bc8-8573b0e8a34c
  modified: 2026-07-22T18:40:19.387Z
---

Ferramenta em `C:\PROJETOS\myisam-viewer\` (criada 2026-07-22) para inspecionar tabelas MyISAM soltas (`.frm` + `.MYD` + `.MYI`) que chegam nas migrações, **sem restaurar o banco inteiro** — confirmar nomes/estrutura e extrair dados.

**Abordagem (decisão-chave):** não parsear `.MYD` na mão (frágil). Reaproveita o motor: sobe um **MariaDB 10.3.39 portátil** descartável (em `vendor/`, fora do git, baixado 1x de archive.mariadb.org, ~72 MB), anexa os arquivos copiando pro datadir + `FLUSH TABLES`, lê via `SHOW CREATE TABLE` e `SELECT`. MySQL 8.0 foi descartado por ter removido suporte a `.frm`. Usa `--skip-grant-tables --lower-case-table-names=2`, porta livre, datadir temp limpo ao fechar.

**Escopo (dois modos, detecção automática por `detectar_origem`):** (1) MyISAM avulso — anexa `.frm/.MYD/.MYI` num servidor vazio; (2) **datadir InnoDB/misto** — pasta com `ibdata1` é copiada p/ temp e o motor sobe sobre a cópia, expondo InnoDB (dados no `ibdata1` compartilhado) + MyISAM de todos os bancos, com seletor de banco. Se apontar uma pasta de banco dentro de um datadir (ex.: `...\data4\nfce`), detecta o `ibdata1` do pai. Descoberta na fase de testes: os `.frm` de clientes eram InnoDB com tablespace compartilhado (0 `.ibd`, dados no `ibdata1` de 1GB) — por isso o modo datadir foi necessário. Modo datadir NÃO força `lower-case-table-names`; MyISAM força =2. Ainda fora: `.ibd` isolado file-per-table sem o datadir.

**Stack:** Python 3.14, PySide6 (GUI), PyMySQL, pandas+openpyxl (export). Núcleo isolado da GUI e testável: `mariadb_manager.py`, `table_repository.py`, `exporters.py` (CSV/Excel/SQL via mysqldump por tabela), `importer.py` (entrega da base completa), `main_window.py`, `app.py`. 10 testes pytest passando. Rodar: `run.bat` ou `python -m src.app`.

**Features extras (pedidas na fase de testes):** (1) contador de linhas por tabela na lista — contagem exata `SELECT COUNT(*)` em thread de fundo (`_CountWorker`), com guarda de geração p/ ignorar contagens stale ao trocar de banco; formato `tabela · 2.653`. (2) **Entregar → MySQL**: migra pra um MySQL/MariaDB de destino informando host/porta/usuário/senha/banco (`DialogoEntrega`); senha via env `MYSQL_PWD` (nunca na cmdline); alvo típico MySQL 5.5.38 (utf8mb4 ok; `--max-allowed-packet=1G`). Feito **tabela por tabela** (`importer.importar_tabelas`, `_EntregaWorker` com sinal de progresso): falha de uma tabela não derruba as outras; retorna `{ok, falhas:[(tab,erro)]}` e a GUI mostra relatório copiável + log em `%TEMP%\entrega_<db>.log`. (3) **seleção de tabelas** via checkboxes na lista (marcar todas/desmarcar); migra só as marcadas. `importer.importar_base` (dump base inteira) mantido como legado. (4) **compat MySQL 5.x** (`adaptar_para_mysql5`, ligada quando `precisa_compat_mysql5(versao)` = destino MySQL<8): MariaDB 10.3 gera DDL que o 5.5 rejeita — remove **defaults por expressão** (ex.: `DEFAULT unhex(replace(uuid(),'-',''))` da coluna IDUUID → erro 1064 no 5.5.38, causa real das falhas nas tabelas produto*) e normaliza `current_timestamp()`→`CURRENT_TIMESTAMP`; só toca ASCII das defs de coluna, dump lido/escrito em **latin-1 (passagem de bytes 1:1)** p/ não corromper dados acentuados. 17 testes. Provado: produto adaptada carrega com 2.653 linhas intactas. Pipeline end-to-end (nfce 343 tab, dump ~760MB) e isolamento de falha por tabela testados.

**Distribuição:** `build.bat` gera `dist\MyISAMViewer\` via PyInstaller (onedir, --windowed) + copia o `vendor\mariadb-10.3.39-winx64` pra dentro (~532MB). Zipar a pasta e rodar `MyISAMViewer.exe` em qualquer Windows 64 sem Python/MariaDB (provado: exe sobe o mysqld embarcado). `config.BASE_DIR` usa `sys.executable` quando `sys.frozen` (senão `__file__`), por isso o `vendor\` fica ao lado do .exe. Entry-point de empacotamento: `run_app.py`. SmartScreen pode avisar (exe sem assinatura).

**Status (2026-07-22):** núcleo provado na prática + GUI funcionando; em fase de teste com arquivos reais de clientes. A ajustar conforme uso: tabelas que não abrem (origem > 10.3), nomes com caractere especial, tabelas muito grandes. Relacionado às migrações [[project_java_migrations.md]] e [[skill_migrador.md]].

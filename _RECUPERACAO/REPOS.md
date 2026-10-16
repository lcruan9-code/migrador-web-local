# Repositórios — estado do backup (16/10/2026)

Todos clonáveis com `bash _RECUPERACAO/clonar_tudo.sh` (46 repos, recria a árvore `C:\PROJETOS`).

## Subiram completos (todas as branches)
Todos os demais repos de `lcruan9-code` — incluindo este (`migrador-web-local`, remote chama `backup`)
e `lc-relatorios` (repo privado criado hoje; antes não tinha remote).

## Já estavam iguais ao GitHub (remoto à frente, nada local a enviar)
imperium-app, migradorweb-deploy (migradorWEB), guerra, myisam-viewer — ao clonar vem a versão mais nova.

## Histórico git local corrompido (objetos faltando — dano antigo/vírus)
Branch principal (`main`) subiu em todos. Ramos laterais:
- gdoor-migration: `AJUSTE_FONE`, `dark-mode-ui` → salvos como snapshot em `backup/snapshot-<ramo>`.
- **Perdidos** (árvore ilegível localmente, nada a salvar): prodo `AJUSTE_FONE`; sgbr e syspdv
  `AJUSTE_FONE`, `dark-mode-ui`, `master`; lc_migracaoAtualizado `master`. Eram ramos antigos.

## Repos do Milton (sem permissão de escrita)
- LC_MIGRACAO_HOST, LC_MIGRACAO_PRODO (remotos sumiram do GitHub) e LC_TRIBUTACAO (PROJETOS-LC, com
  alterações locais) → copiados para repos privados `lcruan9-code/milton-<nome>` (remote `ruan`).
- LC_EXTRACAO_TABELAS_MIGRACAO: nada local; segue no repo do Milton.

## Cópias do migrador (mesmo repo, branches de backup)
- `_VPS_MIGRADOR/migrador-web-local` → `backup/vps-2026-10-16`
- `migrador-web-local - Copia` (33 commits locais) → `backup/copia-lcweb-xml-2026-10-16`

## Fora do git (não recuperáveis pelo clone)
- `_BACKUPS/` (cópia antiga do migrador), `migrador-web-base-syspdv/portal` (HEAD quebrado),
  pastas `NetBeansProjects/LC_MIGRACAO_HOST|PRODO|SGBR|LC_MIGRAÇÃO_GIT` (.git vazio; as versões
  boas estão em PROJETOS-LC / COWORK) e pastas sem git em `C:\PROJETOS` (ex.: Luna, PYTHON).
- Bancos de clientes (.fdb/.fbk/.sql/BKP*) — nunca foram versionados; não copiar da máquina infectada.

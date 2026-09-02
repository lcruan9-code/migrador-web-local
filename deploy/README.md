# Deploy do Migrador

Portal na **Vercel**, worker **nativo no Windows**, ligados por **Cloudflare Tunnel**.

```
Navegador ─┬─(leve: estados, cidades, status, finalize, cancel)─► Vercel (Next 16)
           │                                                        └─proxy─► worker
           └─(PESADO: chunk, chunk-aux, processar, download)──────► Cloudflare Tunnel
                                                                     └─► worker :8080
```

**Por que o upload não passa pela Vercel:** a função serverless tem teto de
**4,5 MB por corpo**, e o portal envia partes de 50 MB e devolve um `.sql` de
centenas de MB. Essas chamadas vão direto ao worker (que já responde CORS);
as leves seguem no proxy, mantendo o `X-Admin-Senha` fora do navegador.

---

## Arquivos

| Arquivo | O que faz |
|---|---|
| `Publicar-Producao.ps1` | Sobe worker + túnel e republica o portal quando a URL do túnel muda |
| `Instalar-Tarefa.ps1` | Registra o script acima para rodar no logon (+40s) |
| `Instalar-Runner.ps1` | Instala o self-hosted runner do GitHub Actions |
| `../.github/workflows/deploy-worker.yml` | Compila, roda os smokes e reinicia o worker a cada push |
| `estado/` | Logs e URL do túnel da vez — fora do git |
| `deploy-hook.txt` | URL do Deploy Hook da Vercel — **fora do git, trate como segredo** |

---

## O que é automático hoje

| Você muda… | O que acontece no push |
|---|---|
| Portal (`portal/**`) | Vercel publica sozinha (projeto ligado ao repo, Root Directory `portal`, branch `main`) |
| Worker (`worker-java/**`) | Runner compila → roda **todos** os smokes → só então reinicia o worker |

O workflow descobre os smokes varrendo `src` por `*Smoke.java`: um smoke novo
entra no portão sozinho. Se algum falhar, **o worker no ar não é tocado**.

Produção do worker fica em `C:\migrador-worker`, **separada** da cópia de
desenvolvimento — senão o deploy espelharia por cima de trabalho não commitado.
São preservados no deploy: `logs-migracoes/`, `duracoes.json` e
`config-runtime.json` (dados de produção, não voltam ao estado do repositório).

---

## Passo manual 1 — token do runner (vale 1 hora)

1. Abra `https://github.com/lcruan9-code/migrador-web-local/settings/actions/runners`
2. Botão **New self-hosted runner**
3. Escolha **Windows** / **x64**
4. Na seção *Configure*, aparece uma linha assim:

   ```
   ./config.cmd --url https://github.com/lcruan9-code/migrador-web-local --token AXXXXXXXXXXXXXXXXXXXXXXXXX
   ```

   Copie **só o valor depois de `--token`** (começa com `A`, ~29 caracteres).

5. Num **PowerShell como Administrador**:

   ```powershell
   cd "C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\deploy"
   .\Instalar-Runner.ps1 -Token COLE_O_TOKEN_AQUI
   ```

O token expira em 1 hora e só serve para registrar — depois disso o runner usa
credencial própria. Se expirar, gere outro na mesma tela.

Conferir: a mesma página deve listar o runner como **Idle**.

## Passo manual 2 — Deploy Hook da Vercel

Sem domínio, o túnel sorteia hostname novo a cada boot, e como
`NEXT_PUBLIC_WORKER_URL` é inlinada em *build time*, trocar a env não basta:
precisa reconstruir. O hook faz a Vercel construir **a partir do `main`**.

1. `https://vercel.com/ruan-paivas-projects/migrador-web/settings/git`
2. Seção **Deploy Hooks** → nome `boot-tunel`, branch `main` → **Create Hook**
3. Copie a URL gerada e salve em `deploy/deploy-hook.txt` (uma linha, só a URL)

Sem esse arquivo o script cai no `vercel --prod`, que funciona mas envia os
arquivos **locais** — publicando eventual trabalho não commitado.

Isso deixa de ser necessário quando houver domínio: o túnel vira nomeado, o
hostname fica fixo e não há mais redeploy por boot.

---

## O que sobe sozinho no logon

| Item | Como |
|---|---|
| Worker + túnel + republicação na Vercel | Tarefa `Migrador Web - Publicar` (+40s) |
| Runner do GitHub Actions | Tarefa `Migrador Web - Runner` (+30s) |
| Worker (sob demanda, usado pelas outras) | Tarefa `Migrador Web - Worker` |
| **Docker Desktop** | `AutoStart` no próprio Docker (`%APPDATA%\Docker\settings-store.json`) |

O Docker usa o mecanismo **dele**, não uma tarefa nossa — duas formas de subir o
mesmo app abririam duas instâncias. Backup do arquivo original ao lado, como
`settings-store.json.bak-antes-autostart`.

**Por que o Docker importa:** o worker sobe containers para montar as origens
PostgreSQL, SQL Server, MySQL dump e Mongo. Sem ele, esses sistemas falham no
passo de preparar a origem. Firebird e Excel **não** dependem de Docker — o
Firebird roda embedded a partir de `worker-java/FIREBIRD/`.

O engine leva ~1 min para responder depois do logon. Como ele só é exigido no
meio de uma migração, essa demora não atrapalha.

## Operação

```powershell
# rodar o ciclo na mão
.\Publicar-Producao.ps1

# só subir worker + túnel, sem tocar na Vercel
.\Publicar-Producao.ps1 -SemDeploy

# republicar mesmo sem mudança de URL
.\Publicar-Producao.ps1 -Forcar

# testar a tarefa de logon sem reiniciar
Start-ScheduledTask -TaskName 'Migrador Web - Publicar'
```

Log de tudo: `estado/publicar.log`.

---

## Armadilhas do CI já pagas

- **O runner mata a árvore de processos do job.** Subindo o worker com
  `Start-Process` de dentro do job, o `/health` passava, o job fechava **verde**
  e o worker morria logo depois — deploy "com sucesso" e serviço fora do ar. Por
  isso o worker sobe pela tarefa `Migrador Web - Worker`, via `schtasks /Run`.
- **Label com caixa diferente prende o job.** O runner se auto-rotula `Windows`
  (W maiúsculo); o `runs-on` pedia `windows` e o job ficou 7 min em *queued* com
  o runner **online e ocioso**. Nenhum log da máquina mostrava isso — só
  `gh api repos/<owner>/<repo>/actions/runners`. O `runs-on` agora é
  `[self-hosted, migrador]`, sem label de SO.
- **Runner como serviço não sobe.** Com `--runasservice` (conta `SERVIÇO DE
  REDE`) dá erro **1068** sem dependência configurada. E mesmo que subisse, essa
  conta não alcança o pipe do Docker Desktop, então as origens Postgres/SQL
  Server quebrariam. Roda por tarefa de logon, no seu contexto.
- **`build.bat` tinha caminho absoluto do dev** — no runner compilaria os fontes
  da sua máquina em vez do commit. E a checagem de erro vinha **depois** do
  `del sources.txt`, então lia o resultado do `del`: compilação quebrada passava
  como sucesso. Ambos corrigidos; hoje é ancorado em `%~dp0`.

## Armadilhas já pagas

- **DNS:** com `1.1.1.1` a máquina levou >5 min para enxergar um hostname
  `trycloudflare.com` recém-criado, enquanto `8.8.8.8` via na hora. O DNS do
  Wi-Fi foi trocado para `8.8.8.8`. O script tolera o caso: se o resolvedor
  local falhar mas um público tiver o registro, publica com aviso.
- **PowerShell 5.1:** com `$ErrorActionPreference='Stop'`, qualquer linha que um
  `.exe` escreva em *stderr* vira erro **terminante** — mesmo com exit code 0.
  O Vercel CLI escreve progresso em stderr; por isso toda chamada passa pela
  função `Vercel` com o preference relaxado, julgando por `$LASTEXITCODE`.
- **Caminho com espaços:** `Start-Process -ArgumentList` não cita argumentos, e
  `--logfile "...\NETBENAS - COWORK\..."` chegava picado no cloudflared. Por isso
  usamos `-RedirectStandardOutput/-RedirectStandardError`.
- **`bin/` no `.gitignore` é ancorado** (`/worker-java/bin/`): um `bin/` genérico
  apagaria `worker-java/FIREBIRD/*/bin`, que são os binários do Firebird
  embedded e precisam continuar versionados.
- **Tarefa oculta engole `throw`:** o script tem um `trap` que grava a falha no
  log; sem ele o log ficava truncado no último passo que deu certo.

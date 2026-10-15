# =============================================================================
#  Publicar-Producao.ps1 - sobe o back local e reaponta o front da Vercel nele.
#
#  ATENCAO: arquivo em ASCII puro (sem acentos), pela mesma razao do START_ALL.bat.
#
#  O QUE FAZ, NESTA ORDEM:
#    1. Garante o worker Java respondendo em http://localhost:8080
#    2. Garante um tunel Cloudflare apontando para ele e captura a URL publica
#    3. Se a URL mudou desde a ultima vez, atualiza as envs na Vercel e
#       republica o portal (o redeploy e' obrigatorio: NEXT_PUBLIC_WORKER_URL
#       e' inlinada em BUILD TIME, entao trocar a env sozinha nao adianta)
#
#  POR QUE A URL MUDA: sem dominio proprio usamos "quick tunnel", que sorteia
#  um hostname *.trycloudflare.com novo a cada execucao. Com um dominio na
#  Cloudflare isso vira um tunel nomeado com hostname fixo e este script passa
#  a nunca precisar republicar.
#
#  USO:
#    powershell -ExecutionPolicy Bypass -File deploy\Publicar-Producao.ps1
#    ... -Forcar      republica mesmo que a URL nao tenha mudado
#    ... -SemDeploy   sobe worker + tunel e mostra a URL, sem tocar na Vercel
# =============================================================================
param(
    [switch]$Forcar,
    [switch]$SemDeploy
)

$ErrorActionPreference = 'Stop'

$Raiz        = Split-Path -Parent $PSScriptRoot

# O worker de PRODUCAO nao e' a copia de desenvolvimento. Nesta maquina o Ruan
# desenvolve neste repositorio e o deploy (workflow do runner) espelha para
# MIGRADOR_HOME; se este script subisse a copia de dev, teriamos DOIS workers
# diferentes disputando a porta 8080 - o que voce testa nao seria o que foi
# publicado. Cai na copia de dev so' enquanto a producao ainda nao existe.
$PastaProducao = if ($env:MIGRADOR_HOME) { $env:MIGRADOR_HOME } else { 'C:\migrador-worker' }
$PastaWorker   = if (Test-Path (Join-Path $PastaProducao 'run_worker.bat')) {
                     $PastaProducao
                 } else {
                     Join-Path $Raiz 'worker-java'
                 }
$PastaPortal = Join-Path $Raiz 'portal'
$PastaEstado = Join-Path $PSScriptRoot 'estado'
$LogTunel    = Join-Path $PastaEstado 'cloudflared.log'
$LogScript   = Join-Path $PastaEstado 'publicar.log'
$ArqUrl      = Join-Path $PastaEstado 'url-atual.txt'
$ArqHook     = Join-Path $PSScriptRoot 'deploy-hook.txt'   # fora do git (ver .gitignore)
# Dominio publico do portal. Usado so' para conferir, no fim, se o site que acabou de
# subir realmente alcanca o worker.
$UrlSite     = if ($env:MIGRADOR_URL_SITE) { $env:MIGRADOR_URL_SITE } else { 'https://migrador-web-delta.vercel.app' }

$Cloudflared = 'C:\Program Files (x86)\cloudflared\cloudflared.exe'
$VercelCmd   = Join-Path $env:APPDATA 'npm\vercel.cmd'

New-Item -ItemType Directory -Path $PastaEstado -Force | Out-Null

function Escrever($texto) {
    $linha = "[{0}] {1}" -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss'), $texto
    Write-Output $linha
    Add-Content -Path $LogScript -Value $linha -Encoding utf8
}

function PortaEmUso([int]$porta) {
    $null -ne (Get-NetTCPConnection -LocalPort $porta -State Listen -ErrorAction SilentlyContinue)
}

Escrever '=== Publicar-Producao iniciado ==='

# Sob a Tarefa Agendada a janela e' oculta e o stderr se perde: sem isto, um
# `throw` mataria o script deixando o log truncado no ultimo passo que deu certo
# (foi exatamente o que aconteceu na primeira execucao pela tarefa).
trap {
    $msg = $_.Exception.Message
    $linha = $_.InvocationInfo.ScriptLineNumber
    Escrever "FALHOU (linha $linha): $msg"
    exit 1
}

# --- 1. Worker Java -----------------------------------------------------------
if (PortaEmUso 8080) {
    Escrever 'Worker ja estava de pe na 8080.'
} else {
    $bat = Join-Path $PastaWorker 'run_worker.bat'
    if (-not (Test-Path $bat)) { throw "run_worker.bat nao encontrado em $PastaWorker" }
    Escrever 'Subindo o worker Java...'

    # Caminho unico de subida: a tarefa 'Migrador Web - Worker'. O workflow do
    # runner e' obrigado a usar tarefa (o runner mata a arvore do job ao final),
    # entao este script usa a mesma - assim so existe UMA forma de subir o
    # worker, e ela e' a que o deploy exercita. Sem a tarefa, cai no Start-Process.
    $temTarefa = $null -ne (Get-ScheduledTask -TaskName 'Migrador Web - Worker' -ErrorAction SilentlyContinue)
    if ($temTarefa) {
        Start-ScheduledTask -TaskName 'Migrador Web - Worker'
    } else {
        Escrever "AVISO: tarefa 'Migrador Web - Worker' nao existe - rode deploy\Instalar-Tarefa.ps1."
        Start-Process -FilePath 'cmd.exe' -ArgumentList '/c', "`"$bat`"" `
                      -WorkingDirectory $PastaWorker -WindowStyle Minimized
    }

    $pronto = $false
    foreach ($i in 1..60) {
        Start-Sleep -Seconds 2
        if (PortaEmUso 8080) { $pronto = $true; break }
    }
    if (-not $pronto) { throw 'Worker nao respondeu na porta 8080 em 120s.' }
    Escrever 'Worker respondendo na 8080.'
}

# Confirma que e' de fato o AppWorker, e nao outra coisa ocupando a porta.
try {
    $saude = Invoke-RestMethod -Uri 'http://127.0.0.1:8080/health' -TimeoutSec 15
    Escrever ("Health local OK (build {0})." -f $saude.build)
} catch {
    throw "Porta 8080 ocupada, mas /health nao respondeu: $($_.Exception.Message)"
}

# --- 2. Tunel Cloudflare ------------------------------------------------------
# O cloudflared imprime o banner com a URL no stderr; o stdout fica para o resto.
# Nao usamos --logfile porque o caminho do projeto tem espacos e o Start-Process
# nao cita argumentos - o cloudflared receberia o caminho picado e nao gravaria nada.
$LogTunelErr = "$LogTunel.err"

function UrlDoLog {
    # ARMADILHA MEDIDA EM 2026-09-11: quando o cloudflared NAO consegue criar o tunel,
    # ele imprime a propria API dele dentro da mensagem de erro:
    #   failed to request quick Tunnel: Post "https://api.trycloudflare.com/tunnel": ...
    # O padrao antigo ('https://[a-z0-9-]+\.trycloudflare\.com') casava com esse
    # 'api.trycloudflare.com'. Resultado no dia: o worker estava de pe, o log dizia
    # "Tunel no ar: https://api.trycloudflare.com", a Vercel foi publicada apontando
    # para ali e o site ficou "Servidor offline" — com tudo verde no log. Uma falha
    # de tunel se disfarcava de sucesso.
    #
    # O hostname de quick tunnel e' sempre varias palavras separadas por hifen
    # (ex.: indicators-doctors-camps-succeed). O 'api' e' o endpoint de controle e
    # nao tem hifen nenhum. Exigir ao menos um hifen separa os dois casos, e o
    # (?!api\.) deixa a intencao explicita para quem ler depois.
    $achado = $null
    foreach ($arq in @($LogTunel, $LogTunelErr)) {
        if (-not (Test-Path $arq)) { continue }
        $m = Select-String -Path $arq -Pattern 'https://(?!api\.)[a-z0-9]+(-[a-z0-9]+)+\.trycloudflare\.com' -AllMatches |
             Select-Object -Last 1
        if ($m) { $achado = $m.Matches[-1].Value }
    }
    return $achado
}

$tunelVivo = $null -ne (Get-Process -Name 'cloudflared' -ErrorAction SilentlyContinue)
$url = if ($tunelVivo) { UrlDoLog } else { $null }

if ($tunelVivo -and $url) {
    Escrever "Tunel ja estava no ar: $url"
} else {
    if ($tunelVivo) {
        Escrever 'cloudflared rodando mas sem URL no log - reiniciando o tunel.'
        Get-Process -Name 'cloudflared' -ErrorAction SilentlyContinue | Stop-Process -Force
        Start-Sleep -Seconds 2
    }
    if (-not (Test-Path $Cloudflared)) { throw "cloudflared nao encontrado em $Cloudflared" }

    Remove-Item $LogTunel, $LogTunelErr -Force -ErrorAction SilentlyContinue
    Escrever 'Abrindo o tunel Cloudflare...'
    # --protocol http2 NAO e' preferencia: o padrao (QUIC, sobre UDP) derruba
    # download grande. Em 15/10/2026 o .sql de uma migracao matou o tunel com
    # "failed to accept QUIC stream: timeout: no recent network activity", e ele
    # reconectou 3x em 1 minuto - para quem estava no site, o servidor "caiu".
    # O worker nunca parou; quem caiu foi o transporte. HTTP/2 vai sobre TCP e
    # aguenta transferencia longa.
    Start-Process -FilePath $Cloudflared `
        -ArgumentList 'tunnel', '--url', 'http://localhost:8080', '--no-autoupdate',
                      '--protocol', 'http2' `
        -WindowStyle Hidden `
        -RedirectStandardOutput $LogTunel -RedirectStandardError $LogTunelErr

    foreach ($i in 1..40) {
        Start-Sleep -Seconds 2
        $url = UrlDoLog
        if ($url) { break }
    }
    if (-not $url) { throw "Tunel nao publicou uma URL em 80s. Veja $LogTunel" }
    Escrever "Tunel no ar: $url"
}

# Confirma que o worker responde ATRAVES do tunel.
#
# ARMADILHA MEDIDA EM 2026-09-02: o hostname *.trycloudflare.com recem-criado
# pode demorar MUITO para aparecer no 1.1.1.1 (o resolvedor desta maquina) mesmo
# ja estando publicado no 8.8.8.8/9.9.9.9 - medimos mais de 5 minutos sem
# registro A. O tunel esta no ar para o mundo; quem esta cego e' o resolvedor
# local. Por isso: se a checagem local falhar mas um resolvedor publico tiver o
# registro, seguimos com AVISO em vez de abortar a publicacao.
$host_ = ([Uri]$url).Host

function ResolvePublico {
    foreach ($srv in @('8.8.8.8', '9.9.9.9')) {
        $a = Resolve-DnsName -Name $host_ -Type A -Server $srv -ErrorAction SilentlyContinue |
             Where-Object IPAddress
        if ($a) { return ($a.IPAddress -join ', ') }
    }
    return $null
}

Clear-DnsClientCache -ErrorAction SilentlyContinue

# ANTES de tentar o /health: esta maquina consegue sequer RESOLVER o nome?
#
# Em 21/09/2026 a reconexao levou 4min20 e o Ruan concluiu, com razao, que o .bat tinha
# travado. Tres desses minutos foram as 18 tentativas abaixo batendo num nome que o
# resolvedor local desta maquina nao conhece - 18 fracassos garantidos antes de o script
# perguntar ao resolvedor publico e seguir em frente.
#
# A janela curta existe porque tunel recem-criado leva alguns segundos para propagar: o
# que se quer separar e' "ainda nao propagou" de "este resolvedor nunca vai saber".
$resolveLocal = $false
foreach ($i in 1..4) {                        # ~20s, so' para dar tempo de propagar
    if (Resolve-DnsName -Name $host_ -Type A -ErrorAction SilentlyContinue | Where-Object IPAddress) {
        $resolveLocal = $true; break
    }
    Start-Sleep -Seconds 5
}

$okTunel = $false
if ($resolveLocal) {
    foreach ($i in 1..18) {                   # ~3 min de janela
        try {
            $r = Invoke-RestMethod -Uri "$url/health" -TimeoutSec 10
            if ($r.ok) { $okTunel = $true; break }
        } catch { }
        Start-Sleep -Seconds 10
    }
} else {
    Escrever "DNS local nao resolve $host_ - pulando o teste pelo tunel (seriam 3 min de espera inutil)."
}

if ($okTunel) {
    Escrever 'Health pelo tunel OK.'
} else {
    $ips = ResolvePublico
    if ($ips) {
        Escrever "AVISO: esta maquina nao alcanca $host_ (DNS local sem registro A),"
        Escrever "       mas resolvedor publico responde ($ips) - o tunel esta no ar."
        Escrever '       Seguindo com a publicacao. Para testar do proprio PC, troque o DNS para 8.8.8.8.'
    } else {
        throw "O tunel subiu mas $url/health nao respondeu, e nenhum resolvedor publico conhece $host_."
    }
}

if ($SemDeploy) {
    Escrever 'SemDeploy: parando aqui, Vercel intocada.'
    Escrever "URL do worker: $url"
    exit 0
}

# --- 3. Vercel ----------------------------------------------------------------
$urlAnterior = if (Test-Path $ArqUrl) { (Get-Content $ArqUrl -Raw).Trim() } else { '' }

if ($url -eq $urlAnterior -and -not $Forcar) {
    Escrever 'URL inalterada desde a ultima publicacao - nada a fazer na Vercel.'
    Escrever '=== Concluido ==='
    exit 0
}

if (-not (Test-Path $VercelCmd)) { throw "Vercel CLI nao encontrado em $VercelCmd" }

# ARMADILHA DO POWERSHELL 5.1: com $ErrorActionPreference='Stop', qualquer linha
# que um .exe escreva em stderr vira um ErrorRecord TERMINANTE (NativeCommandError)
# - mesmo quando o processo sai com codigo 0. O Vercel CLI escreve progresso em
# stderr o tempo todo, entao chamar o CLI direto mata o script em silencio.
# Por isso todo acesso ao CLI passa por aqui, com o preference relaxado, e o
# sucesso e' julgado por $LASTEXITCODE - nunca por stderr.
function Vercel {
    param([Parameter(Mandatory)][string[]]$Argumentos, [string]$Entrada)

    $antes = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        if ($PSBoundParameters.ContainsKey('Entrada')) {
            $saida = $Entrada | & $VercelCmd @Argumentos 2>&1
        } else {
            $saida = & $VercelCmd @Argumentos 2>&1
        }
        return [pscustomobject]@{
            Codigo = $LASTEXITCODE
            Saida  = (($saida | ForEach-Object { $_.ToString() }) -join [Environment]::NewLine)
        }
    } finally {
        $ErrorActionPreference = $antes
    }
}

Escrever "URL mudou ('$urlAnterior' -> '$url'). Atualizando a Vercel..."
Push-Location $PastaPortal
try {
    # So' 'production': e' o unico ambiente que o `vercel --prod` le, e cada
    # chamada do CLI custa ~10s de boot. 'development' de proposito fica de fora,
    # senao um `vercel env pull` mandaria o dev local para o tunel em vez do
    # localhost (no dev a env vazia = mesmo dominio, que e' o certo).
    foreach ($nome in @('NEXT_PUBLIC_WORKER_URL', 'WORKER_URL')) {
        # O valor vai por --value, NAO por stdin. A CLI 54 entra em modo
        # nao-interativo sozinha quando detecta que nao ha' um humano no terminal,
        # e ai' ela IGNORA o stdin: gravava a variavel VAZIA e saia com codigo 0.
        # Em 17/09/2026 isso derrubou o site por ~10 minutos - o getWorkerUrl caiu
        # no fallback http://127.0.0.1:8080, que na Vercel nao existe, e toda rota
        # que fala com o worker passou a dar 500 com o deploy marcado "Concluido".
        # --force dispensa o rm anterior (que tambem escondia falha em Out-Null).
        $add = Vercel -Argumentos @('env', 'add', $nome, 'production', '--value', $url, '--force', '--yes')
        if ($add.Codigo -ne 0) { throw "vercel env add $nome falhou (exit $($add.Codigo)): $($add.Saida)" }
        Escrever "  env $nome atualizada em production."
    }

    # O redeploy e' obrigatorio porque NEXT_PUBLIC_* e' inlinada no build.
    #
    # Caminho preferido: Deploy Hook. Ele manda a Vercel construir A PARTIR DO GIT
    # (main), coerente com "git e' a fonte da verdade" - enquanto `vercel --prod`
    # empacotaria os arquivos LOCAIS, publicando eventual trabalho nao commitado.
    # A URL do hook fica em deploy/deploy-hook.txt (fora do git). Sem ela, caimos
    # no CLI para nao travar o boot.
    if (Test-Path $ArqHook) {
        $hook = (Get-Content $ArqHook -Raw).Trim()
        Escrever 'Republicando pelo Deploy Hook (build a partir do main)...'
        $resp = Invoke-RestMethod -Uri $hook -Method Post -TimeoutSec 60
        Escrever "  disparado (job $($resp.job.id)). A Vercel constroi em segundo plano."
    } else {
        # Sem hook, criamos o deployment pela API pedindo build DO GIT (ref main).
        #
        # Por que nao `vercel --prod`: o projeto tem Root Directory = "portal"
        # (obrigatorio para o deploy por git achar o package.json), e o CLI roda
        # de dentro de portal/ e SOMA o root -> tenta "portal\portal" e falha.
        # As duas configuracoes sao incompativeis. Alem disso o CLI empacotaria
        # arquivos LOCAIS, incoerente com git sendo a fonte da verdade.
        Escrever 'Republicando pela API da Vercel (build a partir do main)...'

        $proj = Get-Content (Join-Path $PastaPortal '.vercel\project.json') -Raw | ConvertFrom-Json
        $auth = Get-Content (Join-Path $env:APPDATA 'xdg.data\com.vercel.cli\auth.json') -Raw | ConvertFrom-Json
        $h = @{ Authorization = "Bearer $($auth.token)"; 'Content-Type' = 'application/json' }
        $qs = "teamId=$($proj.orgId)"

        $info = Invoke-RestMethod -Uri "https://api.vercel.com/v9/projects/$($proj.projectId)?$qs" -Headers $h -TimeoutSec 60
        if (-not $info.link.repoId) { throw 'O projeto da Vercel nao esta ligado a um repositorio git.' }

        $corpo = @{
            name      = $proj.projectName
            target    = 'production'
            gitSource = @{ type = 'github'; repoId = $info.link.repoId; ref = 'main' }
        } | ConvertTo-Json -Depth 5

        $dep = Invoke-RestMethod -Uri "https://api.vercel.com/v13/deployments?$qs" -Headers $h `
               -Method Post -Body $corpo -TimeoutSec 120
        Escrever "  deployment $($dep.id) criado ($($dep.url))."

        # Espera ficar READY: publicar e ir embora esconderia um build quebrado.
        $estado = $dep.readyState
        foreach ($i in 1..60) {
            Start-Sleep -Seconds 10
            $d = Invoke-RestMethod -Uri "https://api.vercel.com/v13/deployments/$($dep.id)?$qs" -Headers $h -TimeoutSec 60
            $estado = $d.readyState
            if ($estado -in @('READY', 'ERROR', 'CANCELED')) { break }
        }
        if ($estado -ne 'READY') { throw "Deployment terminou como $estado (esperado READY)." }
        Escrever '  deployment READY.'
    }

    # READY so' diz que o BUILD passou. Nao diz que o site consegue falar com o
    # worker - e' justamente onde a env vazia se escondia. Esta chamada e' a
    # unica prova de que a publicacao serviu para alguma coisa: /api/estados
    # roda no servidor da Vercel e so' responde se o WORKER_URL estiver certo.
    Escrever 'Conferindo se o site alcanca o worker...'
    $siteOk = $false
    foreach ($i in 1..6) {
        try {
            $r = Invoke-WebRequest -Uri "$UrlSite/api/estados" -TimeoutSec 25 -UseBasicParsing
            if ($r.StatusCode -eq 200 -and $r.Content -match '"uf"') { $siteOk = $true; break }
        } catch { }
        Start-Sleep -Seconds 5
    }
    if (-not $siteOk) {
        throw "O deployment ficou READY, mas $UrlSite/api/estados nao respondeu com a lista de estados. " +
              "O site esta no ar sem conseguir falar com o worker - confira NEXT_PUBLIC_WORKER_URL/WORKER_URL."
    }
    Escrever '  site respondendo com dados do worker.'

    Set-Content -Path $ArqUrl -Value $url -Encoding ascii
    Escrever 'Portal republicado apontando para a URL nova.'
} finally {
    Pop-Location
}

Escrever '=== Concluido ==='

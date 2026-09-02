# =============================================================================
#  Instalar-Runner.ps1 - instala o self-hosted runner do GitHub Actions.
#
#  ATENCAO: arquivo em ASCII puro (sem acentos).
#
#  Por que self-hosted: todo o acesso ao worker e' por Cloudflare Tunnel, ou
#  seja, NAO ha porta aberta no servidor. Um runner da nuvem nao teria como
#  entrar por SSH. O self-hosted conecta de dentro para fora.
#
#  O QUE FAZ:
#    1. Baixa a versao mais recente do runner (Windows x64)
#    2. Semeia a pasta de PRODUCAO do worker (separada da copia de dev)
#    3. Registra o runner no repositorio com as labels que o workflow espera
#    4. Cria uma TAREFA AGENDADA que sobe o runner no logon
#
#  POR QUE TAREFA E NAO SERVICO (medido em 2026-09-02): instalado como servico
#  na conta "SERVICO DE REDE" (padrao do --runasservice), o runner nao inicia -
#  erro 1068, sem dependencia nenhuma configurada. Rodando como o usuario ele
#  conecta e pega job normalmente. E ainda que o servico subisse, "SERVICO DE
#  REDE" nao alcanca o pipe do Docker Desktop (que e' do usuario), entao as
#  origens Postgres/SQL Server quebrariam no deploy. A tarefa no logon roda no
#  contexto certo e nao exige a senha do Windows.
#
#  PRECISA DE: PowerShell ELEVADO (o passo do servico exige) e um token de
#  registro, que vale 1 hora - veja o README ao lado.
#
#  USO (PowerShell como Administrador):
#    .\Instalar-Runner.ps1 -Token AXXXXXXXXXXXXXXXXXXXXXXXXX
#    ... -Producao 'D:\migrador-worker'   muda a pasta de producao
#    ... -Remover                         desinstala o servico e o runner
# =============================================================================
param(
    [string]$Token,
    [string]$Producao = 'C:\migrador-worker',
    [string]$PastaRunner = 'C:\actions-runner-migrador',
    [string]$Repo = 'https://github.com/lcruan9-code/migrador-web-local',
    [switch]$Remover
)

$ErrorActionPreference = 'Stop'

function Elevado {
    ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()
    ).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
}
if (-not (Elevado)) { throw 'Rode este script num PowerShell ABERTO COMO ADMINISTRADOR.' }

if ($Remover) {
    Push-Location $PastaRunner
    try {
        & .\svc.cmd stop
        & .\svc.cmd uninstall
        Write-Output 'Servico removido. Para desregistrar do GitHub: .\config.cmd remove --token <TOKEN>'
    } finally { Pop-Location }
    exit 0
}

if (-not $Token) { throw 'Faltou -Token. Pegue em Settings > Actions > Runners > New self-hosted runner.' }

$Raiz        = Split-Path -Parent $PSScriptRoot
$WorkerDev   = Join-Path $Raiz 'worker-java'

# --- 1. Baixar o runner -------------------------------------------------------
if (Test-Path (Join-Path $PastaRunner 'config.cmd')) {
    Write-Output "Runner ja baixado em $PastaRunner."
} else {
    New-Item -ItemType Directory -Path $PastaRunner -Force | Out-Null
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

    $rel = Invoke-RestMethod 'https://api.github.com/repos/actions/runner/releases/latest' `
           -Headers @{ 'User-Agent' = 'migrador-setup' }
    $versao = $rel.tag_name.TrimStart('v')
    $arq    = "actions-runner-win-x64-$versao.zip"
    $urlZip = "https://github.com/actions/runner/releases/download/v$versao/$arq"
    $zip    = Join-Path $PastaRunner $arq

    Write-Output "Baixando runner $versao ..."
    Invoke-WebRequest -Uri $urlZip -OutFile $zip -UseBasicParsing
    Expand-Archive -Path $zip -DestinationPath $PastaRunner -Force
    Remove-Item $zip -Force
    Write-Output 'Runner extraido.'
}

# --- 2. Semear a pasta de producao -------------------------------------------
# A producao e' SEPARADA da copia de desenvolvimento: nesta maquina o Ruan
# desenvolve no mesmo repositorio, e o deploy espelhando por cima apagaria
# trabalho ainda nao commitado.
if (Test-Path (Join-Path $Producao 'run_worker.bat')) {
    Write-Output "Pasta de producao ja existe em $Producao."
} else {
    Write-Output "Semeando a producao em $Producao (copia do worker atual)..."
    New-Item -ItemType Directory -Path $Producao -Force | Out-Null
    robocopy $WorkerDev $Producao /E /XD logs-migracoes tmp /NFL /NDL /NJH /NJS /NP | Out-Null
    if ($LASTEXITCODE -ge 8) { throw "robocopy falhou ao semear (exit $LASTEXITCODE)" }
    $global:LASTEXITCODE = 0
    New-Item -ItemType Directory -Path (Join-Path $Producao 'logs-migracoes') -Force | Out-Null
    Write-Output 'Producao semeada.'
}

# O runner le variaveis de ambiente do arquivo .env da propria pasta.
Set-Content -Path (Join-Path $PastaRunner '.env') -Value "MIGRADOR_HOME=$Producao" -Encoding ascii
Write-Output "MIGRADOR_HOME=$Producao gravada no .env do runner."

# --- 3. Registrar -------------------------------------------------------------
Push-Location $PastaRunner
try {
    if (Test-Path '.runner') {
        Write-Output 'Runner ja registrado - pulando a configuracao.'
    } else {
        Write-Output 'Registrando no repositorio...'
        # As labels TEM que bater com o runs-on do workflow:
        #   runs-on: [self-hosted, windows, migrador]
        # SEM --runasservice de proposito (ver cabecalho).
        & .\config.cmd --unattended --replace `
            --url $Repo --token $Token `
            --name "migrador-$env:COMPUTERNAME" `
            --labels 'windows,migrador' `
            --work '_work'
        if ($LASTEXITCODE -ne 0) { throw "config.cmd falhou (exit $LASTEXITCODE)" }
    }
} finally { Pop-Location }

# --- 4. Tarefa de logon -------------------------------------------------------
$NomeTarefa = 'Migrador Web - Runner'
$runCmd = Join-Path $PastaRunner 'run.cmd'

# Caminho COMPLETO de proposito: esta maquina tem NoDefaultCurrentDirectoryInExePath=1,
# entao o cmd nao acha 'run.cmd' pelo diretorio atual.
$acao = New-ScheduledTaskAction -Execute 'cmd.exe' -Argument "/c `"$runCmd`"" `
        -WorkingDirectory $PastaRunner

$gatilho = New-ScheduledTaskTrigger -AtLogOn -User $env:USERNAME
$gatilho.Delay = 'PT30S'

# O runner e' um processo que fica escutando: sem limite de tempo, e reinicia
# sozinho se cair.
$config = New-ScheduledTaskSettingsSet -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries `
          -StartWhenAvailable -ExecutionTimeLimit ([TimeSpan]::Zero) `
          -RestartCount 3 -RestartInterval (New-TimeSpan -Minutes 1)

Register-ScheduledTask -TaskName $NomeTarefa -Action $acao -Trigger $gatilho `
    -Settings $config -Description 'GitHub Actions self-hosted runner do migrador.' `
    -Force | Out-Null

Start-ScheduledTask -TaskName $NomeTarefa

Write-Output ''
Write-Output "Runner registrado e ligado a tarefa '$NomeTarefa' (logon, +30s)."
Write-Output "  Pasta do runner : $PastaRunner"
Write-Output "  Producao        : $Producao"
Write-Output '  Conferir        : GitHub > Settings > Actions > Runners (deve aparecer "Idle")'

# =============================================================================
#  Instalar-Tarefa.ps1 - registra o Publicar-Producao.ps1 para rodar no logon.
#
#  ATENCAO: arquivo em ASCII puro (sem acentos).
#
#  Por que NO LOGON e nao no boot: o Vercel CLI le o token de dentro do perfil
#  do usuario, e uma tarefa "ao iniciar o sistema" rodaria antes de o perfil
#  estar montado (ou exigiria guardar a senha do Windows na tarefa). No logon
#  resolve os dois, ao custo de precisar que alguem entre na sessao.
#
#  Espera 40s depois do logon para a rede estar de pe antes de abrir o tunel.
#
#  USO:
#    powershell -ExecutionPolicy Bypass -File deploy\Instalar-Tarefa.ps1
#    ... -Remover     desinstala a tarefa
# =============================================================================
param([switch]$Remover, [string]$Producao = 'C:\migrador-worker')

$ErrorActionPreference = 'Stop'

$NomeTarefa  = 'Migrador Web - Publicar'
$NomeWorker  = 'Migrador Web - Worker'
$Script      = Join-Path $PSScriptRoot 'Publicar-Producao.ps1'

if ($Remover) {
    foreach ($t in @($NomeTarefa, $NomeWorker)) {
        Unregister-ScheduledTask -TaskName $t -Confirm:$false -ErrorAction SilentlyContinue
        Write-Output "Tarefa '$t' removida."
    }
    exit 0
}

if (-not (Test-Path $Script)) { throw "Nao achei $Script" }

$acao = New-ScheduledTaskAction -Execute 'powershell.exe' `
    -Argument ('-ExecutionPolicy Bypass -WindowStyle Hidden -NonInteractive -File "{0}"' -f $Script) `
    -WorkingDirectory $PSScriptRoot

$gatilho = New-ScheduledTaskTrigger -AtLogOn -User $env:USERNAME
$gatilho.Delay = 'PT40S'

# ExecutionTimeLimit alto: o deploy da Vercel pode passar de 5 min.
# RestartCount cobre o caso de a rede ainda nao estar pronta no primeiro tiro.
$config = New-ScheduledTaskSettingsSet `
    -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries `
    -StartWhenAvailable `
    -ExecutionTimeLimit (New-TimeSpan -Minutes 30) `
    -RestartCount 2 -RestartInterval (New-TimeSpan -Minutes 2)

Register-ScheduledTask -TaskName $NomeTarefa -Action $acao -Trigger $gatilho `
    -Settings $config -Description 'Sobe worker + tunel Cloudflare e reaponta o portal da Vercel.' `
    -Force | Out-Null

# --- Tarefa que SOBE O WORKER (sem gatilho: disparada sob demanda) ------------
#
# Por que existir: o workflow do runner precisa reiniciar o worker, mas o runner
# MATA A ARVORE DE PROCESSOS do job quando ele termina. Subindo o worker de
# dentro do job, o /health passava, o job fechava verde e o worker morria junto -
# deploy "com sucesso" e servico fora do ar. Disparada por schtasks, a tarefa
# roda sob o Agendador, fora dessa arvore.
#
# Tambem e' o caminho unico usado pelo Publicar-Producao.ps1, para so existir uma
# forma de subir o worker.
$acaoWorker = New-ScheduledTaskAction -Execute 'cmd.exe' `
    -Argument ('/c "{0}"' -f (Join-Path $Producao 'run_worker.bat')) `
    -WorkingDirectory $Producao

$cfgWorker = New-ScheduledTaskSettingsSet -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries `
             -StartWhenAvailable -ExecutionTimeLimit ([TimeSpan]::Zero) `
             -MultipleInstances IgnoreNew

Register-ScheduledTask -TaskName $NomeWorker -Action $acaoWorker `
    -Settings $cfgWorker -Description 'Sobe o worker Java do migrador (producao).' `
    -Force | Out-Null

Write-Output "Tarefa '$NomeWorker' registrada (sob demanda, worker de $Producao)."
Write-Output "Tarefa '$NomeTarefa' registrada (logon de $env:USERNAME, +40s)."
Write-Output "Testar sem reiniciar:  Start-ScheduledTask -TaskName '$NomeTarefa'"
Write-Output "Acompanhar:            deploy\estado\publicar.log"

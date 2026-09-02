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
param([switch]$Remover)

$ErrorActionPreference = 'Stop'

$NomeTarefa = 'Migrador Web - Publicar'
$Script     = Join-Path $PSScriptRoot 'Publicar-Producao.ps1'

if ($Remover) {
    Unregister-ScheduledTask -TaskName $NomeTarefa -Confirm:$false -ErrorAction SilentlyContinue
    Write-Output "Tarefa '$NomeTarefa' removida."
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

Write-Output "Tarefa '$NomeTarefa' registrada (logon de $env:USERNAME, +40s)."
Write-Output "Testar sem reiniciar:  Start-ScheduledTask -TaskName '$NomeTarefa'"
Write-Output "Acompanhar:            deploy\estado\publicar.log"

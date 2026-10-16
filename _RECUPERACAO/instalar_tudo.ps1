# Reinstala o ambiente na maquina NOVA (ja formatada). Rodar no PowerShell como administrador:
#   Set-ExecutionPolicy -Scope Process Bypass; .\instalar_tudo.ps1
# Etapas: 1) programas via winget  2) clona todos os repos  3) baixa deps que nunca estiveram no Git
#         4) restaura config + memorias do Claude.  Pode rodar de novo: o que ja existe e pulado.
$ErrorActionPreference = 'Continue'
$Projetos = 'C:\PROJETOS'
$Kit = Join-Path $Projetos 'Ruan\NETBENAS - COWORK\migrador-web-local\_RECUPERACAO'

# ---- 1) Programas (mesmas versoes da maquina antiga) ----
$pacotes = @(
  'Git.Git', 'GitHub.cli', '7zip.7zip',
  'EclipseAdoptium.Temurin.8.JDK',    # projetos NetBeans antigos (Java 8)
  'EclipseAdoptium.Temurin.17.JDK',   # worker-java do migrador
  'EclipseAdoptium.Temurin.21.JDK',
  'OpenJS.NodeJS.LTS',                # era Node 24
  'Python.Python.3.14',
  'Apache.NetBeans', 'Microsoft.VisualStudioCode',
  'PostgreSQL.PostgreSQL.17', 'Docker.DockerDesktop', 'Anthropic.Claude'
)
foreach ($p in $pacotes) {
  Write-Host "== $p"
  winget install --id $p -e --accept-package-agreements --accept-source-agreements --silent
}
Write-Host @'
MANUAL (sem pacote winget confiavel), baixar so do site oficial:
  - MySQL Server 5.5 (destino LC)      https://downloads.mysql.com/archives/community/
  - Firebird 5.0                        https://firebirdsql.org/en/firebird-5-0/
  - PostgreSQL 9.5 (se ainda precisar)  https://www.enterprisedb.com/downloads/postgres-postgresql-downloads
  - RTK                                 ver claude-global\RTK.md
'@
$env:Path = [Environment]::GetEnvironmentVariable('Path','Machine') + ';' + [Environment]::GetEnvironmentVariable('Path','User')

# ---- 2) Clonar tudo ----
gh auth status 2>$null; if ($LASTEXITCODE -ne 0) { gh auth login }
gh auth setup-git
if (-not (Test-Path "$Kit\clonar_tudo.sh")) {
  git clone https://github.com/lcruan9-code/migrador-web-local.git (Join-Path $Projetos 'Ruan\NETBENAS - COWORK\migrador-web-local')
}
& 'C:\Program Files\Git\bin\bash.exe' "$Kit\clonar_tudo.sh"

# ---- 3) Dependencias que NUNCA estiveram no Git (fbguard/Rar/upx etc. ja vem limpos no clone) ----
$tmp = Join-Path $env:TEMP 'deps-recuperacao'; New-Item -ItemType Directory -Force $tmp | Out-Null

# 3a) opencv_java455.dll -> LC_IMAGENS_PRODUTOS\lib (o opencv-455.jar ja vem do Git)
$img = Join-Path $Projetos 'Ruan\NetBeansProjects\PROJETOS-LC\LC_IMAGENS_PRODUTOS\lib'
if ((Test-Path $img) -and -not (Test-Path "$img\opencv_java455.dll")) {
  $exe = "$tmp\opencv-4.5.5.exe"
  Invoke-WebRequest 'https://github.com/opencv/opencv/releases/download/4.5.5/opencv-4.5.5-vc14_vc15.exe' -OutFile $exe
  & 'C:\Program Files\7-Zip\7z.exe' x $exe "-o$tmp\opencv" 'opencv\build\java\x64\opencv_java455.dll' -r -y | Out-Null
  Copy-Item (Get-ChildItem "$tmp\opencv" -Recurse -Filter opencv_java455.dll | Select-Object -First 1).FullName $img
}

# 3b) Launch4j 3.50 (empacotador do Pocket Luna) - instalador oficial
if (-not (Test-Path 'C:\Program Files (x86)\Launch4j\launch4j.exe')) {
  $l4j = "$tmp\launch4j-3.50-win32.exe"
  Invoke-WebRequest 'https://sourceforge.net/projects/launch4j/files/launch4j-3/3.50/launch4j-3.50-win32.exe/download' -OutFile $l4j -UserAgent 'Wget'
  Start-Process $l4j -Wait
}

# ---- 4) Claude: config global + memorias de cada projeto ----
$claude = Join-Path $env:USERPROFILE '.claude'
New-Item -ItemType Directory -Force $claude | Out-Null
Copy-Item "$Kit\claude-global\*" $claude -Recurse -Force
Get-ChildItem "$Kit\claude-memory" -Directory | ForEach-Object {
  $dest = Join-Path $claude "projects\$($_.Name)\memory"
  New-Item -ItemType Directory -Force $dest | Out-Null
  Copy-Item "$($_.FullName)\*" $dest -Force
}

# ---- Conferencia: nenhum rastro do virus nos clones ----
Write-Host '== Procurando lixo do virus (g<nome> com irmao de mesmo nome)...'
Get-ChildItem $Projetos -Recurse -File -Filter 'g*' -ErrorAction SilentlyContinue |
  Where-Object { $_.FullName -notmatch '\\(\.git|node_modules)\\' -and (Test-Path (Join-Path $_.DirectoryName $_.Name.Substring(1))) -and $_.Extension -match '\.(exe|dll|ico|scr)$' } |
  ForEach-Object { Write-Warning "SUSPEITO: $($_.FullName)" }
Write-Host 'Pronto. Rode uma varredura completa do Defender em C:\PROJETOS e abra o Claude no migrador-web-local.'

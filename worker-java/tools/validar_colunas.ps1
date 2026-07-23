<#
  validar_colunas.ps1  —  PENTE FINO ESTÁTICO (Camada 1)

  Confere se TODO `INSERT [IGNORE] INTO lc_sistemas.<tabela>(<colunas>)` em todos os
  steps usa colunas que REALMENTE existem no schema de destino (banco_novo.sql).

  Pega o tipo de erro que mais aparece quando um prompt é mal interpretado:
  coluna trocada/inventada/removida (ex.: ncm.datahora_alteracao, cest.cod_cest).

  Não precisa de banco. Roda em segundos. Saída: lista de problemas + exit code
  (0 = ok, 1 = achou problema) — pode entrar no build.bat depois.

  Uso:  powershell -File tools\validar_colunas.ps1
#>
param(
  [string]$Base = "C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\worker-java"
)

$bancoNovo = Join-Path $Base "src\br\com\lcsistemas\syspdv\resource\banco_novo.sql"
$srcDir    = Join-Path $Base "src\br\com\lcsistemas"

if (-not (Test-Path $bancoNovo)) { Write-Host "banco_novo.sql nao encontrado: $bancoNovo"; exit 2 }

# 1) Schema de destino: tabela -> conjunto de colunas
$sql = Get-Content $bancoNovo -Raw
$tables = @{}
$rxTable = [regex]'(?s)CREATE TABLE `(\w+)` \((.*?)\r?\n\)\s*ENGINE'
foreach ($m in $rxTable.Matches($sql)) {
  $t = $m.Groups[1].Value.ToLower()
  $cols = New-Object 'System.Collections.Generic.HashSet[string]'
  foreach ($line in ($m.Groups[2].Value -split "`n")) {
    $lm = [regex]::Match($line.TrimStart(), '^`(\w+)`')
    if ($lm.Success) { [void]$cols.Add($lm.Groups[1].Value.ToLower()) }
  }
  $tables[$t] = $cols
}
Write-Host ("[schema] " + $tables.Count + " tabelas lidas de banco_novo.sql")

# 2) Varrer todos os steps/adapters em busca de INSERT INTO lc_sistemas.X(...)
$rxIns = [regex]'(?s)INSERT\s+(?:IGNORE\s+)?INTO\s+lc_sistemas\.(\w+)\s*\('
$problemas = New-Object System.Collections.ArrayList
$nInserts = 0
$arquivos = Get-ChildItem $srcDir -Filter *.java -Recurse
foreach ($f in $arquivos) {
  $txt = Get-Content $f.FullName -Raw
  foreach ($mm in $rxIns.Matches($txt)) {
    $tab   = $mm.Groups[1].Value.ToLower()
    $start = $mm.Index + $mm.Length              # logo após o '(' da lista de colunas
    $rest  = $txt.Substring($start)
    $ci    = $rest.IndexOf(')')                  # 1º ')' fecha a lista de colunas
    if ($ci -lt 0) { continue }
    $nInserts++
    $blob  = $rest.Substring(0, $ci)
    # tira artefatos Java: aspas, concatenação (+), espaços/quebras
    $clean = ($blob -replace '"','' -replace '\+','' -replace '\s','' -replace '[\x60]','')
    $cols  = $clean.Split(',') | Where-Object { $_ -ne '' }
    if (-not $tables.ContainsKey($tab)) {
      [void]$problemas.Add([pscustomobject]@{ Arquivo=$f.Name; Tabela=$tab; Coluna='<TABELA NAO EXISTE>' })
      continue
    }
    foreach ($c in $cols) {
      if (-not $tables[$tab].Contains($c.ToLower())) {
        [void]$problemas.Add([pscustomobject]@{ Arquivo=$f.Name; Tabela=$tab; Coluna=$c })
      }
    }
  }
}
Write-Host ("[scan] " + $arquivos.Count + " arquivos, " + $nInserts + " INSERTs em lc_sistemas analisados")

# 3) Relatório
# Problemas CONHECIDOS e aceitos (clipp legado, mantido intocado por decisão).
# Chave: "Arquivo|tabela|coluna". Não derrubam o exit code; aparecem só como aviso.
$CONHECIDOS = @(
  'ClippCestStep.java|cest|cod_cest',
  'ClippCestStep.java|cest|datahora_alteracao',
  'ClippCestStep.java|cest|ativo',
  'ClippNcmStep.java|ncm|datahora_alteracao'
)

$uniq = @($problemas | Sort-Object Arquivo, Tabela, Coluna -Unique)
$novos       = @($uniq | Where-Object { $CONHECIDOS -notcontains ("{0}|{1}|{2}" -f $_.Arquivo, $_.Tabela, $_.Coluna) })
$conhecidosH = @($uniq | Where-Object { $CONHECIDOS -contains    ("{0}|{1}|{2}" -f $_.Arquivo, $_.Tabela, $_.Coluna) })

if ($conhecidosH.Count -gt 0) {
  Write-Host ""
  Write-Host ("[conhecidos] " + $conhecidosH.Count + " problema(s) conhecido(s) do clipp legado (ignorados):") -ForegroundColor DarkYellow
  $conhecidosH | Format-Table -AutoSize
}

if ($novos.Count -eq 0) {
  Write-Host ""
  Write-Host "OK - nenhum problema NOVO (toda coluna de INSERT existe em banco_novo.sql)." -ForegroundColor Green
  exit 0
} else {
  Write-Host ""
  Write-Host ("PROBLEMAS NOVOS: " + $novos.Count + " coluna(s) inexistente(s):") -ForegroundColor Red
  $novos | Format-Table -AutoSize
  exit 1
}

# reorganize-systems.ps1
# ============================================================
# Reorganizes worker-java: moves system-specific Java files
# from flat syspdv/step/ and syspdv/adaptador/ into per-system packages.
#
# Run from: C:\PROJETOS\Ruan\NETBENAS - COWORK\migrador-web-local\worker-java\
# ============================================================

$workerRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$srcBase = "$workerRoot\src\br\com\lcsistemas\syspdv"
$stepDir  = "$srcBase\step"
$adaptDir = "$srcBase\adaptador"

# System -> { stepPrefixes, adapterClasses }
$systems = [ordered]@{
    "arpa"      = @{ prefixes = @("Arpa");      adapters = @("MigracaoArpa") }
    "trido"     = @{ prefixes = @("Trido");     adapters = @("MigracaoTrido") }
    "gestores"  = @{ prefixes = @("Gestores");  adapters = @("MigracaoGestores") }
    "yzidro"    = @{ prefixes = @("Yzidro");    adapters = @("MigracaoYzidro") }
    "gdoor"     = @{ prefixes = @("Gdoor");     adapters = @("MigracaoGdoor5","MigracaoGdoor6","MigracaoGdoor7") }
    "conectpdv" = @{ prefixes = @("ConectPdv"); adapters = @("MigracaoConectPdv") }
    "clipp"     = @{ prefixes = @("Clipp");     adapters = @("MigracaoClipp") }
    "clipppro"  = @{ prefixes = @("ClipPro");   adapters = @("MigracaoClipPro") }
    "prodo"     = @{ prefixes = @("Prodo");     adapters = @("MigracaoProdo") }
    "salepro"   = @{ prefixes = @("Salepro");   adapters = @("MigracaoSalepro") }
    "vrsystem"  = @{ prefixes = @("VrSystem");  adapters = @("MigracaoVrSystem") }
    "lcweb"     = @{ prefixes = @("LcWeb");     adapters = @("MigracaoLcWeb") }
    "sgbr"      = @{ prefixes = @("Sgbr");      adapters = @("MigracaoSgbr") }
}

$enc   = [System.Text.Encoding]::UTF8
$moved = 0
$erros = 0

function ReadFile([string]$path) {
    return [System.IO.File]::ReadAllText($path, $enc)
}
function WriteFile([string]$path, [string]$content) {
    [System.IO.File]::WriteAllText($path, $content, $enc)
}

Write-Host ""
Write-Host "=== Reorganizacao worker-java ===" -ForegroundColor Cyan
Write-Host ""

foreach ($sys in $systems.Keys) {
    $info    = $systems[$sys]
    $sysDir  = "$srcBase\$sys"
    $sysStep = "$sysDir\step"

    # 1. Criar diretorios
    New-Item -ItemType Directory -Force -Path $sysStep | Out-Null

    # ----------------------------------------------------------------
    # 2. Mover e atualizar arquivos de step
    # ----------------------------------------------------------------
    $oldStepPkg  = "br.com.lcsistemas.syspdv.step"
    $newStepPkg  = "br.com.lcsistemas.syspdv.$sys.step"
    $sharedImport = "import br.com.lcsistemas.syspdv.step.*;"

    foreach ($prefix in $info.prefixes) {
        # Filtragem case-sensitive: "Clipp*" nao pega "ClipPro*"
        $files = Get-ChildItem -Path $stepDir -Filter "*.java" |
                 Where-Object { $_.Name -clike "${prefix}*" }

        foreach ($f in $files) {
            try {
                $content = ReadFile $f.FullName

                # Atualiza declaracao de pacote
                $content = $content.Replace(
                    "package $oldStepPkg;",
                    "package $newStepPkg;"
                )

                # Injeta import do pacote compartilhado logo apos o package
                # (StepBase fica em syspdv.step, nao migra)
                if ($content -cnotmatch [regex]::Escape($sharedImport)) {
                    $content = $content.Replace(
                        "package $newStepPkg;",
                        "package $newStepPkg;`n`n$sharedImport"
                    )
                }

                $dest = "$sysStep\$($f.Name)"
                WriteFile $dest $content
                Remove-Item $f.FullName
                Write-Host "  step   $($f.Name) -> $sys/step/" -ForegroundColor Green
                $moved++
            } catch {
                Write-Warning "ERRO step $($f.Name): $_"
                $erros++
            }
        }
    }

    # ----------------------------------------------------------------
    # 3. Mover e atualizar adapters
    # ----------------------------------------------------------------
    $oldAdaptPkg  = "br.com.lcsistemas.syspdv.adaptador"
    $newAdaptPkg  = "br.com.lcsistemas.syspdv.$sys"
    $sysStepImport = "import br.com.lcsistemas.syspdv.$sys.step.*;"

    foreach ($adapterName in $info.adapters) {
        $f = "$adaptDir\${adapterName}.java"
        if (-not (Test-Path $f)) {
            Write-Warning "Adapter nao encontrado: $f"
            $erros++
            continue
        }
        try {
            $content = ReadFile $f

            # Atualiza declaracao de pacote
            $content = $content.Replace(
                "package $oldAdaptPkg;",
                "package $newAdaptPkg;"
            )

            # Injeta import dos steps do proprio sistema
            if ($content -cnotmatch [regex]::Escape($sysStepImport)) {
                if ($content -cmatch "import br\.com\.lcsistemas\.syspdv\.step\.\*;") {
                    # Insere apos o import compartilhado existente
                    $content = $content.Replace(
                        "import br.com.lcsistemas.syspdv.step.*;",
                        "import br.com.lcsistemas.syspdv.step.*;`n$sysStepImport"
                    )
                } else {
                    # Fallback: insere logo apos a declaracao de pacote
                    $content = $content.Replace(
                        "package $newAdaptPkg;",
                        "package $newAdaptPkg;`n`n$sysStepImport"
                    )
                }
            }

            $dest = "$sysDir\${adapterName}.java"
            WriteFile $dest $content
            Remove-Item $f
            Write-Host "  adapter ${adapterName}.java -> $sys/" -ForegroundColor Yellow
            $moved++
        } catch {
            Write-Warning "ERRO adapter ${adapterName}: $_"
            $erros++
        }
    }
}

# ----------------------------------------------------------------
# 4. Atualizar FabricaMigracao.java — nomes fully-qualified
# ----------------------------------------------------------------
$fabricaPath = "$adaptDir\FabricaMigracao.java"
$content = ReadFile $fabricaPath

$fqn = [ordered]@{
    "new MigracaoClipp("     = "new br.com.lcsistemas.syspdv.clipp.MigracaoClipp("
    "new MigracaoClipPro("   = "new br.com.lcsistemas.syspdv.clipppro.MigracaoClipPro("
    "new MigracaoProdo("     = "new br.com.lcsistemas.syspdv.prodo.MigracaoProdo("
    "new MigracaoSalepro("   = "new br.com.lcsistemas.syspdv.salepro.MigracaoSalepro("
    "new MigracaoGdoor5("    = "new br.com.lcsistemas.syspdv.gdoor.MigracaoGdoor5("
    "new MigracaoGdoor6("    = "new br.com.lcsistemas.syspdv.gdoor.MigracaoGdoor6("
    "new MigracaoGdoor7("    = "new br.com.lcsistemas.syspdv.gdoor.MigracaoGdoor7("
    "new MigracaoSgbr("      = "new br.com.lcsistemas.syspdv.sgbr.MigracaoSgbr("
    "new MigracaoConectPdv(" = "new br.com.lcsistemas.syspdv.conectpdv.MigracaoConectPdv("
    "new MigracaoArpa("      = "new br.com.lcsistemas.syspdv.arpa.MigracaoArpa("
    "new MigracaoGestores("  = "new br.com.lcsistemas.syspdv.gestores.MigracaoGestores("
    "new MigracaoLcWeb("     = "new br.com.lcsistemas.syspdv.lcweb.MigracaoLcWeb("
    "new MigracaoYzidro("    = "new br.com.lcsistemas.syspdv.yzidro.MigracaoYzidro("
    "new MigracaoVrSystem("  = "new br.com.lcsistemas.syspdv.vrsystem.MigracaoVrSystem("
    "new MigracaoTrido("     = "new br.com.lcsistemas.syspdv.trido.MigracaoTrido("
}

foreach ($old in $fqn.Keys) {
    $content = $content.Replace($old, $fqn[$old])
}

WriteFile $fabricaPath $content
Write-Host "  FabricaMigracao.java atualizada (nomes fully-qualified)" -ForegroundColor Cyan

# ----------------------------------------------------------------
# 5. Resumo
# ----------------------------------------------------------------
Write-Host ""
Write-Host "============================================================" -ForegroundColor Cyan
if ($erros -eq 0) {
    Write-Host "Concluido: $moved arquivos movidos, sem erros." -ForegroundColor Green
} else {
    Write-Host "Concluido com erros: $moved movidos, $erros erros!" -ForegroundColor Red
}
Write-Host ""
Write-Host "Proximo passo: rebuild para verificar compilacao." -ForegroundColor Yellow
Write-Host "  cd '$workerRoot'" -ForegroundColor DarkGray
Write-Host "  .\build.bat" -ForegroundColor DarkGray

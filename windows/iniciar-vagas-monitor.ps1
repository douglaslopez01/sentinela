<#
    Liga o Sentinela (site) neste PC e abre no navegador.
    Usado pelo atalho "Sentinela" da Área de Trabalho.

    - Roda sem tela de login: o site só aceita conexões do próprio PC (localhost),
      então ninguém de fora consegue abrir.
    - Se o site já estiver ligado, só abre o navegador.
#>
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Windows.Forms

$Projeto  = Split-Path -Parent $PSScriptRoot
$Pasta    = Join-Path $env:LOCALAPPDATA 'VagasMonitor'      # fora do OneDrive de propósito
$JarBuild = Join-Path $Projeto 'web\target\vagas-monitor-web.jar'
$JarLocal = Join-Path $Pasta 'vagas-monitor-web.jar'
$Log      = Join-Path $Pasta 'vagas-monitor.log'
$Endereco = 'http://localhost:8080'

function Aviso([string] $texto, [string] $icone = 'Information') {
    [System.Windows.Forms.MessageBox]::Show($texto, 'Sentinela', 'OK', $icone) | Out-Null
}

function SiteRespondendo {
    try { Invoke-WebRequest "$Endereco/" -UseBasicParsing -TimeoutSec 3 -MaximumRedirection 0 | Out-Null; return $true }
    catch { return [bool]$_.Exception.Response }   # qualquer resposta HTTP = site ligado
}

function AcharJava {
    $candidatos = @()
    if ($env:JAVA_HOME) { $candidatos += (Join-Path $env:JAVA_HOME 'bin\javaw.exe') }
    $candidatos += 'C:\Program Files\Android\Android Studio\jbr\bin\javaw.exe'
    $doPath = Get-Command javaw.exe -ErrorAction SilentlyContinue
    if ($doPath) { $candidatos += $doPath.Source }
    foreach ($c in $candidatos) { if (Test-Path $c) { return $c } }
    return $null
}

try {
    if (SiteRespondendo) { Start-Process $Endereco; exit 0 }

    $java = AcharJava
    if (-not $java) {
        Aviso ('Não encontrei o Java neste PC.' + "`n`n" + 'Instale o Java 21 (adoptium.net) ou o Android Studio e tente de novo.') 'Error'
        exit 1
    }

    # Compila o site na primeira vez (ou se o arquivo sumiu).
    if (-not (Test-Path $JarBuild)) {
        Aviso 'Preparando o Sentinela pela primeira vez. Isso leva 1 a 2 minutos; o navegador abre sozinho no final.'
        $env:JAVA_HOME = Split-Path -Parent (Split-Path -Parent $java)
        Push-Location $Projeto
        try { & (Join-Path $Projeto 'mvnw.cmd') -q -B -DskipTests package | Out-Null } finally { Pop-Location }
        if (-not (Test-Path $JarBuild)) { Aviso 'Não consegui preparar o site (falha na compilação).' 'Error'; exit 1 }
    }

    # Roda uma cópia do arquivo: assim dá para recompilar o projeto com o site ligado.
    New-Item -ItemType Directory -Force -Path $Pasta | Out-Null
    if (-not (Test-Path $JarLocal) -or (Get-Item $JarBuild).LastWriteTime -gt (Get-Item $JarLocal).LastWriteTime) {
        Copy-Item $JarBuild $JarLocal -Force
    }

    $ocupada = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
    if ($ocupada) { Aviso 'A porta 8080 está sendo usada por outro programa. Feche-o e tente de novo.' 'Error'; exit 1 }

    $env:VAGAS_SEM_LOGIN   = 'true'          # sem login: só funciona restrito ao próprio PC
    $env:VAGAS_ENDERECO    = '127.0.0.1'
    $env:VAGAS_PASTA_DADOS = Join-Path $Pasta 'dados'
    $env:LOGGING_FILE_NAME = $Log
    Start-Process -FilePath $java -ArgumentList @('-Xmx512m', '-jar', "`"$JarLocal`"") -WorkingDirectory $Pasta -WindowStyle Hidden

    for ($i = 0; $i -lt 90; $i++) {
        if (SiteRespondendo) { Start-Process $Endereco; exit 0 }
        Start-Sleep -Seconds 1
    }
    Aviso ("O site não respondeu a tempo. Veja o registro em:`n$Log") 'Error'
    exit 1
}
catch {
    Aviso ("Erro ao iniciar o Sentinela:`n`n" + $_.Exception.Message) 'Error'
    exit 1
}

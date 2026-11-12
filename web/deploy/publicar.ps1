<#
.SYNOPSIS
    Compila o site e instala/atualiza no servidor da Oracle Cloud, a partir do Windows.

.EXAMPLE
    .\web\deploy\publicar.ps1 -Ip 129.146.10.20 -Chave "$HOME\Downloads\ssh-key-2026-11-12.key"

.NOTES
    Rode na pasta VagasMonitor, no PowerShell. Usa o ssh/scp que já vem no Windows 10/11.
#>
param(
    [Parameter(Mandatory = $true)] [string] $Ip,      # IP público da máquina (aparece no painel da Oracle)
    [Parameter(Mandatory = $true)] [string] $Chave,   # arquivo .key baixado ao criar a máquina
    [string] $Usuario = "ubuntu",                     # usuário padrão das imagens Ubuntu da Oracle
    [string] $Dominio = ""                            # opcional: seu domínio próprio
)
$ErrorActionPreference = "Stop"

if (-not (Test-Path $Chave)) { throw "Chave SSH não encontrada: $Chave" }
if (-not (Test-Path ".\gradlew.bat")) { throw "Rode este script dentro da pasta VagasMonitor." }

# O ssh do Windows recusa chaves que outros usuários conseguem ler: deixa só para você.
icacls $Chave /inheritance:r /grant:r "$($env:USERNAME):R" | Out-Null

Write-Host "`n==> Compilando o site..." -ForegroundColor Cyan
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr" }
.\gradlew.bat :web:bootJar --console=plain -q
if ($LASTEXITCODE -ne 0) { throw "Falha ao compilar." }

Write-Host "`n==> Enviando para o servidor $Ip..." -ForegroundColor Cyan
$destino = "$($Usuario)@$($Ip)"
ssh -i $Chave -o StrictHostKeyChecking=accept-new $destino "mkdir -p ~/vagas-monitor-instalacao"
scp -i $Chave web\build\libs\vagas-monitor-web.jar web\deploy\instalar-servidor.sh "$($destino):~/vagas-monitor-instalacao/"
if ($LASTEXITCODE -ne 0) { throw "Falha ao enviar os arquivos." }

Write-Host "`n==> Instalando (na primeira vez ele pede usuário e senha do site)..." -ForegroundColor Cyan
ssh -t -i $Chave $destino "sudo bash ~/vagas-monitor-instalacao/instalar-servidor.sh $Ip $Dominio"

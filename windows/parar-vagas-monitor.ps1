<#
    Desliga o Sentinela (site) que está rodando neste PC.
    Usado pelo atalho "Parar Sentinela" da Área de Trabalho.
#>
param([switch] $Silencioso)

Add-Type -AssemblyName System.Windows.Forms

$processos = Get-CimInstance Win32_Process -Filter "Name = 'javaw.exe' OR Name = 'java.exe'" |
        Where-Object { $_.CommandLine -like '*vagas-monitor-web.jar*' }

foreach ($p in $processos) { Stop-Process -Id $p.ProcessId -Force -ErrorAction SilentlyContinue }

if (-not $Silencioso) {
    $texto = if ($processos) { 'Sentinela desligado.' } else { 'O Sentinela já estava desligado.' }
    [System.Windows.Forms.MessageBox]::Show($texto, 'Sentinela', 'OK', 'Information') | Out-Null
}

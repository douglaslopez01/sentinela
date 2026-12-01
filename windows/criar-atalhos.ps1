<#
    Cria na Área de Trabalho os atalhos "Sentinela" (liga o site e abre o navegador)
    e "Parar Sentinela". Rode uma vez:

        powershell -ExecutionPolicy Bypass -File windows\criar-atalhos.ps1
#>
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$Pasta = Join-Path $env:LOCALAPPDATA 'VagasMonitor'
New-Item -ItemType Directory -Force -Path $Pasta | Out-Null
$Icone = Join-Path $Pasta 'vagas-monitor.ico'

# ---------- ícone: maleta branca sobre quadrado azul (mesmo do app) ----------
function DesenharIcone([string] $destino) {
    $t = 256
    $bmp = New-Object System.Drawing.Bitmap $t, $t
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = 'AntiAlias'
    $azul = [System.Drawing.Color]::FromArgb(255, 31, 95, 173)

    $fundo = New-Object System.Drawing.Drawing2D.GraphicsPath
    $r = 56
    $fundo.AddArc(0, 0, $r, $r, 180, 90); $fundo.AddArc($t - $r, 0, $r, $r, 270, 90)
    $fundo.AddArc($t - $r, $t - $r, $r, $r, 0, 90); $fundo.AddArc(0, $t - $r, $r, $r, 90, 90)
    $fundo.CloseFigure()
    $g.FillPath((New-Object System.Drawing.SolidBrush $azul), $fundo)

    $branco = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::White)
    $g.FillRectangle($branco, 48, 88, 160, 112)                       # corpo da maleta
    $alca = New-Object System.Drawing.Pen ([System.Drawing.Color]::White), 18
    $g.DrawRectangle($alca, 98, 58, 60, 38)                           # alça
    $g.FillRectangle((New-Object System.Drawing.SolidBrush $azul), 112, 132, 32, 18)  # fecho
    $g.Dispose()

    $png = New-Object System.IO.MemoryStream
    $bmp.Save($png, [System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose()
    $bytes = $png.ToArray()

    # Arquivo .ico com uma imagem PNG dentro (formato aceito desde o Windows Vista).
    $ico = New-Object System.IO.MemoryStream
    $w = New-Object System.IO.BinaryWriter $ico
    $w.Write([uint16]0); $w.Write([uint16]1); $w.Write([uint16]1)          # cabeçalho: 1 imagem
    $w.Write([byte]0); $w.Write([byte]0); $w.Write([byte]0); $w.Write([byte]0)  # 256x256
    $w.Write([uint16]1); $w.Write([uint16]32)                              # planos, bits
    $w.Write([uint32]$bytes.Length); $w.Write([uint32]22)                  # tamanho, posição
    $w.Write($bytes); $w.Flush()
    [System.IO.File]::WriteAllBytes($destino, $ico.ToArray())
}

DesenharIcone $Icone

# ---------- atalhos ----------
$areaDeTrabalho = [Environment]::GetFolderPath('Desktop')
$shell = New-Object -ComObject WScript.Shell

function CriarAtalho([string] $nome, [string] $script, [string] $descricao) {
    $atalho = $shell.CreateShortcut((Join-Path $areaDeTrabalho "$nome.lnk"))
    $atalho.TargetPath = Join-Path $env:SystemRoot 'System32\WindowsPowerShell\v1.0\powershell.exe'
    $atalho.Arguments = "-NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File `"$(Join-Path $PSScriptRoot $script)`""
    $atalho.WorkingDirectory = $PSScriptRoot
    $atalho.WindowStyle = 7          # minimizado: não mostra a janela preta
    $atalho.IconLocation = "$Icone,0"
    $atalho.Description = $descricao
    $atalho.Save()
}

CriarAtalho 'Sentinela' 'iniciar-vagas-monitor.ps1' 'Liga o Sentinela e abre no navegador'
CriarAtalho 'Parar Sentinela' 'parar-vagas-monitor.ps1' 'Desliga o Sentinela'

Write-Host "Atalhos criados em: $areaDeTrabalho"

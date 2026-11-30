<#
.SYNOPSIS
    Sobe o SQL Server 2022 via Docker Compose, carrega script-filmes.sql e executa as 12 consultas da pasta Consultas.
.PARAMETER Consulta
    Número de uma consulta (1 a 12). Sem o parâmetro, executa todas.
.PARAMETER Derrubar
    Remove o contêiner ao final.
#>
param(
    [ValidateRange(1, 12)]
    [int]$Consulta,
    [switch]$Derrubar
)

$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$senha = if ($env:MSSQL_SA_PASSWORD) { $env:MSSQL_SA_PASSWORD } else { 'Dev_Only_Passw0rd!' }
$sqlcmd = @('exec', '-T', 'sqlserver', '/opt/mssql-tools18/bin/sqlcmd', '-S', 'localhost', '-U', 'sa', '-P', $senha, '-C', '-f', '65001', '-b')

docker compose up -d --wait
if ($LASTEXITCODE -ne 0) { throw 'Falha ao subir o SQL Server.' }

$existe = docker compose @sqlcmd -h -1 -W -Q "SET NOCOUNT ON; SELECT COUNT(*) FROM sys.databases WHERE name = 'Filmes'"
if (($existe | Select-Object -Last 1).Trim() -eq '0') {
    Write-Host 'Carregando script-filmes.sql...'
    docker compose @sqlcmd -i /workspace/script-filmes.sql | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao carregar o script oficial.' }
}

$arquivos = Get-ChildItem Consultas -Filter '*.sql' | Sort-Object Name
if ($Consulta) {
    $arquivos = $arquivos | Where-Object { $_.Name.StartsWith($Consulta.ToString('00')) }
}

foreach ($arquivo in $arquivos) {
    Write-Host "`n=== $($arquivo.BaseName)" -ForegroundColor Cyan
    docker compose @sqlcmd -d Filmes -W -s ' | ' -i "/workspace/Consultas/$($arquivo.Name)"
    if ($LASTEXITCODE -ne 0) { throw "Falha em $($arquivo.Name)." }
}

if ($Derrubar) {
    docker compose down
}

param(
    [int]$DurationSeconds = 30,
    [string]$OutputFile = "profiling\reserva-salas-peak.jfr"
)

$processLine = jcmd | Select-String -Pattern "ReservaSalasApplication|reserva-salas.*\.jar" | Select-Object -First 1
if (-not $processLine) {
    Write-Error "Processo ReservaSalas não encontrado via jcmd. Inicie a aplicação antes de perfilar."
    exit 1
}

$targetPid = ($processLine.ToString().Trim() -split "\s+")[0]
Write-Host "Iniciando gravação JFR no PID $targetPid por ${DurationSeconds}s..."

jcmd $targetPid JFR.start name=peak-profile settings=profile duration="${DurationSeconds}s" filename="$OutputFile"
Start-Sleep -Seconds ($DurationSeconds + 2)

Write-Host "`n=== Resumo JFR ==="
jfr summary $OutputFile

Write-Host "`n=== Hot Methods (CPU) ==="
jfr view hot-methods $OutputFile

Write-Host "`n=== Alocações por Classe ==="
jfr view allocation-by-class $OutputFile

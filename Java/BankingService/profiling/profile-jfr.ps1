param(
    [int]$DurationSeconds = 30,
    [string]$OutputFile = "profiling\banking-service-snapshot.jfr",
    [string]$BaseUrl = "http://localhost:8080",
    [switch]$GenerateLoad
)

$processLine = jcmd | Select-String -Pattern "quarkus-run\.jar|banking-service" | Select-Object -First 1
if (-not $processLine) {
    Write-Error "Processo BankingService nao encontrado via jcmd. Inicie a aplicacao antes de perfilar."
    exit 1
}

$targetPid = ($processLine.ToString().Trim() -split "\s+")[0]
$outDir = Split-Path -Parent $OutputFile
if ($outDir -and -not (Test-Path $outDir)) {
    New-Item -ItemType Directory -Force -Path $outDir | Out-Null
}

Write-Host "=== Snapshot GC (jstat -gcutil PID $targetPid) ==="
jstat -gcutil $targetPid 1000 3

Write-Host "`n=== Capturando Thread Dump em profiling\thread-dump.txt ==="
jcmd $targetPid Thread.print | Out-File -Encoding utf8 "profiling\thread-dump.txt"

Write-Host "`n=== Iniciando gravacao JFR (settings=profile) no PID $targetPid por ${DurationSeconds}s ==="
jcmd $targetPid JFR.start name=banking-snapshot settings=profile "duration=${DurationSeconds}s" "filename=$OutputFile"

if ($GenerateLoad) {
    Write-Host "Gerando carga HTTP concorrente em $BaseUrl durante a captura..."
    $loadJob = Start-Job -ScriptBlock {
        param($url, $seconds)
        $endpoints = @("/agencias", "/agencias/stream", "/metrics", "/q/health/live")
        $deadline = (Get-Date).AddSeconds($seconds)
        $client = [System.Net.Http.HttpClient]::new()
        try {
            $i = 0
            while ((Get-Date) -lt $deadline) {
                $target = "$url$($endpoints[$i % $endpoints.Length])"
                try { $null = $client.GetAsync($target).Result } catch {}
                $i++
            }
        } finally {
            $client.Dispose()
        }
    } -ArgumentList $BaseUrl, $DurationSeconds
}

Start-Sleep -Seconds ($DurationSeconds + 2)
if ($GenerateLoad -and $loadJob) {
    Wait-Job $loadJob | Out-Null
    Remove-Job $loadJob
}

if (-not (Test-Path $OutputFile)) {
    Write-Error "Arquivo JFR $OutputFile nao foi gerado."
    exit 1
}

Write-Host "`n=== Resumo JFR ==="
jfr summary $OutputFile

Write-Host "`n=== Carga de CPU ==="
jfr view cpu-load $OutputFile

Write-Host "`n=== Pausas de GC ==="
jfr view gc-pauses $OutputFile

Write-Host "`n=== Contagem de Threads ==="
jfr view thread-count $OutputFile

Write-Host "`n=== Hot Methods (CPU) ==="
jfr view hot-methods $OutputFile

Write-Host "`n=== Alocacoes por Classe ==="
jfr view allocation-by-class $OutputFile

Write-Host "`n=== Eventos customizados com.alura.banking.AgenciaOperation ==="
jfr print --events com.alura.banking.AgenciaOperation $OutputFile

param(
    [ValidateSet("default", "profile")]
    [string]$Profile = "default",
    [string]$OutputFile = "profiling\banking-service-prod.jfr",
    [switch]$EnableJmx,
    [int]$JmxPort = 9010
)

$jarPath = "target\quarkus-app\quarkus-run.jar"
if (-not (Test-Path $jarPath)) {
    Write-Error "Artefato $jarPath nao encontrado. Execute 'mvn -B package -DskipTests' antes de iniciar."
    exit 1
}

$outDir = Split-Path -Parent $OutputFile
if ($outDir -and -not (Test-Path $outDir)) {
    New-Item -ItemType Directory -Force -Path $outDir | Out-Null
}

$jvmArgs = @(
    "-XX:StartFlightRecording=name=banking-service-prod,settings=$Profile,disk=true,maxsize=100m,maxage=1h,dumponexit=true,filename=$OutputFile",
    "-XX:FlightRecorderOptions=stackdepth=128",
    "-Xlog:gc*:file=profiling/gc.log:time,uptime,level,tags",
    "-Djava.util.logging.manager=org.jboss.logmanager.LogManager"
)

if ($EnableJmx) {
    $jvmArgs += @(
        "-Dcom.sun.management.jmxremote",
        "-Dcom.sun.management.jmxremote.port=$JmxPort",
        "-Dcom.sun.management.jmxremote.rmi.port=$JmxPort",
        "-Dcom.sun.management.jmxremote.authenticate=false",
        "-Dcom.sun.management.jmxremote.ssl=false",
        "-Djava.rmi.server.hostname=localhost"
    )
    Write-Host "JMX habilitado para VisualVM/JMC em localhost:$JmxPort"
}

Write-Host "Iniciando BankingService com JFR (settings=$Profile, dump=$OutputFile)..."
& java @jvmArgs -jar $jarPath

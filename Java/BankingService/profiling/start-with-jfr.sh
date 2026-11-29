#!/usr/bin/env bash
set -euo pipefail

PROFILE="${1:-default}"
OUTPUT_FILE="${2:-profiling/banking-service-prod.jfr}"
ENABLE_JMX="${ENABLE_JMX:-false}"
JMX_PORT="${JMX_PORT:-9010}"
JAR_PATH="target/quarkus-app/quarkus-run.jar"

if [[ ! -f "$JAR_PATH" ]]; then
  echo "Erro: artefato $JAR_PATH nao encontrado. Execute 'mvn -B package -DskipTests' primeiro." >&2
  exit 1
fi

mkdir -p "$(dirname "$OUTPUT_FILE")"

JVM_ARGS=(
  "-XX:StartFlightRecording=name=banking-service-prod,settings=${PROFILE},disk=true,maxsize=100m,maxage=1h,dumponexit=true,filename=${OUTPUT_FILE}"
  "-XX:FlightRecorderOptions=stackdepth=128"
  "-Xlog:gc*:file=profiling/gc.log:time,uptime,level,tags"
  "-Djava.util.logging.manager=org.jboss.logmanager.LogManager"
)

if [[ "$ENABLE_JMX" == "true" ]]; then
  JVM_ARGS+=(
    "-Dcom.sun.management.jmxremote"
    "-Dcom.sun.management.jmxremote.port=${JMX_PORT}"
    "-Dcom.sun.management.jmxremote.rmi.port=${JMX_PORT}"
    "-Dcom.sun.management.jmxremote.authenticate=false"
    "-Dcom.sun.management.jmxremote.ssl=false"
    "-Djava.rmi.server.hostname=localhost"
  )
  echo "JMX habilitado para VisualVM/JMC em localhost:${JMX_PORT}"
fi

echo "Iniciando BankingService com JFR (settings=${PROFILE}, dump=${OUTPUT_FILE})..."
exec java "${JVM_ARGS[@]}" -jar "$JAR_PATH"

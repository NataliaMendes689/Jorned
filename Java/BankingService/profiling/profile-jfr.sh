#!/usr/bin/env bash
set -euo pipefail

DURATION_SECONDS="${1:-30}"
OUTPUT_FILE="${2:-profiling/banking-service-snapshot.jfr}"
BASE_URL="${BASE_URL:-http://localhost:8080}"
GENERATE_LOAD="${GENERATE_LOAD:-false}"

TARGET_PID="$(jcmd | grep -E 'quarkus-run\.jar|banking-service' | head -n 1 | awk '{print $1}')"
if [[ -z "${TARGET_PID}" ]]; then
  echo "Erro: processo BankingService nao encontrado via jcmd. Inicie a aplicacao antes de perfilar." >&2
  exit 1
fi

mkdir -p "$(dirname "$OUTPUT_FILE")"

echo "=== Snapshot GC (jstat -gcutil PID ${TARGET_PID}) ==="
jstat -gcutil "${TARGET_PID}" 1000 3

echo -e "\n=== Capturando Thread Dump em profiling/thread-dump.txt ==="
jcmd "${TARGET_PID}" Thread.print > profiling/thread-dump.txt

echo -e "\n=== Iniciando gravacao JFR (settings=profile) no PID ${TARGET_PID} por ${DURATION_SECONDS}s ==="
jcmd "${TARGET_PID}" JFR.start name=banking-snapshot settings=profile duration="${DURATION_SECONDS}s" filename="${OUTPUT_FILE}"

if [[ "${GENERATE_LOAD}" == "true" ]]; then
  echo "Gerando carga HTTP concorrente em ${BASE_URL}..."
  END_TIME=$((SECONDS + DURATION_SECONDS))
  (
    while [[ $SECONDS -lt $END_TIME ]]; do
      for ep in /agencias /agencias/stream /metrics /q/health/live; do
        curl -fsS "${BASE_URL}${ep}" > /dev/null || true
      done
    done
  ) &
  LOAD_PID=$!
fi

sleep "$((DURATION_SECONDS + 2))"
if [[ "${GENERATE_LOAD}" == "true" && -n "${LOAD_PID:-}" ]]; then
  wait "$LOAD_PID" || true
fi

echo -e "\n=== Resumo JFR ==="
jfr summary "${OUTPUT_FILE}"

echo -e "\n=== Carga de CPU ==="
jfr view cpu-load "${OUTPUT_FILE}"

echo -e "\n=== Pausas de GC ==="
jfr view gc-pauses "${OUTPUT_FILE}"

echo -e "\n=== Contagem de Threads ==="
jfr view thread-count "${OUTPUT_FILE}"

echo -e "\n=== Hot Methods (CPU) ==="
jfr view hot-methods "${OUTPUT_FILE}"

echo -e "\n=== Alocacoes por Classe ==="
jfr view allocation-by-class "${OUTPUT_FILE}"

echo -e "\n=== Eventos customizados com.alura.banking.AgenciaOperation ==="
jfr print --events com.alura.banking.AgenciaOperation "${OUTPUT_FILE}"

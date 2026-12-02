#!/bin/sh
# Junta o nó ao Swarm como worker usando o token publicado pelo manager.
# Uso: swarm-worker.sh <pasta-compartilhada> [timeout-em-segundos]
# Idempotente: se o nó já participa de um Swarm, não faz nada.
set -eu

SHARED_DIR="${1:?informe a pasta compartilhada}"
TIMEOUT="${2:-120}"
TOKEN_FILE="$SHARED_DIR/.swarm/worker-token"

if [ "$(docker info --format '{{.Swarm.LocalNodeState}}')" = "active" ]; then
  echo "[worker] Nó já participa do Swarm."
  exit 0
fi

espera=0
until [ -s "$TOKEN_FILE" ]; do
  if [ "$espera" -ge "$TIMEOUT" ]; then
    echo "[worker] Token não apareceu em ${TIMEOUT}s. O manager foi provisionado?" >&2
    exit 1
  fi
  sleep 2
  espera=$((espera + 2))
done

docker swarm join --token "$(cat "$TOKEN_FILE")" "$(cat "$SHARED_DIR/.swarm/manager-addr")"

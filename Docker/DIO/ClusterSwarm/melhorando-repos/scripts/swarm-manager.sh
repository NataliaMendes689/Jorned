#!/bin/sh
# Inicia o Swarm no manager e publica o token de worker na pasta compartilhada.
# Uso: swarm-manager.sh <ip-do-manager> <pasta-compartilhada>
# Idempotente: se o nó já é manager, apenas republica o token.
set -eu

MANAGER_IP="${1:?informe o IP do manager}"
SHARED_DIR="${2:?informe a pasta compartilhada}"

estado="$(docker info --format '{{.Swarm.LocalNodeState}}')"
if [ "$estado" = "active" ]; then
  echo "[manager] Swarm já ativo neste nó, mantendo o cluster existente."
else
  docker swarm init --advertise-addr "$MANAGER_IP"
fi

mkdir -p "$SHARED_DIR/.swarm"
# Grava em arquivo temporário e renomeia: o worker nunca lê um token pela metade.
docker swarm join-token -q worker > "$SHARED_DIR/.swarm/worker-token.tmp"
echo "$MANAGER_IP:2377" > "$SHARED_DIR/.swarm/manager-addr"
mv "$SHARED_DIR/.swarm/worker-token.tmp" "$SHARED_DIR/.swarm/worker-token"
echo "[manager] Token de worker publicado em $SHARED_DIR/.swarm/"

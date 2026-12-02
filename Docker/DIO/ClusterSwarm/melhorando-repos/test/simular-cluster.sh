#!/bin/bash
# Simula as 4 VMs do Vagrantfile com contêineres docker:dind na mesma rede e IPs,
# e roda os MESMOS scripts de provisionamento para validar o cluster de ponta a ponta.
set -euo pipefail
export MSYS_NO_PATHCONV=1

# pwd -W devolve C:/... no Git Bash do Windows; no Linux cai no pwd comum.
DIR="$(cd "$(dirname "$0")/.." && (pwd -W 2>/dev/null || pwd))"
REDE="swarm-sim"
VOLUME="swarm-sim-vagrant"
NOS=(master node01 node02 node03)
falhas=0

ok()    { echo "  ✔ $1"; }
falha() { echo "  ✘ $1"; falhas=$((falhas + 1)); }
no()    { docker exec "swarm-sim-$1" "${@:2}"; }

limpar() {
  docker rm -f "${NOS[@]/#/swarm-sim-}" >/dev/null 2>&1 || true
  docker network rm "$REDE" >/dev/null 2>&1 || true
  docker volume rm "$VOLUME" >/dev/null 2>&1 || true
}
trap limpar EXIT
limpar

echo "▶ Subindo 4 nós (docker:dind) na rede 10.10.10.0/24"
docker network create --subnet 10.10.10.0/24 "$REDE" >/dev/null
docker volume create "$VOLUME" >/dev/null
for i in "${!NOS[@]}"; do
  docker run -d --privileged --name "swarm-sim-${NOS[$i]}" --hostname "${NOS[$i]}" \
    --network "$REDE" --ip "10.10.10.$((100 + i))" -e DOCKER_TLS_CERTDIR= \
    -v "$VOLUME:/vagrant" docker:29-dind >/dev/null
  docker cp "$DIR/scripts" "swarm-sim-${NOS[$i]}:/scripts"
done
for n in "${NOS[@]}"; do
  for _ in $(seq 1 30); do no "$n" docker info >/dev/null 2>&1 && break; sleep 1; done
done

echo "▶ Worker sem manager falha com mensagem clara"
if no node01 sh /scripts/swarm-worker.sh /tmp/sem-token 2 2>/dev/null; then
  falha "worker deveria falhar sem token"
else
  ok "timeout sem token retorna erro"
fi

echo "▶ Provisionando manager e workers"
no master sh /scripts/swarm-manager.sh 10.10.10.100 /vagrant >/dev/null
for n in node01 node02 node03; do no "$n" sh /scripts/swarm-worker.sh /vagrant 30 >/dev/null & done
wait

prontos="$(no master docker node ls --format '{{.Status}}' | grep -c Ready || true)"
[ "$prontos" = 4 ] && ok "4 nós Ready" || falha "esperava 4 nós Ready, há $prontos"
lider="$(no master docker node ls --filter role=manager --format '{{.Hostname}} {{.ManagerStatus}}')"
[ "$lider" = "master Leader" ] && ok "master é o Leader" || falha "manager inesperado: $lider"
workers="$(no master docker node ls --filter role=worker --format '{{.Hostname}}' | sort | xargs)"
[ "$workers" = "node01 node02 node03" ] && ok "node01..03 são workers" || falha "workers: $workers"

echo "▶ Reprovisionar não duplica nem quebra o cluster"
no master sh /scripts/swarm-manager.sh 10.10.10.100 /vagrant >/dev/null
no node02 sh /scripts/swarm-worker.sh /vagrant >/dev/null
total="$(no master docker node ls -q | wc -l | tr -d ' ')"
[ "$total" = 4 ] && ok "continua com 4 nós" || falha "agora há $total nós"

echo "▶ Deploy da stack de demonstração"
docker cp "$DIR/stack/stack.yml" swarm-sim-master:/stack.yml
no master docker stack deploy -c /stack.yml demo >/dev/null
for _ in $(seq 1 60); do
  [[ "$(no master docker service ls --filter name=demo_web --format '{{.Replicas}}')" == 3/3* ]] && break
  sleep 2
done
replicas="$(no master docker service ls --filter name=demo_web --format '{{.Replicas}}')"
[[ "$replicas" == 3/3* ]] && ok "3/3 réplicas rodando" || falha "réplicas: $replicas"
nos_tasks="$(no master docker service ps demo_web --filter desired-state=running --format '{{.Node}}' | sort | xargs)"
[ "$nos_tasks" = "node01 node02 node03" ] && ok "uma réplica por worker, nenhuma no master" || falha "tasks em: $nos_tasks"
for _ in $(seq 1 15); do no master wget -qO- http://127.0.0.1:8080/ 2>/dev/null | grep -q nginx && break; sleep 2; done
no master wget -qO- http://127.0.0.1:8080/ 2>/dev/null | grep -q nginx \
  && ok "routing mesh responde no master:8080" || falha "routing mesh sem resposta"

echo
[ "$falhas" = 0 ] && echo "Todas as verificações passaram." || { echo "$falhas verificação(ões) falharam."; exit 1; }

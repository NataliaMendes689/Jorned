#!/usr/bin/env bash
# Parte 3: backup com mysqldump, rodando dentro do container MySQL do docker compose.
# Gera um dump só do ecommerce e outro com os dois bancos, sempre com procedures, gatilhos e eventos.
set -euo pipefail
cd "$(dirname "$0")"
COMPOSE="docker compose -f ../melhorando-repos/docker-compose.yml"
DUMP="$COMPOSE exec -T -e MYSQL_PWD=transacoes mysql mysqldump -uroot \
  --single-transaction --routines --triggers --events --skip-dump-date --set-gtid-purged=OFF"

mkdir -p backup
$DUMP ecommerce > backup/ecommerce.sql
$DUMP --databases ecommerce fidelidade > backup/ecommerce_fidelidade.sql
ls -l backup

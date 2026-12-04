#!/usr/bin/env bash
# Parte 3: recovery. Restaura o dump do ecommerce num banco novo e o dump completo por cima dos originais,
# depois compara as contagens e lista procedures, gatilhos e eventos restaurados.
set -euo pipefail
cd "$(dirname "$0")"
COMPOSE="docker compose -f ../melhorando-repos/docker-compose.yml"
MYSQL="$COMPOSE exec -T -e MYSQL_PWD=transacoes mysql mysql -uroot --default-character-set=utf8mb4"

$MYSQL -e "DROP DATABASE IF EXISTS ecommerce_restaurado; CREATE DATABASE ecommerce_restaurado"
$MYSQL ecommerce_restaurado < backup/ecommerce.sql
$MYSQL < backup/ecommerce_fidelidade.sql

$MYSQL -t -e "
SELECT 'ecommerce' AS banco, (SELECT COUNT(*) FROM ecommerce.pedido) AS pedidos,
       (SELECT SUM(estoque) FROM ecommerce.produto) AS estoque
UNION ALL
SELECT 'ecommerce_restaurado', (SELECT COUNT(*) FROM ecommerce_restaurado.pedido),
       (SELECT SUM(estoque) FROM ecommerce_restaurado.produto);
SELECT routine_schema, routine_name FROM information_schema.routines
 WHERE routine_schema IN ('ecommerce', 'ecommerce_restaurado', 'fidelidade');
SELECT trigger_schema, trigger_name FROM information_schema.triggers WHERE trigger_schema = 'fidelidade';
SELECT event_schema, event_name FROM information_schema.events WHERE event_schema = 'fidelidade';"

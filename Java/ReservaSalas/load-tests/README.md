# Testes de Carga (k6)

O script [k6-reserva-salas.js](k6-reserva-salas.js) exercita em conjunto:

- `GET /api/v1/salas` (cache Redis / hit rate)
- `GET /api/v1/reativo/disponibilidade` (WebFlux + scheduler isolado + cache)
- `POST /api/v1/sugestoes` (microserviço Quarkus + chamada REST ao `reserva-salas`)
- `POST /api/v1/reservas` (escritas concorrentes, locks e invalidação de cache)

## Execução com k6 instalado

```powershell
k6 run load-tests/k6-reserva-salas.js
```

## Execução via Docker (sem instalar k6)

Com o ambiente rodando pelo `docker compose up --build`:

```powershell
docker run --rm -i --network host -e BASE_URL=http://localhost:8080 -e SUGESTAO_URL=http://localhost:8081 grafana/k6 run - < load-tests/k6-reserva-salas.js
```

Em paralelo, acompanhe:
- **Métricas Prometheus:** `http://localhost:8080/actuator/prometheus` e `http://localhost:8081/q/metrics`
- **Hit/Miss do Cache:** `http://localhost:8080/api/v1/observabilidade/cache`
- **Traces no Jaeger:** `http://localhost:16686`

# Reserva de Salas

Sistema de gerenciamento de reservas de salas em **Java 21**, evoluído com arquitetura reativa (**Spring WebFlux**), rotinas **Spring Batch**, cache distribuído com **Redis**, observabilidade completa (**Micrometer + OpenTelemetry + Jaeger**), microserviço **Quarkus** de *Sugestão de Horários* e entrega contínua com **Docker**, **Kubernetes**, **k6** e **JFR**.

## Arquitetura (Etapas 1 a 6)

1. **Endpoints reativos (WebFlux + SSE):** controladores não bloqueantes expondo `/api/v1/**`, consultas paginadas e streaming NDJSON com backpressure em `/api/v1/reativo/disponibilidade`, além de Server-Sent Events em `/api/v1/reativo/reservas/eventos`. Operações JPA são isoladas no scheduler dedicado `jpa-blocking` (`ReativoConfig`).
2. **Spring Batch (`ManutencaoDiaria`):** job com três steps transacionais (`limpezaReservasExpiradasStep`, `geracaoLembretesStep` e `consolidacaoDiariaStep`), leitores paginados por `id`, idempotência diária/reprocessamento seguro e agendamento cron (`0 0 2 * * *`).
3. **Cache com Redis:** namespaces (`reserva-salas:<cache>::<chave>`), TTLs diferenciados (`salas-lista` 5 min, `salas-detalhe` 10 min, `disponibilidade` 2 min), invalidação orientada a eventos (`ReservaAlteradaEvent` após commit) e métricas `reserva_salas_cache_gets_total` (hit/miss) e `reserva_salas_cache_evictions_total`.
4. **Observabilidade:** métricas customizadas (`reservas.criadas.total`, `reservas.conflitos.total`, `reservas.canceladas.total`, `reservas.expiradas.total`, `sugestoes.aceitas.total`, `reservas.operacao.latencia`), propagação de `X-Correlation-Id`, logs correlacionados (`traceId`, `spanId`, `correlationId`) e exportação OTLP para Jaeger.
5. **Microserviço Quarkus (`sugestao-horarios-service`):** API REST na porta `8081` que consulta a disponibilidade do `reserva-salas`, pontua salas por aderência de horário, capacidade e localização, suporta build nativo GraalVM e publica eventos `SugestaoAceita` em `/api/v1/eventos/sugestoes-aceitas`.
6. **Kubernetes, CI/CD, Carga e Profiling:** manifests Kustomize em [k8s](k8s/), workflow GitHub Actions em [reserva-salas-ci-cd.yml](../../.github/workflows/reserva-salas-ci-cd.yml), script k6 em [load-tests](load-tests/) e profiling JFR em [profiling](profiling/).

## Requisitos

- Java 21
- Maven 3.9+
- Docker Desktop (para executar PostgreSQL, Redis, Jaeger e os dois serviços juntos)

## Executar localmente

### 1. API principal (`reserva-salas`, porta 8080)

O perfil `dev` usa H2 em memória e cache local em memória (para usar Redis localmente, defina `CACHE_PROVIDER=redis`):

```powershell
mvn spring-boot:run
```

### 2. Microserviço Quarkus (`sugestao-horarios-service`, porta 8081)

```powershell
cd sugestao-horarios-service
mvn quarkus:dev
```

## Executar stack completa com Docker Compose

```powershell
docker compose up --build
```

Serviços iniciados:
- **API Spring Boot (`reserva-salas`):** `http://localhost:8080`
- **Microserviço Quarkus (`sugestao-horarios`):** `http://localhost:8081`
- **Jaeger UI (traces distribuídos):** `http://localhost:16686`
- **PostgreSQL:** `localhost:5432` | **Redis:** `localhost:6379`

### Build nativo com GraalVM / Mandrel (Quarkus)

```powershell
cd sugestao-horarios-service
docker build -f Dockerfile.native -t sugestao-horarios:native .
```

Ou com GraalVM instalado localmente:

```powershell
mvn -B -Pnative -DskipTests package
```

## Principais rotas

### `reserva-salas` (`http://localhost:8080`)

| Área | Rotas |
| --- | --- |
| Salas / Usuários / Reservas | `GET/POST /api/v1/salas`, `GET/PUT/DELETE /api/v1/salas/{id}`, `GET/POST /api/v1/usuarios`, `GET/PUT/DELETE /api/v1/usuarios/{id}`, `GET/POST /api/v1/reservas`, `GET/PUT /api/v1/reservas/{id}`, `POST /api/v1/reservas/{id}/cancelamento` |
| Reativo + SSE | `GET /api/v1/reativo/disponibilidade?inicio=...&fim=...&capacidadeMinima=...&localizacao=...`, `GET /api/v1/reativo/disponibilidade/stream` (NDJSON), `GET /api/v1/reativo/reservas/eventos` (SSE) |
| Spring Batch | `POST /api/v1/batch/manutencao-diaria`, `GET /api/v1/batch/consolidacoes`, `GET /api/v1/batch/lembretes` |
| Eventos & Observabilidade | `POST/GET /api/v1/eventos/sugestoes-aceitas`, `GET /api/v1/observabilidade/cache`, `GET /actuator/prometheus`, `GET /actuator/health` |

### `sugestao-horarios-service` (`http://localhost:8081`)

| Recurso | Rota | Critérios do algoritmo |
| --- | --- | --- |
| Sugerir horários | `POST /api/v1/sugestoes` | Horário (`+50 - 0.25/min` de deslocamento), capacidade (`+30 - 2/assento excedente`) e localização (`+25` se compatível), com fallback amplo |
| Aceitar sugestão | `POST /api/v1/sugestoes/{sugestaoId}/aceitar` | Cria reserva opcionalmente e publica `SugestaoAceita` |
| Eventos e métricas | `GET /api/v1/sugestoes/eventos`, `GET /q/metrics`, `GET /q/health` | Trilha local de eventos e métricas Prometheus |

## Kubernetes, Testes de Carga e Profiling

- **Kubernetes:** valide com `kubectl kustomize k8s` e aplique com `kubectl apply -k k8s`.
- **Testes de carga:** veja [load-tests/README.md](load-tests/README.md).
- **Profiling:** veja [profiling/README.md](profiling/README.md).

## Verificação

```powershell
# API principal
mvn -B test
mvn -B package

# Microserviço Quarkus
mvn -f sugestao-horarios-service/pom.xml -B test
mvn -f sugestao-horarios-service/pom.xml -B package
```

# BankingService — Quarkus Reativo, Redis, Kafka + Avro, Multi SSE e Observabilidade

Serviço reativo não bloqueante em **Java 21** e **Quarkus 3.15.1** (`RESTEasy Reactive`, `Hibernate Reactive Panache`, `PostgreSQL`, `Vert.x Mutiny Redis Client`, `SmallRye Kafka` com schema **Avro** / Confluent Schema Registry, `Micrometer/Prometheus`, `OpenAPI` e `SmallRye Health`), integrando com o serviço [`BankingValidation`](../BankingValidation/).

## Principais funcionalidades e melhorias

- **Cache reativo com Redis ([`RedisCacheService`](src/main/java/com/alura/agencias/service/cache/RedisCacheService.java) e [`AgenciaService`](src/main/java/com/alura/agencias/service/AgenciaService.java)):** `buscarPorId` consulta primeiro o Redis (`agencia_{id}`), registra métricas (`agencia_busca_cache_count` e `agencia_cache_hit_count`), popula o cache em miss com TTL de 3600s usando `switchTo(() -> buscarNoBanco(...))` preguiçoso, recupera de falhas do Redis sem quebrar a leitura e invalida a chave em `alterar`/`deletar`.
- **Streaming reativo com Mutiny `Multi` ([`AgenciaController`](src/main/java/com/alura/agencias/controller/AgenciaController.java)):** endpoint SSE `GET /agencias/stream` (`text/event-stream`) emitindo agências via `Multi<Agencia>` de forma não bloqueante no Event Loop Vert.x.
- **Métricas e tratamento reativo de erros ([`AgenciaExceptionMapper`](src/main/java/com/alura/agencias/exception/AgenciaExceptionMapper.java)):** Bean Validation (`@Valid`, `@NotBlank`, `@NotNull`), retorno `404` quando recurso não existe, mapeamento de `AgenciaNaoAtivaOuNaoEncontradaException` para HTTP `422`, OpenAPI em `/api-docs` e Health em `/q/health`.
- **Consumer Avro/Kafka limpo ([`RemoverAgenciaService`](src/main/java/com/alura/agencias/service/messaging/RemoverAgenciaService.java)):** validação de payload Avro e cadeia Mutiny reativa para remoção automática ao receber eventos de inativação.
- **Testes unitários, reativos e concorrentes:** [`AgenciaServiceTest`](src/test/java/com/alura/agencias/service/AgenciaServiceTest.java), [`RemoverAgenciaServiceTest`](src/test/java/com/alura/agencias/service/messaging/RemoverAgenciaServiceTest.java) e [`AgenciaControllerTest`](src/test/java/com/alura/agencias/controller/AgenciaControllerTest.java) (incluindo SSE `/agencias/stream` e 20 requisições simultâneas sem bloqueio).
- **Docker Compose e CI:** [`docker-compose.yml`](docker-compose.yml) com `postgres:16-alpine`, `redis:7-alpine`, Prometheus e [`.github/workflows/banking-service-ci.yml`](../../.github/workflows/banking-service-ci.yml).

## Verificação local

```powershell
mvn -B clean test package
```

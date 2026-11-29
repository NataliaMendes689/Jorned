# BankingService — Quarkus Reativo, Kafka + Avro, Métricas Micrometer e Prometheus

Serviço reativo em **Java 21** e **Quarkus 3.15.1** (`RESTEasy Reactive`, `Hibernate Reactive Panache`, `PostgreSQL`, `SmallRye Kafka` com schema **Avro** / Confluent Schema Registry, `Micrometer/Prometheus`, `OpenAPI` e `SmallRye Health`), importado de `alura-cursos/banking-service` (`primeira_aula_curso_3`) e evoluído com correções de métricas, tratamento de erros e testes reativos reais.

## Principais melhorias sobre a base original

- **Correção de métrica em [`AgenciaService`](src/main/java/com/alura/agencias/service/AgenciaService.java):** removido o `.invoke(t -> counter.increment())` indevido que incrementava `agencia_nao_adicionada_count` mesmo para agências ativas; agora o contador de falha só sobe quando a consulta cadastral retorna vazio ou `INATIVO`, e `agencia_adicionada_count` sobe exclusivamente após o `persist`.
- **REST completo, validação e `404`/`422` ([`AgenciaController`](src/main/java/com/alura/agencias/controller/AgenciaController.java) & [`AgenciaExceptionMapper`](src/main/java/com/alura/agencias/exception/AgenciaExceptionMapper.java)):** Bean Validation (`@Valid`, `@NotBlank`, `@NotNull`), novo endpoint `GET /agencias`, retorno `404` quando recurso não existe em `GET`/`PUT`/`DELETE`, mapeamento de `AgenciaNaoAtivaOuNaoEncontradaException` para `422`, mais OpenAPI em `/api-docs` e Health em `/q/health`.
- **Consumer Avro/Kafka limpo ([`RemoverAgenciaService`](src/main/java/com/alura/agencias/service/messaging/RemoverAgenciaService.java)):** validação segura de `mensagem`/`cnpj`, remoção de código comentado e URL do Schema Registry parametrizável (`QUARKUS_SCHEMA_REGISTRY_URL`).
- **Testes reativos determinísticos:** [`AgenciaServiceTest`](src/test/java/com/alura/agencias/services/AgenciaServiceTest.java) reescrito com `UniAssertSubscriber` (substituindo `Vertx.vertx().runOnContext` não aguardado) validando regras e contadores Micrometer, além do novo [`RemoverAgenciaServiceTest`](src/test/java/com/alura/agencias/services/RemoverAgenciaServiceTest.java) para mensagens Avro.
- **Docker Compose e CI:** [`docker-compose.yml`](docker-compose.yml) com build local JVM e `healthcheck` no PostgreSQL, além de [`.github/workflows/banking-service-ci.yml`](../../.github/workflows/banking-service-ci.yml).

## Verificação local

```powershell
mvn -B test package
```

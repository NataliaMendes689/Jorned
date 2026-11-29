# BankingValidation — Quarkus Reativo, Mutiny Streaming e Kafka + Avro Producer

Serviço reativo complementar ao [`BankingService`](../BankingService/), desenvolvido em **Java 21** e **Quarkus 3.15.1** (`RESTEasy Reactive`, `Hibernate Reactive Panache`, `PostgreSQL`, `SmallRye Kafka` + `Vert.x Kafka Producer` com schema **Avro** / Confluent Schema Registry, `Bean Validation`, `Micrometer/Prometheus`, `OpenAPI` e `SmallRye Health`), importado de `alura-cursos/banking-validation` (`segunda_aula_curso_3`) e evoluído com camada de serviço dedicada, streaming `Multi` e testes reativos/concorrentes.

## Principais melhorias sobre a base original

- **Camada de serviço completa ([`SituacaoCadastralService`](src/main/java/br/com/alura/service/SituacaoCadastralService.java)):** desacoplamento do repositório no controller, suporte a `cadastrar`, `buscarTodos`, `buscarPorCnpj`, streaming reativo `Multi<Agencia>` e publicação condicionada ao sucesso do `update`.
- **Streaming SSE com `Multi` e validação REST ([`SituacaoCadastralController`](src/main/java/br/com/alura/controller/SituacaoCadastralController.java)):** `@NonBlocking`, `@Valid` na entidade [`Agencia`](src/main/java/br/com/alura/domain/Agencia.java), retorno `201 Created`, `204 No Content` em consultas inexistentes, `404 Not Found` no `PUT` e endpoint SSE `/situacao-cadastral/stream`.
- **Producer Avro/Kafka configurável ([`InativarAgenciaProducer`](src/main/java/br/com/alura/messaging/InativarAgenciaProducer.java) e [`KafkaConfiguration`](src/main/java/br/com/alura/messaging/configuration/KafkaConfiguration.java)):** tópico parametrizado (`remover-agencia-avro`, alinhado com o consumer de `BankingService`), inicialização preguiçosa e `@PreDestroy` para encerramento seguro do `KafkaProducer`, além de verificação null-safe da situação cadastral.
- **Testes unitários e `@QuarkusTest` concorrentes:** suíte com `SituacaoCadastralServiceTest`, `InativarAgenciaProducerTest` e `SituacaoCadastralControllerTest` (incluindo SSE e 20 requisições simultâneas sem bloqueio).
- **CI dedicado:** [`.github/workflows/banking-validation-ci.yml`](../../.github/workflows/banking-validation-ci.yml).

## Verificação local

```powershell
mvn -B clean test package
```

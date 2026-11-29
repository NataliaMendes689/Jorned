# BankingValidation — Quarkus Reativo, Mutiny Streaming e Kafka + Avro Producer

Serviço reativo complementar ao [`BankingService`](../BankingService/), desenvolvido em **Java 21** e **Quarkus 3.15.1** (`RESTEasy Reactive`, `Hibernate Reactive Panache`, `PostgreSQL`, `SmallRye Kafka` + `Vert.x Kafka Producer` com schema **Avro** / Confluent Schema Registry, `Bean Validation`, `Micrometer/Prometheus`, `OpenAPI` e `SmallRye Health`), importado de `alura-cursos/banking-validation` (`segunda_aula_curso_3`) e evoluído com camada de serviço dedicada, streaming `Multi` e testes reativos/concorrentes.

## Principais melhorias sobre a base original

- **Camada de serviço completa ([`SituacaoCadastralService`](src/main/java/br/com/alura/service/SituacaoCadastralService.java)):** desacoplamento do repositório no controller, suporte a `cadastrar`, `buscarTodos`, `buscarPorCnpj`, streaming reativo `Multi<Agencia>` e publicação condicionada ao sucesso do `update`.
- **Streaming SSE com `Multi` e validação REST ([`SituacaoCadastralController`](src/main/java/br/com/alura/controller/SituacaoCadastralController.java)):** `@NonBlocking`, `@Valid` na entidade [`Agencia`](src/main/java/br/com/alura/domain/Agencia.java), retorno `201 Created`, `204 No Content` em consultas inexistentes, `404 Not Found` no `PUT` e endpoint SSE `/situacao-cadastral/stream`.
- **Producer Avro/Kafka configurável ([`InativarAgenciaProducer`](src/main/java/br/com/alura/messaging/InativarAgenciaProducer.java) e [`KafkaConfiguration`](src/main/java/br/com/alura/messaging/configuration/KafkaConfiguration.java)):** tópico parametrizado (`remover-agencia-avro`, alinhado com o consumer de `BankingService`), inicialização preguiçosa e `@PreDestroy` para encerramento seguro do `KafkaProducer`, além de verificação null-safe da situação cadastral.
- **Testes unitários e `@QuarkusTest` concorrentes:** suíte com `SituacaoCadastralServiceTest`, `InativarAgenciaProducerTest` e `SituacaoCadastralControllerTest` (incluindo SSE e 20 requisições simultâneas sem bloqueio).
- **CI dedicado:** [`.github/workflows/banking-validation-ci.yml`](../../.github/workflows/banking-validation-ci.yml).

## Observabilidade (Logs JSON, Métricas Micrometer & Tracing OpenTelemetry)

- **Logs estruturados e contexto ([`CorrelationIdFilter`](src/main/java/br/com/alura/observability/CorrelationIdFilter.java)):** `quarkus-logging-json` com `service=banking-validation`, níveis `DEBUG`/`INFO`/`WARN`/`ERROR` e propagação de `X-Correlation-Id` no `MDC` + atributo `correlation.id` no span OpenTelemetry.
- **Métricas de negócio e Prometheus (`/metrics`):** contadores `situacao_cadastral_cadastrada_count`, `situacao_cadastral_alterada_count`, `situacao_cadastral_inativada_count` e `situacao_cadastral_nao_encontrada_count` em [`SituacaoCadastralService`](src/main/java/br/com/alura/service/SituacaoCadastralService.java).
- **Tracing distribuído (OpenTelemetry):** `quarkus-opentelemetry` exportando spans via OTLP HTTP para o collector e span customizado `alterarSituacaoCadastral` com atributos de CNPJ, status e quantidade de registros atualizados.

## Verificação local

```powershell
mvn -B clean test package
```

## Imagem Nativa (GraalVM / AoT)

- **Registro explícito e construtor público:** [`Agencia`](src/main/java/br/com/alura/domain/Agencia.java) anotada com `@RegisterForReflection` e construtor público sem argumentos.
- **Inicialização em build-time (AoT) para Avro/Schema Registry:** `quarkus.native.additional-build-args` em [`application.properties`](src/main/resources/application.properties) com `--initialize-at-build-time` para `ReflectData`, `ReflectData$AllowNull`, `ProcessHandleImpl` e `AvroSchemaUtils`.

```powershell
# Com GraalVM instalado localmente:
mvn -B package -Pnative -DskipTests

# Via container Docker sem GraalVM local:
mvn -B package -Pnative -Dquarkus.native.container-build=true -DskipTests
```

## Profiling (VisualVM, Java Flight Recorder & JMC)

Para monitorar CPU, Heap, Threads e GC no VisualVM ou coletar gravações `.jfr` para análise no JDK Mission Control (seguindo o mesmo roteiro documentado em [`BankingService/profiling/PROFILING_REPORT.md`](../BankingService/profiling/PROFILING_REPORT.md)):

```powershell
mvn -B package -DskipTests
java -XX:StartFlightRecording=name=banking-validation,settings=default,disk=true,maxsize=100m,dumponexit=true,filename=banking-validation.jfr `
     -Djava.util.logging.manager=org.jboss.logmanager.LogManager `
     -jar target\quarkus-app\quarkus-run.jar
```

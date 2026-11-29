# BankingService — Quarkus Reativo, Redis, Kafka + Avro, Multi SSE e Observabilidade

![Banking Ecosystem](../../docs/capas/01-banking-ecosystem-quarkus.png)

Serviço reativo não bloqueante em **Java 21** e **Quarkus 3.15.1** (`RESTEasy Reactive`, `Hibernate Reactive Panache`, `PostgreSQL`, `Vert.x Mutiny Redis Client`, `SmallRye Kafka` com schema **Avro** / Confluent Schema Registry, `Micrometer/Prometheus`, `OpenAPI` e `SmallRye Health`), integrando com o serviço [`BankingValidation`](../BankingValidation/).

## Principais funcionalidades e melhorias

- **Cache reativo com Redis ([`RedisCacheService`](src/main/java/com/alura/agencias/service/cache/RedisCacheService.java) e [`AgenciaService`](src/main/java/com/alura/agencias/service/AgenciaService.java)):** `buscarPorId` consulta primeiro o Redis (`agencia_{id}`), registra métricas (`agencia_busca_cache_count` e `agencia_cache_hit_count`), popula o cache em miss com TTL de 3600s usando `switchTo(() -> buscarNoBanco(...))` preguiçoso, recupera de falhas do Redis sem quebrar a leitura e invalida a chave em `alterar`/`deletar`.
- **Streaming reativo com Mutiny `Multi` ([`AgenciaController`](src/main/java/com/alura/agencias/controller/AgenciaController.java)):** endpoint SSE `GET /agencias/stream` (`text/event-stream`) emitindo agências via `Multi<Agencia>` de forma não bloqueante no Event Loop Vert.x.
- **Métricas e tratamento reativo de erros ([`AgenciaExceptionMapper`](src/main/java/com/alura/agencias/exception/AgenciaExceptionMapper.java)):** Bean Validation (`@Valid`, `@NotBlank`, `@NotNull`), retorno `404` quando recurso não existe, mapeamento de `AgenciaNaoAtivaOuNaoEncontradaException` para HTTP `422`, OpenAPI em `/api-docs` e Health em `/q/health`.
- **Consumer Avro/Kafka limpo ([`RemoverAgenciaService`](src/main/java/com/alura/agencias/service/messaging/RemoverAgenciaService.java)):** validação de payload Avro e cadeia Mutiny reativa para remoção automática ao receber eventos de inativação.
- **Testes unitários, reativos e concorrentes:** [`AgenciaServiceTest`](src/test/java/com/alura/agencias/service/AgenciaServiceTest.java), [`RemoverAgenciaServiceTest`](src/test/java/com/alura/agencias/service/messaging/RemoverAgenciaServiceTest.java) e [`AgenciaControllerTest`](src/test/java/com/alura/agencias/controller/AgenciaControllerTest.java) (incluindo SSE `/agencias/stream` e 20 requisições simultâneas sem bloqueio).
- **Docker Compose e CI:** [`docker-compose.yml`](docker-compose.yml) com `postgres:16-alpine`, `redis:7-alpine`, `otel-collector`, `jaeger` (`16686`), `prometheus` (`9090`), `loki` (`3100`), `grafana` (`3000`) e [`.github/workflows/banking-service-ci.yml`](../../.github/workflows/banking-service-ci.yml).

## Observabilidade (Logs JSON, Métricas Prometheus & Tracing OpenTelemetry)

- **Logs estruturados e contexto ([`CorrelationIdFilter`](src/main/java/com/alura/agencias/observability/CorrelationIdFilter.java)):** `quarkus-logging-json` com campo adicional `service=banking-service`, níveis `DEBUG`/`INFO`/`WARN`/`ERROR` configurados e propagação de `X-Correlation-Id` via `MDC` (`correlationId`) + atributo `correlation.id` no span ativo (além de `traceId`/`spanId` do OpenTelemetry).
- **Métricas de negócio (Micrometer + [`prometheus.yml`](prometheus.yml)):** contadores `agencia_adicionada_count`, `agencia_nao_adicionada_count`, `agencia_alterada_count`, `agencia_deletada_count`, `agencia_busca_cache_count` e `agencia_cache_hit_count` expostos em `/metrics`.
- **Tracing distribuído ([`otel-collector-config.yaml`](otel-collector-config.yaml) & `AgenciaService`):** `quarkus-opentelemetry` exportando via OTLP HTTP (`4318`) para o OpenTelemetry Collector -> Jaeger, com span customizado `cadastrarAgencia`, eventos e registro de exceções sem bloquear o Event Loop Vert.x.
- **Centralização e dashboards ([`docker-compose.yml`](docker-compose.yml)):** Prometheus (`:9090` coletando `/metrics` de `BankingService` e `BankingValidation`), Jaeger UI (`:16686`), Loki (`:3100`) e Grafana (`:3000`).

## Verificação local

```powershell
mvn -B clean test package
```

## Imagem Nativa (GraalVM / AoT) vs JVM (JIT)

| Aspecto | JVM Tradicional (JIT) | Imagem Nativa GraalVM (AoT) |
|---|---|---|
| Compilação | Bytecode compilado sob demanda em runtime pelo JIT | Binário nativo compilado antecipadamente (AoT) em build |
| Startup | Centenas de ms a vários segundos (classloading + JIT) | Dezenas de ms (heap snapshot pré-inicializado) |
| Uso de memória | Maior (metadados da JVM, code cache JIT, GC) | Bem menor (sem compilador JIT em runtime) |
| Reflection / Mundo Fechado | Dinâmica livre em runtime | Requer análise estática e registro explícito (`@RegisterForReflection`, `@JsonCreator`) |
| Tempo de build | Rápido | Mais lento e com maior consumo de CPU/RAM durante o `native-image` |

### Ajustes realizados para AoT e redução de reflection

- **Registro explícito (`@RegisterForReflection`):** entidades [`Agencia`](src/main/java/com/alura/agencias/domain/Agencia.java) e [`Endereco`](src/main/java/com/alura/agencias/domain/Endereco.java) (com construtores públicos sem argumentos para Jackson/Hibernate) e DTOs [`AgenciaHttp`](src/main/java/com/alura/agencias/domain/http/AgenciaHttp.java), [`SituacaoCadastral`](src/main/java/com/alura/agencias/domain/http/SituacaoCadastral.java) e [`AgenciaMessage`](src/main/java/com/alura/agencias/domain/messaging/AgenciaMessage.java).
- **Desserialização sem nomes de parâmetro em runtime:** [`AgenciaHttp`](src/main/java/com/alura/agencias/domain/http/AgenciaHttp.java) anotado com `@JsonCreator` e `@JsonProperty`.
- **Inicialização em build-time para Avro/Schema Registry:** `quarkus.native.additional-build-args` em [`application.properties`](src/main/resources/application.properties) configurando `--initialize-at-build-time` para `ReflectData`, `ReflectData$AllowNull`, `ProcessHandleImpl` e `AvroSchemaUtils`.

### Como gerar o executável nativo

```powershell
# Com GraalVM instalado localmente:
mvn -B package -Pnative -DskipTests

# Via container Docker sem GraalVM local:
mvn -B package -Pnative -Dquarkus.native.container-build=true -DskipTests
```

## Profiling (VisualVM, Java Flight Recorder & JDK Mission Control)

- **Evento JFR de negócio ([`AgenciaJfrEvent`](src/main/java/com/alura/agencias/observability/AgenciaJfrEvent.java)):** grava `com.alura.banking.AgenciaOperation` (categoria `BankingService / Business`) sem overhead de stack trace, capturando operação, CNPJ/ID, `cacheHit`, `outcome`, `errorType` e thread de execução em [`AgenciaService`](src/main/java/com/alura/agencias/service/AgenciaService.java).
- **Testes automatizados de profiling:** [`JfrProfilingTest`](src/test/java/com/alura/agencias/profiling/JfrProfilingTest.java) e [`AgenciaProfilingTest`](src/test/java/com/alura/agencias/profiling/AgenciaProfilingTest.java) executam rajadas concorrentes gravando `.jfr` em `target/profiling/` e validando eventos JFR reais da JVM e da aplicação.
- **Scripts de execução e captura sob demanda:**
  - Startup produtivo com JFR + log de GC (e `-EnableJmx` opcional para VisualVM/JMC): [`start-with-jfr.ps1`](profiling/start-with-jfr.ps1) / [`start-with-jfr.sh`](profiling/start-with-jfr.sh).
  - Gravação dinâmica via `jcmd JFR.start`, `jstat -gcutil`, `Thread.print` e relatórios `jfr view`: [`profile-jfr.ps1`](profiling/profile-jfr.ps1) / [`profile-jfr.sh`](profiling/profile-jfr.sh).
- **Relatório e diagnóstico completo:** veja métricas reais medidas no JDK 21, passo a passo para **VisualVM**, **JDK Mission Control** (*Flame Graphs*, *TLAB Allocations*, *Thread Contention*) e insights de gargalos em [`profiling/PROFILING_REPORT.md`](profiling/PROFILING_REPORT.md).

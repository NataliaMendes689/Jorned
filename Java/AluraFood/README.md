# AluraFood — Microsserviços com Service Discovery, API Gateway, OpenFeign, Circuit Breaker, Mensageria RabbitMQ e AWS CDK

![AluraFood](../../docs/capas/03-alurafood-spring-cloud-aws.png)

Ecossistema completo de microsserviços em **Spring Boot (2.6.7 / 2.7.3)** e **Spring Cloud 2021.0.2**, com mensageria assíncrona via **RabbitMQ** e infraestrutura como código em **AWS CDK v2 (Java 21)**:

- [`server`](server/) — **Eureka Discovery Server** (`@EnableEurekaServer`) na porta `8081`.
- [`gateway`](gateway/) — **Spring Cloud Gateway** (`@EnableEurekaClient`) na porta `8082`, com roteamento dinâmico via Eureka (`spring.cloud.gateway.discovery.locator.enabled=true`).
- [`pagamentos`](pagamentos/) — **Microsserviço de Pagamentos** (`pagamentos-ms`, `@EnableEurekaClient`, `@EnableFeignClients`, `server.port=0`), com CRUD, JPA/Flyway, cliente OpenFeign ([`PedidoClient`](pagamentos/src/main/java/br/com/alurafood/pagamentos/http/PedidoClient.java)), Resilience4j `@CircuitBreaker` (fallback `CONFIRMADO_SEM_INTEGRACAO`) e publisher RabbitMQ ([`PagamentoEventPublisher`](pagamentos/src/main/java/br/com/alurafood/pagamentos/amqp/PagamentoEventPublisher.java)) enviando eventos persistentes e sanitizados (sem CVV) para a fanout exchange `pagamentos.ex`.
- [`pedidos`](pedidos/) — **Microsserviço de Pedidos** (`pedidos-ms`, `@EnableEurekaClient`, `server.port=0`), com CRUD, JPA/Flyway, aprovação síncrona (`PUT /pedidos/{id}/pago`), consumidor RabbitMQ na fila durável `pagamentos.detalhes-pedido` com conciliação idempotente de pagamento, DLX direta `pagamentos.dlx` e DLQ dedicada `pagamentos.detalhes-pedido-dlq`, além de [`Dockerfile`](pedidos/Dockerfile) multi-stage pronto para Amazon ECR.
- [`avaliacao`](avaliacao/) — **Microsserviço de Avaliação** (`avaliacao-ms`, porta `8085`), consumidor fanout da `pagamentos.ex` na fila durável `pagamentos.detalhes-avaliacao` com retry exponencial (`3` tentativas), DLQ dedicada (`pagamentos.detalhes-avaliacao-dlq` via `DirectExchange` `pagamentos.dlx`), registro idempotente por `pagamentoId` e endpoints REST (`GET /avaliacoes` e `GET /avaliacoes/{pagamentoId}`).
- [`infra-aws`](infra-aws/) — **AWS CDK (Java 21)** com 5 stacks (`AluraVpc`, `AluraEcr`, `AluraCluster`, `AluraRds`, `AluraService`), suporte a `-c env=dev|prod`, Secrets Manager, Auto Scaling, CloudWatch Alarms e SNS. Veja os detalhes no [README de infra-aws](infra-aws/README.md).

## Requisitos

- Java 17+ (microsserviços) e Java 21 + Node.js 20+ (infraestrutura AWS CDK)
- Maven 3.8+
- Docker e Docker Compose (para subir MySQL e RabbitMQ via [`docker-compose.yml`](docker-compose.yml))

## Topologia RabbitMQ

- **Fanout Exchange durável (`pagamentos.ex`):** recebe eventos persistentes de criação, confirmação e confirmação offline de pagamento e faz broadcast para `pagamentos.detalhes-pedido` e `pagamentos.detalhes-avaliacao`.
- **Direct Dead Letter Exchange durável (`pagamentos.dlx`):** roteia mensagens rejeitadas após retry exponencial exclusivamente para a DLQ de cada serviço (`pagamentos.detalhes-pedido-dlq` ou `pagamentos.detalhes-avaliacao-dlq`), evitando mistura entre domínios.
- **Retry exponencial:** até `3` tentativas (`2s -> 4s -> 8s`) com `default-requeue-rejected=false`. O cartão de número `"0000"` no `avaliacao-ms` continua simulando falha para demonstrar o fluxo até a DLQ.

## Como executar localmente (ordem recomendada)

1. **Subir MySQL (`3306`) e RabbitMQ (`5672` / Management UI `http://localhost:15672`):**
   ```powershell
   docker compose up -d
   ```

2. **Subir o Eureka Server (`http://localhost:8081`):**
   ```powershell
   mvn -f server/pom.xml spring-boot:run
   ```

3. **Subir o API Gateway (`http://localhost:8082`):**
   ```powershell
   mvn -f gateway/pom.xml spring-boot:run
   ```

4. **Subir os microsserviços (`pagamentos-ms`, `pedidos-ms` e `avaliacao-ms`):**
   ```powershell
   mvn -f pagamentos/pom.xml spring-boot:run
   mvn -f pedidos/pom.xml spring-boot:run
   mvn -f avaliacao/pom.xml spring-boot:run
   ```
   `pagamentos-ms` e `pedidos-ms` usam `server.port=0` e `eureka.instance.instance-id=${spring.application.name}:${random.int}`, permitindo múltiplas instâncias roteadas pelo Gateway em `/pagamentos-ms/...` e `/pedidos-ms/...`. O `avaliacao-ms` responde na porta `8085` (`GET /avaliacoes`).

## Verificação

```powershell
mvn -f server/pom.xml -B test
mvn -f gateway/pom.xml -B test
mvn -f pagamentos/pom.xml -B test "-Dtest=AluraFoodPagamentosConfigTest,PagamentoAmqpTest"
mvn -f pedidos/pom.xml -B test "-Dtest=EurekaSelfRegistrationTest,PedidoAmqpTest"
mvn -f avaliacao/pom.xml -B test
mvn -f infra-aws/pom.xml -B test
```

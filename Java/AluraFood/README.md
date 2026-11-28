# AluraFood — Microsserviços com Service Discovery, API Gateway, OpenFeign e Circuit Breaker

Ecossistema completo de microsserviços em **Spring Boot 2.6.7** e **Spring Cloud 2021.0.2**:

- [`server`](server/) — **Eureka Discovery Server** (`@EnableEurekaServer`) na porta `8081`.
- [`gateway`](gateway/) — **Spring Cloud Gateway** (`@EnableEurekaClient`) na porta `8082`, com roteamento dinâmico via Eureka (`spring.cloud.gateway.discovery.locator.enabled=true`).
- [`pagamentos`](pagamentos/) — **Microsserviço de Pagamentos** (`pagamentos-ms`, `@EnableEurekaClient`, `@EnableFeignClients`, `server.port=0`), com CRUD, JPA/Flyway, cliente OpenFeign ([`PedidoClient`](pagamentos/src/main/java/br/com/alurafood/pagamentos/http/PedidoClient.java)) e Resilience4j `@CircuitBreaker` com fallback para `CONFIRMADO_SEM_INTEGRACAO`.
- [`pedidos`](pedidos/) — **Microsserviço de Pedidos** (`pedidos-ms`, `@EnableEurekaClient`, `server.port=0`), com CRUD, JPA/Flyway e aprovação de pagamento (`PUT /pedidos/{id}/pago`).

## Requisitos

- Java 17+
- Maven 3.8+
- MySQL em execução na porta `3306` (bancos `alurafood-pagamento` e `alurafood-pedidos` criados automaticamente via `createDatabaseIfNotExist=true`).

## Como executar (ordem recomendada)

1. **Subir o Eureka Server (`http://localhost:8081`):**
   ```powershell
   mvn -f server/pom.xml spring-boot:run
   ```

2. **Subir o API Gateway (`http://localhost:8082`):**
   ```powershell
   mvn -f gateway/pom.xml spring-boot:run
   ```

3. **Subir os microsserviços (`pagamentos-ms` e `pedidos-ms`):**
   ```powershell
   mvn -f pagamentos/pom.xml spring-boot:run
   mvn -f pedidos/pom.xml spring-boot:run
   ```
   Ambos usam `server.port=0` e `eureka.instance.instance-id=${spring.application.name}:${random.int}`, permitindo múltiplas instâncias registradas automaticamente no Eureka e roteadas pelo Gateway em `/pagamentos-ms/...` e `/pedidos-ms/...`.

## Verificação

```powershell
mvn -f server/pom.xml -B test
mvn -f gateway/pom.xml -B test
mvn -f pagamentos/pom.xml -B test "-Dtest=AluraFoodPagamentosConfigTest"
mvn -f pedidos/pom.xml -B test "-Dtest=EurekaSelfRegistrationTest"
```

# ReservaSalas Microsserviços — Checkpoint Back-End Java (Nível 2)

![ReservaSalas](../../docs/capas/02-reservasalas-microservices.png)

Evolução do projeto de **Reserva de Salas** para uma arquitetura de microsserviços em **Java 21** e **Spring Boot 3.4.6**, cobrindo as 6 etapas do desafio do Nível 2 da Carreira Back-End Java:

```mermaid
flowchart LR
    Client(["Cliente REST"]) --> UserSvc["user-service (:8081)<br/>JWT + Perfis USER/ADMIN + 2FA TOTP"]
    Client --> RoomSvc["room-service (:8082)<br/>Catálogo de Salas"]
    Client --> BookingSvc["booking-service (:8083)<br/>Reservas & Conflitos"]
    BookingSvc -->|"GET /api/v1/salas/{id}<br/>timeout 2s/3s + Bearer JWT"| RoomSvc
    BookingSvc -->|"AFTER_COMMIT: ReservaCriada"| RMQ["RabbitMQ (reservas.ex -> reservas.notificacoes)"]
    BookingSvc -->|"AFTER_COMMIT: ReservaRegistrada"| Kafka["Kafka (reservas.analise)"]
    RMQ --> Notif["NotificacaoReservaConsumer (idempotente)"]
    Kafka --> Analise["AnaliseReservaConsumer (idempotente)"]
```

## Etapas implementadas

1. **Etapa 1 — Refatoração para Microsserviços:**
   - [`user-service`](user-service/): registro, login, perfis `USER`/`ADMIN`, TOTP 2FA e revogação de tokens.
   - [`room-service`](room-service/): catálogo de salas (`/api/v1/salas`), leitura autenticada e gestão restrita a `ADMIN`.
   - [`booking-service`](booking-service/): criação/consulta/cancelamento de reservas (`/api/v1/reservas`), detecção de conflito de horário e consulta síncrona ao `room-service` via `RestClient` com timeouts configurados (`connect=2s`, `read=3s`).
2. **Etapa 2 — Segurança com Spring Security:** autenticação stateless via JWT, `@EnableMethodSecurity` com `@PreAuthorize`, checagem de propriedade no cancelamento de reservas e respostas JSON padronizadas para `401` e `403`.
3. **Etapa 3 — 2FA Local via TOTP (RFC 6238):**
   - Implementado em [`TotpService`](user-service/src/main/java/br/com/alura/reservasalas/users/service/TotpService.java) e [`AuthController`](user-service/src/main/java/br/com/alura/reservasalas/users/controller/AuthController.java):
     - `POST /api/v1/auth/2fa/ativar` gera segredo Base32 e URI `otpauth://totp/...` (mantendo `totpAtivo=false` até a confirmação).
     - `POST /api/v1/auth/2fa/confirmar` valida o código de 6 dígitos e ativa o segundo fator.
     - `POST /api/v1/auth/login` exige `codigoTotp` quando `totpAtivo=true`, retornando `401` com `requer2fa: true` se ausente/inválido.
     - `POST /api/v1/auth/2fa/desativar` permite reverter e remover o segredo; `POST /api/v1/auth/logout` persiste o `jti` revogado.
4. **Etapa 4 — Mensageria RabbitMQ e Kafka:**
   - Publicação via `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` somente após persistência bem-sucedida da reserva.
   - **RabbitMQ (`ReservaCriadaEvent`):** exchange `reservas.ex` -> fila `reservas.notificacoes` para envio de notificações.
   - **Kafka (`ReservaRegistradaEvent`):** tópico `reservas.analise` com chave de partição por `salaId` para consolidação analítica.
   - Consumidores com controle de idempotência baseado em `eventId` para ignorar entregas duplicadas.
5. **Etapa 5 — Testes Unitários, WireMock e Testcontainers:**
   - [`UserServiceApiTest`](user-service/src/test/java/br/com/alura/reservasalas/users/UserServiceApiTest.java) e [`RoomServiceApiTest`](room-service/src/test/java/br/com/alura/reservasalas/rooms/RoomServiceApiTest.java).
   - [`BookingServiceApiTest`](booking-service/src/test/java/br/com/alura/reservasalas/bookings/BookingServiceApiTest.java) com WireMock (`room-service`) e mocks dos brokers.
   - [`BookingIntegrationContainersTest`](booking-service/src/test/java/br/com/alura/reservasalas/bookings/BookingIntegrationContainersTest.java) com **Testcontainers** (`PostgreSQL`, `RabbitMQ`, `Kafka`) + `WireMock`, validando fluxo completo, conflito `409` e consumo assíncrono real.
6. **Etapa 6 — Documentação OpenAPI e CI/CD:**
   - Todos os serviços expõem contrato OpenAPI em `/api-docs` e Swagger UI em `/swagger-ui.html`.
   - Orquestração Docker via [`docker-compose.yml`](docker-compose.yml) e pipeline em [`.github/workflows/reserva-salas-microsservicos-ci.yml`](../../.github/workflows/reserva-salas-microsservicos-ci.yml).

## Como executar testes

```powershell
# Executar todos os testes dos 3 microsserviços (inclui WireMock e Testcontainers quando Docker estiver ativo)
mvn -B test
```

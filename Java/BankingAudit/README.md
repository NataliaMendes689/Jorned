# BankingAudit — Quarkus Reativo & Auditoria de Eventos (Mensageria Java)

Serviço reativo em **Java 21** e **Quarkus 3.29.0** (`REST Reactive`, `Hibernate Reactive Panache`, `PostgreSQL`, `Bean Validation`, `Micrometer/Prometheus`, `OpenAPI` e `SmallRye Health`), importado de [`alura-cursos/banking-audit`](https://github.com/alura-cursos/banking-audit) para compor a arquitetura do curso **Mensageria em Java: RabbitMQ e Kafka** ao lado de [`BankingService`](../BankingService/) (`:8080`) e [`BankingValidation`](../BankingValidation/) (`:8181`).

## Arquitetura do ecossistema

- **Porta HTTP:** `8282` (`quarkus.http.port=8282`)
- **Banco de dados:** PostgreSQL `audit` na porta `5434` ([`docker-compose.yaml`](docker-compose.yaml) e [`init.sql`](init.sql))
- **Entidade ([`Audit`](src/main/java/br/com/alura/domain/Audit.java)):** `@Entity`, `@RegisterForReflection`, validação Bean Validation (`@NotBlank`) em `cnpj` e `status`, além do mapeamento de `dateTime` (coluna `datetime`).
- **Serviço e métricas ([`BankingAuditService`](src/main/java/br/com/alura/service/BankingAuditService.java)):** transações reativas (`@WithTransaction` / `@WithSession`), preenchimento automático de timestamp e contador Micrometer `audit_registrada_count`.

## Endpoints disponíveis

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/audits` | Registra um evento de auditoria (`cnpj`, `status`) e retorna `201 Created` |
| `GET` | `/audits` | Lista todos os registros de auditoria |
| `GET` | `/audits/{cnpj}` | Busca registros de auditoria por CNPJ (`200` ou `204`) |
| `GET` | `/audits/stream` | Streaming reativo SSE (`text/event-stream`) via `Multi<Audit>` |
| `GET` | `/metrics` | Métricas Micrometer no formato Prometheus |
| `GET` | `/q/health/live` | Health check do serviço |
| `GET` | `/api-docs` | Especificação OpenAPI / Swagger UI em `/q/swagger-ui` |

## Como executar e testar

```powershell
# Subir PostgreSQL do serviço de auditoria (porta 5434)
docker compose -f docker-compose.yaml up -d

# Rodar suíte de testes unitários e @QuarkusTest concorrentes + empacotamento
mvn -B clean test package

# Executar a aplicação empacotada
java -jar target\quarkus-app\quarkus-run.jar
```

Workflow de CI dedicado em [`.github/workflows/banking-audit-ci.yml`](../../.github/workflows/banking-audit-ci.yml).

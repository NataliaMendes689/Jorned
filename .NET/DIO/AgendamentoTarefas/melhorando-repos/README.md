# Agenda de Tarefas (.NET 10 + EF Core 10) — `melhorando-repos`

Evolução da [primeira entrega](../TrilhaApiDesafio/). O CRUD do desafio vira uma API em camadas (**Domain / Application / Infrastructure / Api**). O agregado protege as regras e as datas ficam em UTC, com filtro pelo dia local. A API tem paginação, concorrência otimista, erros RFC 9457 e 59 testes automatizados com **xUnit** e **Testcontainers** (SQL Server 2022 real em contêiner).

```mermaid
flowchart LR
    Client["Cliente HTTP"] --> Api["AgendaTarefas.Api<br/>Minimal API /api/v1/tarefas<br/>ProblemDetails, ETag, OpenAPI, /health"]
    Api --> App["AgendaTarefas.Application<br/>TaskService, validadores FluentValidation,<br/>LocalDay + TimeProvider, paginação"]
    App --> Domain["AgendaTarefas.Domain<br/>TaskItem, TaskItemStatus,<br/>TaskErrors / DomainException"]
    Infra["AgendaTarefas.Infrastructure<br/>TasksDbContext, TaskItemConfiguration,<br/>TaskRepository, migrações"] --> App
    Api --> Infra
    Infra --> DB[("SQL Server 2022<br/>tabela Tarefas")]
    Tests["UnitTests (35)<br/>IntegrationTests (24)<br/>WebApplicationFactory + Testcontainers.MsSql"] --> Api
    Tests --> DB
```

## Evoluções aplicadas

| Primeira entrega (`TrilhaApiDesafio/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Controller acessa o `DbContext` direto | Camadas `Domain`, `Application`, `Infrastructure` e `Api`, com `ITaskRepository` e `TaskService` |
| `Tarefa` anêmica com setters públicos | Agregado `TaskItem` com título obrigatório (até 120), descrição até 1000, data obrigatória e transições `Pending -> Done -> Pending` (`CompletedAt` preenchido ao concluir e limpo ao reabrir) |
| Só a data vazia é validada (`{ Erro = ... }`) | FluentValidation em todos os campos e erros RFC 9457 (`application/problem+json`) com `errors` por campo, `code` estável e `traceId` |
| `Id` inteiro, `DateTime` sem fuso | `Guid` v7, `DateTimeOffset` normalizado para UTC e `CreatedAt` vindo de `TimeProvider` |
| `ObterPorData` compara `Data.Date` (dia do servidor, sem fuso) | `date=yyyy-MM-dd` vira o intervalo UTC `[início, fim)` do dia local do `TimeProvider`, inclusive em dias de 23 ou 25 horas (horário de verão) |
| `ObterPorTitulo` depende da collation do banco | Coluna com `Latin1_General_100_CI_AI`: `relatorio` encontra `Relatório` |
| Listagens sem limite nem ordem | Paginação (`page`, `pageSize` até 100, `totalCount`, `totalPages`) e ordenação por `dueAt`, `title` ou `createdAt` com desempate por `Id` |
| Última gravação vence | `rowversion` como token de concorrência, `ETag` nas respostas, `If-Match` opcional (412) e conflito detectado pelo banco (409) |
| Consultas rastreadas | `AsNoTracking` nas listagens e índices em `DueAt` e `(Status, DueAt)` |
| Swagger padrão | OpenAPI nativo do ASP.NET Core 10 com resumos, descrições e exemplo, Swagger UI em Development e `/health` com verificação do banco |
| Sem testes | 59 testes: domínio, casos de uso, fuso horário e integração HTTP contra SQL Server real |

## Mapeamento das rotas oficiais

| API oficial | API v1 |
|---|---|
| `GET /Tarefa/{id}` | `GET /api/v1/tarefas/{id}` |
| `PUT /Tarefa/{id}` | `PUT /api/v1/tarefas/{id}` (com `If-Match` opcional) |
| `DELETE /Tarefa/{id}` | `DELETE /api/v1/tarefas/{id}` |
| `GET /Tarefa/ObterTodos` | `GET /api/v1/tarefas` |
| `GET /Tarefa/ObterPorTitulo?titulo=` | `GET /api/v1/tarefas?title=` |
| `GET /Tarefa/ObterPorData?data=` | `GET /api/v1/tarefas?date=yyyy-MM-dd` |
| `GET /Tarefa/ObterPorStatus?status=` | `GET /api/v1/tarefas?status=Pending\|Done` |
| `POST /Tarefa` | `POST /api/v1/tarefas` |
| alterar `status` via `PUT` | `POST /api/v1/tarefas/{id}/concluir` e `POST /api/v1/tarefas/{id}/reabrir` |

Os filtros podem ser combinados, por exemplo `?title=relat&status=Pending&date=2026-12-01&page=1&pageSize=20&sortBy=title&sortDirection=desc`. A versão avançada não traz um controller de compatibilidade porque os nomes, o formato do id e o modelo de status são diferentes. A tabela acima substitui essa camada.

## Exemplo

```http
POST /api/v1/tarefas
Content-Type: application/json

{ "title": "Revisar relatório", "description": "Conferir totais", "dueAt": "2026-12-01T09:00:00-03:00" }
```

```http
HTTP/1.1 400 Bad Request
Content-Type: application/problem+json

{
  "type": "https://tools.ietf.org/html/rfc9110#section-15.5.1",
  "title": "Um ou mais campos são inválidos.",
  "status": 400,
  "errors": { "title": ["O título é obrigatório."], "dueAt": ["A data da tarefa é obrigatória."] },
  "traceId": "00-..."
}
```

## Testes

| Projeto | Testes | Cobertura |
|---|---|---|
| `AgendaTarefas.UnitTests` | 35 | Invariantes e transições do `TaskItem`, intervalos de dia local (São Paulo, UTC e Nova York com 23 e 25 horas), `TaskService` com repositório em memória e `FakeTimeProvider`, validação da listagem |
| `AgendaTarefas.IntegrationTests` | 24 | Todos os endpoints via `WebApplicationFactory` contra SQL Server 2022 (Testcontainers): formato ProblemDetails, 404, 409, 412, limites do dia local com relógio fixo, filtros por título e situação, paginação, ordenação, conflito de `rowversion`, `/health` e documento OpenAPI |

## Como executar e testar

Pré-requisitos: .NET 10 SDK e Docker em execução (os testes sobem o próprio SQL Server com Testcontainers).

```powershell
dotnet build AgendaTarefas.slnx -c Release -warnaserror
dotnet test AgendaTarefas.slnx -c Release --no-build

# API local (aplica as migrações na inicialização em Development)
docker compose up -d --wait
dotnet run --project src/AgendaTarefas.Api
# Swagger UI: http://localhost:5280/swagger  |  OpenAPI: /openapi/v1.json  |  Saúde: /health
docker compose down -v

# Nova migração (dotnet-ef como ferramenta local)
dotnet tool restore
dotnet ef migrations add NomeDaMigracao -p src/AgendaTarefas.Infrastructure -s src/AgendaTarefas.Infrastructure -o Migrations
```

A senha do SQL Server (`Dev_Only_Passw0rd!`) é apenas um valor de desenvolvimento local; sobrescreva com `MSSQL_SA_PASSWORD` e a connection string `ConnectionStrings__Tarefas`.

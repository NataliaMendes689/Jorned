# RH Cadastro (.NET 10 + Azure) — `melhorando-repos`

Evolução da [primeira entrega](../TrilhaNetAzureDesafio/). O cadastro de funcionários vira uma API em camadas (**Domain / Application / Infrastructure / Api**). O SQL Server guarda os dados relacionais e o **Azure Table Storage** guarda o histórico de alterações. A gravação no SQL e a auditoria ficam consistentes graças a uma **outbox transacional**. São 72 testes automatizados com **xUnit** e **Testcontainers** (SQL Server 2022 e Azurite reais em contêiner).

```mermaid
flowchart LR
    Client["Cliente HTTP"] --> Api["RhCadastro.Api<br/>Minimal API /api/v1/funcionarios<br/>ProblemDetails, ETag, OpenAPI, /health"]
    Api --> App["RhCadastro.Application<br/>EmployeeService, OutboxDispatcher,<br/>porta IEmployeeAuditLog"]
    App --> Domain["RhCadastro.Domain<br/>Employee, Department, EmailAddress"]
    Infra["RhCadastro.Infrastructure<br/>RhDbContext + IEntityTypeConfiguration,<br/>TableEmployeeAuditLog, OutboxDispatcherService"] --> App
    Api --> Infra
    Infra -->|"1. funcionário + mensagem da outbox<br/>(mesma transação)"| DB[("Azure SQL / SQL Server<br/>Funcionarios, AuditoriaOutbox")]
    Infra -->|"2. despacho em segundo plano<br/>com novas tentativas"| Table[("Azure Table Storage<br/>FuncionarioLog")]
    Tests["UnitTests (52)<br/>IntegrationTests (20)<br/>Testcontainers MsSql + Azurite"] --> Api
```

## Evoluções aplicadas

| Primeira entrega (`TrilhaNetAzureDesafio/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Controller acessa `RHContext` e `TableClient` direto | Camadas `Domain`, `Application`, `Infrastructure` e `Api`, com a porta `IEmployeeAuditLog` e o adaptador para Table Storage |
| `Funcionario` anêmico, sem validação | Agregado `Employee`: nome obrigatório (até 120), e-mail válido e único, salário `> 0` com 2 casas (`decimal(12,2)`), admissão que não pode estar no futuro (dia local de `TimeProvider`), departamento como value object normalizado e ramal só com dígitos |
| SQL salvo e depois log gravado na tabela: se a tabela falhar, o log se perde (ou a API devolve 500 com o dado já salvo) | **Outbox transacional**: o funcionário e a mensagem de auditoria são gravados no mesmo `SaveChanges`. Um `BackgroundService` publica na tabela com backoff exponencial e, após N tentativas, coloca a mensagem em quarentena ("poison") |
| `PartitionKey` = departamento, `RowKey` = GUID aleatório | `PartitionKey` = id do funcionário, `RowKey` = ticks invertidos + id da mensagem: histórico do mais recente para o mais antigo e gravação idempotente (409 = já gravado) |
| Log com a cópia do funcionário | Log com ação, data, snapshot JSON e **diff dos campos alterados** nas atualizações; `PUT` sem mudança não gera log |
| `PUT` devolve 200 vazio; última gravação vence | `rowversion` + `ETag`, `If-Match` opcional e 409 em conflito de concorrência |
| Sem listagem | `GET /api/v1/funcionarios?departamento=&page=&pageSize=` com paginação |
| Sem histórico na API | `GET /api/v1/funcionarios/{id}/historico` lê o Table Storage, inclusive de funcionários já removidos |
| Erros padrão do MVC | RFC 9457 (`application/problem+json`) com `errors` por campo, 404 e 409 |
| Connection strings com chave da conta | Opções (`AuditStorage`, `Outbox`) com options pattern. No Azure, `DefaultAzureCredential` (identidade gerenciada) para o Storage e Entra ID para o SQL. Connection strings só em desenvolvimento |
| Sem observabilidade | `/health` verifica SQL e Table Storage; OpenTelemetry + Application Insights liga só quando `APPLICATIONINSIGHTS_CONNECTION_STRING` existe |
| Publicação manual no portal | `infra/main.bicep` + módulos e workflow manual `rh-azure-deploy.yml` (OIDC) |
| Sem testes | 72 testes: domínio, casos de uso, dispatcher da outbox e integração HTTP contra SQL Server e Azurite reais |

## Mapeamento das rotas oficiais

| API oficial | API v1 |
|---|---|
| `GET /Funcionario/{id}` | `GET /api/v1/funcionarios/{id}` |
| `PUT /Funcionario/{id}` | `PUT /api/v1/funcionarios/{id}` (com `If-Match` opcional) |
| `DELETE /Funcionario/{id}` | `DELETE /api/v1/funcionarios/{id}` |
| `POST /Funcionario` | `POST /api/v1/funcionarios` |
| (extra) | `GET /api/v1/funcionarios?departamento=TI&page=1&pageSize=20` |
| (extra) | `GET /api/v1/funcionarios/{id}/historico` |

O corpo mantém os nomes do schema oficial (`nome`, `endereco`, `ramal`, `emailProfissional`, `departamento`, `salario`, `dataAdmissao`). O id passa a ser `Guid` v7 e `dataAdmissao` passa a ser uma data (`yyyy-MM-dd`).

## Exemplo

```http
PUT /api/v1/funcionarios/0193....
If-Match: "AAAAAAAAB9E="
Content-Type: application/json

{ "nome": "Fulano Ficticio", "endereco": "Rua Exemplo, 100", "ramal": "4321",
  "emailProfissional": "fulano.ficticio@example.com", "departamento": "TI",
  "salario": 4000.00, "dataAdmissao": "2024-03-01" }
```

Entrada gravada na tabela `FuncionarioLog`:

| PartitionKey | RowKey | Acao | Alteracoes |
|---|---|---|---|
| id do funcionário | `2520...._<id da mensagem>` | `Atualizacao` | `[{"field":"salario","oldValue":"3500.75","newValue":"4000.00"},{"field":"ramal","oldValue":"1234","newValue":"4321"}]` |

## Testes

| Projeto | Testes | Cobertura |
|---|---|---|
| `RhCadastro.UnitTests` | 52 | Invariantes do `Employee` e value objects, diff de campos, casos de uso com repositório em memória e `FakeTimeProvider`, `OutboxDispatcher` (publicação, nova tentativa com backoff exponencial limitado, quarentena, falha isolada no lote, tamanho do lote, idempotência por `RowKey`, ordenação das chaves) |
| `RhCadastro.IntegrationTests` | 20 | Todos os endpoints via `WebApplicationFactory` contra SQL Server 2022 e Azurite (Testcontainers): exatamente uma entrada por inclusão, atualização e remoção, com a ação e o diff corretos; ordem do histórico; formato ProblemDetails; 404; e-mail duplicado; conflito de `rowversion`; paginação e filtro; idempotência do adaptador; `/health`; documento OpenAPI |

## Como executar e testar

Pré-requisitos: .NET 10 SDK e Docker em execução.

```powershell
docker compose up -d --wait       # SQL Server em 14337 e Azurite (tabelas) em 10013
dotnet run --project src/RhCadastro.Api   # migra o banco em Development; Swagger em /swagger
docker compose down -v

dotnet build RhCadastro.slnx -c Release -warnaserror
dotnet test RhCadastro.slnx -c Release --no-build   # sobe os próprios contêineres
```

A senha `Dev_Only_Passw0rd!` e a conta `devstoreaccount1` do Azurite são valores públicos de desenvolvimento local. Para gerar novas migrações: `dotnet tool restore` e `dotnet ef migrations add <Nome> --project src/RhCadastro.Infrastructure`.

## Publicando no Azure

> O deploy **não foi executado** pela automação deste repositório. A infraestrutura foi validada apenas offline (`bicep build` e `bicep build-params` com a Bicep CLI 0.49.2), e o workflow só roda quando alguém o dispara manualmente.

- **`infra/main.bicep`** e os módulos `monitoring`, `storage`, `sql`, `app` e `table-role` criam: plano do App Service **Linux** e Web App .NET 10 com identidade gerenciada atribuída pelo sistema; Azure SQL com autenticação **somente Entra ID**; Storage Account com a tabela `FuncionarioLog` e chave compartilhada desabilitada; atribuição do papel **Storage Table Data Contributor** à identidade do Web App; Log Analytics e Application Insights. Os parâmetros são `location`, `namePrefix`, `environmentName`, os SKUs e o administrador Entra do SQL (`main.bicepparam` traz valores de exemplo).
- **`.github/workflows/rh-azure-deploy.yml`** tem apenas `on: workflow_dispatch`. Ele testa, publica a API, gera o bundle de migrações e faz login com `azure/login` via **OIDC**. Em seguida implanta o Bicep, aplica as migrações com Entra ID, cria o usuário do banco para a identidade do Web App (`db_datareader`/`db_datawriter`) e publica o pacote.
- **Secrets necessários:** `AZURE_CLIENT_ID`, `AZURE_TENANT_ID`, `AZURE_SUBSCRIPTION_ID` (credencial federada de um app registration com acesso ao resource group), `SQL_ENTRA_ADMIN_LOGIN` e `SQL_ENTRA_ADMIN_OBJECT_ID` (o próprio service principal do deploy, para conseguir migrar e conceder acesso). O resource group precisa existir antes.
- **SKUs mais baratos sugeridos:** App Service **B1** Linux (F1 é gratuito, mas sem Always On, o que pausa o despacho da outbox), Azure SQL **Basic** (5 DTU) ou serverless com pausa automática, Storage **Standard_LRS** e Log Analytics por GB com retenção de 30 dias. Em uso de estudo, o custo fica concentrado no B1 e no SQL Basic.
- **Configuração em produção:** `ConnectionStrings__RhCadastro` usa `Authentication=Active Directory Default` (sem senha) e `AuditStorage__TableServiceUri` aponta para o endpoint de tabelas (sem chave). `DefaultAzureCredential` usa a identidade gerenciada.

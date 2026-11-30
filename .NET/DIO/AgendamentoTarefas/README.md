# Agendamento de Tarefas com Entity Framework (.NET / C#) — DIO Trilha .NET API

![Tarefas API .NET](../../../docs/capas/23-tarefas-api-dotnet.png)

Resolução do desafio de projeto **Construindo um Sistema de Agendamento de Tarefas com Entity Framework** da Formação .NET Developer (DIO), baseado em [`digitalinnovationone/trilha-net-api-desafio`](https://github.com/digitalinnovationone/trilha-net-api-desafio).

## Estrutura

- [`TrilhaApiDesafio/`](TrilhaApiDesafio/): **primeira entrega, fiel ao desafio oficial.** Mantém os nomes do projeto original (`OrganizadorContext`, `TarefaController`, `Tarefa`, `EnumStatusTarefa`), as mesmas rotas e todos os `TODO` implementados com Entity Framework. Foi migrada de .NET 6 para **.NET 10** com EF Core 10.0.15 e Swashbuckle 10.3.1, serializa o status como texto (`"Pendente"`/`"Finalizado"`) e traz a migração `CriacaoTabelaTarefa` versionada e um `docker-compose.yml` com SQL Server 2022 Developer.
- [`melhorando-repos/`](melhorando-repos/): **evolução profissional em .NET 10.** Camadas `Domain`, `Application`, `Infrastructure` e `Api` (Minimal API em `/api/v1/tarefas`). O agregado `TaskItem` protege as invariantes. Os filtros usam o dia local com `TimeProvider` e as datas ficam em UTC. Há paginação, ordenação, concorrência otimista com `rowversion` + ETag/If-Match (412/409), erros RFC 9457, OpenAPI e `/health`. São 59 testes **xUnit**: 35 de unidade e 24 de integração com **Testcontainers** num SQL Server 2022 real. Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Primeira entrega: endpoints

| Verbo | Endpoint | Parâmetro | Body | Respostas |
|---|---|---|---|---|
| GET | `/Tarefa/{id}` | id | N/A | 200, 404 |
| PUT | `/Tarefa/{id}` | id | Schema Tarefa | 200, 400 (data vazia), 404 |
| DELETE | `/Tarefa/{id}` | id | N/A | 204, 404 |
| GET | `/Tarefa/ObterTodos` | N/A | N/A | 200 |
| GET | `/Tarefa/ObterPorTitulo` | titulo | N/A | 200 (título contém o texto) |
| GET | `/Tarefa/ObterPorData` | data | N/A | 200 (mesmo dia) |
| GET | `/Tarefa/ObterPorStatus` | status | N/A | 200 |
| POST | `/Tarefa` | N/A | Schema Tarefa | 201, 400 (data vazia) |

```json
{
  "id": 0,
  "titulo": "string",
  "descricao": "string",
  "data": "2022-06-08T01:31:07.056Z",
  "status": "Pendente"
}
```

### Execução de ponta a ponta

Fluxo validado com `dotnet ef database update`, a API em execução e `curl` contra o SQL Server do `docker-compose.yml`:

| Chamada | Resultado |
|---|---|
| `POST /Tarefa` (2 tarefas) | 201 com `id` 1 e 2 e cabeçalho `Location` |
| `POST /Tarefa` sem `data` | 400 `{"erro":"A data da tarefa não pode ser vazia"}` |
| `GET /Tarefa/1` e `GET /Tarefa/999` | 200 com a tarefa e 404 |
| `GET /Tarefa/ObterTodos` | 200 com as 2 tarefas |
| `GET /Tarefa/ObterPorTitulo?titulo=EF` | 200 com a tarefa "Estudar EF Core" |
| `GET /Tarefa/ObterPorData?data=2026-12-01` | 200 com a tarefa do dia 01/12 |
| `GET /Tarefa/ObterPorStatus?status=Finalizado` | 200 com a tarefa finalizada |
| `PUT /Tarefa/1`, sem `data` e com id 999 | 200 com a tarefa alterada, 400 e 404 |
| `DELETE /Tarefa/2` duas vezes | 204 e depois 404 |

## Como executar e testar

```powershell
# Primeira entrega (Docker em execução)
cd TrilhaApiDesafio
docker compose up -d --wait
dotnet tool restore
dotnet ef database update
dotnet run              # Swagger em http://localhost:5181/swagger
docker compose down -v

# Versão avançada (.NET 10 + xUnit + Testcontainers)
cd ../melhorando-repos
dotnet build AgendaTarefas.slnx -c Release -warnaserror
dotnet test AgendaTarefas.slnx -c Release --no-build
```

A senha do SQL Server (`Dev_Only_Passw0rd!`) é apenas um valor de desenvolvimento local. Para trocar, defina `MSSQL_SA_PASSWORD` e ajuste a connection string `ConexaoPadrao`.

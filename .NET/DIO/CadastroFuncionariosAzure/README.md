# Cadastro de Funcionários no Azure (.NET / C#) — DIO Trilha .NET Nuvem com Microsoft Azure

![RH Azure .NET](../../../docs/capas/25-rh-azure-dotnet.png)

Resolução do desafio de projeto **Criando um Sistema de Cadastro de Funcionários e Publicando no Azure** da Formação .NET Developer (DIO), baseado em [`digitalinnovationone/trilha-net-azure-desafio`](https://github.com/digitalinnovationone/trilha-net-azure-desafio). O sistema de RH faz o CRUD de funcionários no SQL e registra cada alteração (inclusão, atualização e remoção) numa Azure Table.

## Estrutura

- [`TrilhaNetAzureDesafio/`](TrilhaNetAzureDesafio/): **primeira entrega, fiel ao desafio oficial.** Mantém os nomes do projeto original (`RHContext`, `FuncionarioController`, `Funcionario`, `FuncionarioLog`, `TipoAcao`), as mesmas rotas e todos os `TODO` implementados. Cada `POST`, `PUT` e `DELETE` grava no SQL e faz `UpsertEntity` de um `FuncionarioLog` com o `TipoAcao` correto. O projeto foi migrado de .NET 6 para **.NET 10**, com EF Core 10.0.15, Azure.Data.Tables 12.13.0 e Swagger em Development. Mantém a migração oficial `Initial` e traz um `docker-compose.yml` com SQL Server 2022 Developer e Azurite.
- [`melhorando-repos/`](melhorando-repos/): **evolução profissional em .NET 10.** Camadas `Domain`, `Application`, `Infrastructure` e `Api` (Minimal API em `/api/v1/funcionarios`). O agregado `Employee` protege as invariantes. Uma **outbox transacional** no SQL e um despachante em segundo plano levam a auditoria ao Table Storage com novas tentativas e quarentena. A chave `PartitionKey` é o id do funcionário e a `RowKey` usa ticks invertidos. Há diff dos campos alterados, `GET .../historico`, paginação com filtro por departamento, `rowversion` + ETag, erros RFC 9457 e health checks de SQL e Table. A infraestrutura fica em Bicep com identidade gerenciada, e o deploy é um workflow manual com OIDC. São 72 testes **xUnit** (52 de unidade e 20 de integração com **Testcontainers** MsSql + Azurite). Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Primeira entrega: endpoints

| Verbo | Endpoint | Parâmetro | Body | Respostas | Log na Azure Table |
|---|---|---|---|---|---|
| GET | `/Funcionario/{id}` | id | N/A | 200, 404 | — |
| PUT | `/Funcionario/{id}` | id | Schema Funcionario | 200, 404 | `Atualizacao` |
| DELETE | `/Funcionario/{id}` | id | N/A | 204, 404 | `Remocao` |
| POST | `/Funcionario` | N/A | Schema Funcionario | 201 | `Inclusao` |

```json
{
  "nome": "Nome funcionario",
  "endereco": "Rua 1234",
  "ramal": "1234",
  "emailProfissional": "email@email.com",
  "departamento": "TI",
  "salario": 1000,
  "dataAdmissao": "2022-06-23T02:58:36.345Z"
}
```

### Execução de ponta a ponta

Fluxo validado com `dotnet ef database update`, a API em execução e `curl` contra o SQL Server e o Azurite do `docker-compose.yml`, com dados fictícios:

| Chamada | Resultado |
|---|---|
| `POST /Funcionario` | 201 com `id` 1 |
| `GET /Funcionario/1` | 200 com o funcionário |
| `PUT /Funcionario/1` (endereço, ramal e salário novos) | 200; o `GET` seguinte mostra os novos valores |
| `DELETE /Funcionario/1` | 204; o `GET` seguinte devolve 404 |
| Leitura da tabela `FuncionarioLog` (`scripts/LerLogs.cs`) | 3 entidades na partição `TI`: `Inclusao`, `Atualizacao` e `Remocao` |

## Como executar e testar

```powershell
# Primeira entrega (Docker em execução)
cd TrilhaNetAzureDesafio
docker compose up -d --wait          # SQL Server em 14336, Azurite (tabelas) em 10012
dotnet tool restore
dotnet ef database update
dotnet run                           # Swagger em http://localhost:5234/swagger
cd scripts; dotnet run LerLogs.cs    # lista os logs gravados na Azure Table
docker compose down -v

# Versão avançada (.NET 10 + xUnit + Testcontainers)
cd ../melhorando-repos
dotnet build RhCadastro.slnx -c Release -warnaserror
dotnet test RhCadastro.slnx -c Release --no-build
```

A senha do SQL Server (`Dev_Only_Passw0rd!`) e a conta `devstoreaccount1` do Azurite são valores públicos de desenvolvimento local, equivalentes a `UseDevelopmentStorage=true` com outra porta. Para trocar a senha, defina `MSSQL_SA_PASSWORD` e ajuste `ConexaoPadrao`.

## Publicando no Azure

> O deploy **não foi executado** pela automação deste repositório. Nenhum recurso foi criado no Azure. O Bicep foi validado apenas offline (`bicep build`), e o workflow de deploy só roda quando é disparado manualmente.

- **Infraestrutura como código:** [`melhorando-repos/infra/main.bicep`](melhorando-repos/infra/main.bicep) e os módulos criam o plano do App Service Linux e o Web App .NET 10 com identidade gerenciada, o Azure SQL Server e o banco (somente Entra ID), a Storage Account com a tabela `FuncionarioLog`, o papel *Storage Table Data Contributor* para o Web App, o Log Analytics e o Application Insights.
- **Workflow manual:** [`.github/workflows/rh-azure-deploy.yml`](../../../.github/workflows/rh-azure-deploy.yml) usa só `workflow_dispatch`. Ele faz build e testes, `azure/login` via OIDC, `az deployment group create` com o Bicep, migrações via bundle do EF Core, concessão de acesso ao banco para a identidade do Web App e `azure/webapps-deploy`.
- **Secrets necessários:** `AZURE_CLIENT_ID`, `AZURE_TENANT_ID`, `AZURE_SUBSCRIPTION_ID`, `SQL_ENTRA_ADMIN_LOGIN` e `SQL_ENTRA_ADMIN_OBJECT_ID`. O resource group precisa existir antes.
- **SKUs mais baratos sugeridos:** App Service B1 Linux (ou F1 gratuito, sem Always On), Azure SQL Basic (5 DTU), Storage Standard_LRS e Log Analytics por GB com retenção de 30 dias.
- O CI (`dotnet-dio-ci.yml`) só compila as duas entregas, roda os testes e valida o Bicep com `az bicep build`, sem login no Azure.

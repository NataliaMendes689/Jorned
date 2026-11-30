# Cadastro de Funcionários no Azure (.NET / C#) — DIO Trilha .NET Nuvem com Microsoft Azure

Resolução do desafio de projeto **Criando um Sistema de Cadastro de Funcionários e Publicando no Azure** da Formação .NET Developer (DIO), baseado em [`digitalinnovationone/trilha-net-azure-desafio`](https://github.com/digitalinnovationone/trilha-net-azure-desafio).

## Estrutura

- [`TrilhaNetAzureDesafio/`](TrilhaNetAzureDesafio/): entrega fiel ao desafio oficial. Mantém os nomes do projeto original (`RHContext`, `FuncionarioController`, `Funcionario`, `FuncionarioLog`, `TipoAcao`), as mesmas rotas e todos os `TODO` implementados. Cada `POST`, `PUT` e `DELETE` grava no SQL e faz `UpsertEntity` de um `FuncionarioLog` com o `TipoAcao` correto na Azure Table. O projeto foi migrado de .NET 6 para **.NET 10**, com EF Core 10.0.15, Azure.Data.Tables 12.13.0 e Swagger em Development. Mantém a migração oficial `Initial` e traz um `docker-compose.yml` com SQL Server 2022 Developer e Azurite.

## Endpoints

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

## Como executar

```powershell
cd TrilhaNetAzureDesafio
docker compose up -d --wait          # SQL Server em 14336, Azurite (tabelas) em 10012
dotnet tool restore
dotnet ef database update
dotnet run                           # Swagger em http://localhost:5234/swagger
cd scripts; dotnet run LerLogs.cs    # lista os logs gravados na Azure Table
docker compose down -v
```

A senha do SQL Server (`Dev_Only_Passw0rd!`) e a conta `devstoreaccount1` do Azurite são valores públicos de desenvolvimento local. Para publicar no Azure, crie um App Service, um banco Azure SQL e uma Storage Account. Depois preencha `ConexaoPadrao` e `SAConnectionString` nas configurações do App Service.

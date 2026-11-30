# Consultas de Filmes (.NET 10 + SQL Server) — `melhorando-repos`

Evolução da [primeira entrega](../DesafioFilmes/): as 12 consultas do desafio viram uma biblioteca tipada em camadas (**Domain / Infrastructure / CLI**), com SQL parametrizado, ordenação determinística, 5 consultas analíticas extras, scripts de banco versionados e 63 testes automatizados com **xUnit** e **Testcontainers** (SQL Server 2022 real em contêiner).

```mermaid
flowchart LR
    CLI["FilmesAnalytics.Cli<br/>CatalogoConsultas + ArgumentosCli"] --> Infra["FilmesAnalytics.Infrastructure<br/>IFilmesQueries / FilmesQueries (Dapper)<br/>SqlScripts V001..V003"]
    CLI --> Domain["FilmesAnalytics.Domain<br/>records de resultado, ParametrosConsulta,<br/>FormatadorTabela"]
    Infra --> Domain
    Infra --> DB[("SQL Server 2022<br/>banco Filmes")]
    Tests["FilmesAnalytics.Tests<br/>xUnit + Testcontainers.MsSql"] --> CLI
    Tests --> DB
```

## Evoluções aplicadas

| Primeira entrega (`DesafioFilmes/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| 12 arquivos `.sql` executados manualmente no `sqlcmd` | `IFilmesQueries` com 17 métodos `async` tipados (records), `CancellationToken` e Dapper sobre `Microsoft.Data.SqlClient` |
| Valores fixos no SQL (`1997`, `2000`, `'Mistério'`, `'De Volta para o Futuro'`) | Parâmetros (`@Ano`, `@Titulo`, `@Genero`, `@Minimo`, `@Maximo`, `@Top`) validados em `ParametrosConsulta` antes de abrir conexão |
| Busca exata pelo título e pelo gênero | Busca sem diferenciar maiúsculas nem acentos (`COLLATE Latin1_General_CI_AI`): `"genio indomavel"` encontra `Gênio Indomável` |
| Consultas sem `ORDER BY` dependem do plano de execução | `ORDER BY` com desempate determinístico em todas as consultas (`Id`, `fg.Id`, `ef.Id`, nomes) |
| `JOIN` sem esquema | `INNER JOIN` explícito com aliases e esquema `dbo` |
| Script oficial único, não reexecutável (`CREATE DATABASE` direto) | Scripts versionados e idempotentes `V001__create_schema.sql`, `V002__seed.sql`, `V003__indexes.sql`, embutidos no assembly e aplicados com `instalar` |
| Sem análises além das 12 perguntas | Ranking por duração dentro do ano (`DENSE_RANK`), atores com mais filmes, participação percentual dos gêneros (`SUM() OVER ()`), duração por década e filmes sem gênero |
| Conferência visual com as imagens do desafio | 63 testes: 12 casos dos arquivos da primeira entrega contra o banco do script oficial e testes das consultas melhoradas, extras, validação, idempotência, cancelamento, formatador e CLI |

## Decisões sobre o resultado esperado

- **Consulta 7:** o enunciado pede "ordenando pela duração", mas a imagem esperada ordena pela coluna `Quantidade` em ordem decrescente. A versão avançada segue a imagem e desempata pelo ano (`ORDER BY Quantidade DESC, Ano`). Os empates (1995, 1999 e 2001, com 2 filmes cada) aparecem em ordem crescente de ano, enquanto na imagem a ordem deles depende do plano do SQL Server.
- **Consultas 8 e 9:** as imagens mostram `Id`, `PrimeiroNome`, `UltimoNome` e `Genero`, então as duas versões retornam essas quatro colunas.
- **Consultas 1, 4, 5, 10, 11 e 12:** o desafio não pede ordenação. A versão avançada fixa a ordem de cadastro (`Id` da tabela principal ou da tabela de relacionamento), que reproduz exatamente as imagens.
- **Consulta 2:** desempate por `Id` dentro do mesmo ano; as 15 primeiras linhas são idênticas à imagem.

## Consultas extras

| Nº | Consulta | Técnica |
|---|---|---|
| 13 | Posição de cada filme por duração dentro do ano | `DENSE_RANK() OVER (PARTITION BY Ano ORDER BY Duracao DESC)` |
| 14 | Atores com mais filmes (`--top`) | `COUNT(DISTINCT)` + `TOP (@Top)` |
| 15 | Participação percentual dos gêneros | `SUM(COUNT(...)) OVER ()` |
| 16 | Duração média, mínima e máxima por década | `GROUP BY (Ano / 10) * 10` |
| 17 | Filmes sem gênero cadastrado (qualidade de dados) | `NOT EXISTS` |

## Índices (`V003__indexes.sql`)

Com 28 filmes o SQL Server faz varredura de qualquer forma; os índices documentam o caminho de acesso esperado quando o catálogo crescer:

- `IX_Filmes_Ano (Ano) INCLUDE (Nome, Duracao)`: cobre as consultas 2, 4, 5 e 7 (filtro e agrupamento por ano).
- `IX_Filmes_Duracao (Duracao) INCLUDE (Nome, Ano)`: cobre a faixa de duração da consulta 6 sem ordenação extra.
- `IX_Atores_Genero (Genero) INCLUDE (PrimeiroNome, UltimoNome)`: consultas 8 e 9.
- `IX_ElencoFilme_IdFilme (IdFilme) INCLUDE (IdAtor, Papel)` e `IX_FilmesGenero_IdGenero (IdGenero) INCLUDE (IdFilme)`: chaves estrangeiras usadas nos `JOIN` das consultas 10, 11, 12 e 14 (o SQL Server não indexa FKs automaticamente).

## Como executar e testar

Pré-requisitos: .NET 10 SDK e Docker em execução (os testes sobem o próprio SQL Server com Testcontainers).

```powershell
dotnet build FilmesAnalytics.slnx -c Release -warnaserror
dotnet test FilmesAnalytics.slnx -c Release --no-build

# SQL Server local (por exemplo, o docker-compose da primeira entrega na porta 14333)
$env:FILMES_CONNECTION_STRING = "Server=localhost,14333;Database=FilmesAnalytics;User Id=sa;Password=Dev_Only_Passw0rd!;TrustServerCertificate=True"
dotnet run --project src/FilmesAnalytics.Cli -- instalar          # cria o banco e aplica V001..V003
dotnet run --project src/FilmesAnalytics.Cli -- listar            # lista as 17 consultas
dotnet run --project src/FilmesAnalytics.Cli -- 3 --titulo "genio indomavel"
dotnet run --project src/FilmesAnalytics.Cli -- 4 --ano 1999
dotnet run --project src/FilmesAnalytics.Cli -- 6 --min 120 --max 180
dotnet run --project src/FilmesAnalytics.Cli -- 15
```

Exemplo de saída:

```text
15 - Participação percentual dos gêneros
Genero   | QuantidadeFilmes | Percentual
---------+------------------+-----------
Drama    |                4 |      21.05
Mistério |                3 |      15.79
Aventura |                2 |      10.53
...
(12 linhas)
```

A senha `Dev_Only_Passw0rd!` é apenas um padrão de desenvolvimento local; em qualquer outro ambiente defina `FILMES_CONNECTION_STRING`.

# Consultas de Filmes em SQL Server (.NET / C#) — DIO Trilha .NET Banco de Dados

![Filmes SQL .NET](../../../docs/capas/21-filmes-sql-dotnet.png)

Resolução do desafio de projeto **Banco de Dados** da Formação .NET Developer (DIO), baseado em [`digitalinnovationone/trilha-net-banco-de-dados-desafio`](https://github.com/digitalinnovationone/trilha-net-banco-de-dados-desafio).

## Estrutura

- [`DesafioFilmes/`](DesafioFilmes/): **primeira entrega, fiel ao desafio oficial.** Traz a cópia sem alterações do `Script Filmes.sql` oficial ([`script-filmes.sql`](DesafioFilmes/script-filmes.sql)), as 12 consultas T-SQL em [`Consultas/`](DesafioFilmes/Consultas/) (um arquivo por pedido), um `docker-compose.yml` com SQL Server 2022 Developer e o script [`executar-consultas.ps1`](DesafioFilmes/executar-consultas.ps1), que carrega o banco e executa as consultas.
- [`melhorando-repos/`](melhorando-repos/): **evolução profissional em .NET 10.** Camadas `Domain`, `Infrastructure` e `CLI`. A interface `IFilmesQueries` tem 17 consultas assíncronas tipadas com Dapper, todas parametrizadas, com busca que ignora maiúsculas e acentos e ordenação determinística. Também traz 5 consultas analíticas (funções de janela), scripts versionados e idempotentes (`V001` a `V003`) com índices justificados, compilação com `-warnaserror` e 63 testes **xUnit** com **Testcontainers** num SQL Server 2022 real. Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Resultado das consultas (primeira entrega)

Todas as consultas foram executadas no SQL Server 2022 e conferidas com as imagens do enunciado. Os testes de integração da versão avançada executam esses mesmos arquivos e comparam colunas e linhas.

| Nº | Pedido | Arquivo | Linhas |
|---|---|---|---|
| 1 | Nome e ano dos filmes | `01-nome-ano.sql` | 28 |
| 2 | Nome e ano ordenados por ano crescente | `02-nome-ano-ordenado-por-ano.sql` | 28 |
| 3 | Filme "De Volta para o Futuro" com nome, ano e duração | `03-de-volta-para-o-futuro.sql` | 1 |
| 4 | Filmes lançados em 1997 | `04-lancados-em-1997.sql` | 4 |
| 5 | Filmes lançados após 2000 | `05-lancados-apos-2000.sql` | 6 |
| 6 | Duração maior que 100 e menor que 150, por duração crescente | `06-duracao-entre-100-e-150.sql` | 16 |
| 7 | Quantidade de filmes por ano | `07-quantidade-por-ano.sql` | 22 |
| 8 | Atores do gênero masculino | `08-atores-masculinos.sql` | 16 |
| 9 | Atrizes ordenadas pelo primeiro nome | `09-atrizes-por-primeiro-nome.sql` | 6 |
| 10 | Nome do filme e gênero | `10-filme-genero.sql` | 19 |
| 11 | Filmes do gênero "Mistério" | `11-filme-genero-misterio.sql` | 3 |
| 12 | Nome do filme, atores e papel | `12-filme-atores-papel.sql` | 21 |

Na consulta 7, o enunciado diz "ordenando pela duração em ordem decrescente", mas a imagem esperada está ordenada pela coluna `Quantidade` em ordem decrescente. A consulta segue a imagem.

## Como executar e testar

```powershell
# Primeira entrega (Docker em execução)
cd DesafioFilmes
./executar-consultas.ps1 -Derrubar

# Versão avançada (.NET 10 + xUnit + Testcontainers)
cd ../melhorando-repos
dotnet build FilmesAnalytics.slnx -c Release -warnaserror
dotnet test FilmesAnalytics.slnx -c Release --no-build
dotnet run --project src/FilmesAnalytics.Cli -- listar
```

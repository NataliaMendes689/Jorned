# Consultas de Filmes em SQL Server — DIO Trilha .NET Banco de Dados

Resolução do desafio de projeto **Banco de Dados** da Formação .NET Developer (DIO), baseado em [`digitalinnovationone/trilha-net-banco-de-dados-desafio`](https://github.com/digitalinnovationone/trilha-net-banco-de-dados-desafio).

## Estrutura

- [`DesafioFilmes/script-filmes.sql`](DesafioFilmes/script-filmes.sql): cópia sem alterações do `Script Filmes.sql` oficial, que cria o banco `Filmes` com as tabelas `Filmes`, `Atores`, `Generos`, `ElencoFilme` e `FilmesGenero`.
- [`DesafioFilmes/Consultas/`](DesafioFilmes/Consultas/): uma consulta T-SQL por arquivo, de `01-nome-ano.sql` a `12-filme-atores-papel.sql`.
- [`DesafioFilmes/docker-compose.yml`](DesafioFilmes/docker-compose.yml): SQL Server 2022 Developer na porta `14333`.
- [`DesafioFilmes/executar-consultas.ps1`](DesafioFilmes/executar-consultas.ps1): sobe o contêiner, carrega o script oficial e executa as consultas.

## Resultado das consultas

Todas as consultas foram executadas no SQL Server 2022 e conferidas com as imagens do enunciado.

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

Observações:

- **Consulta 7:** o enunciado diz "ordenando pela duração em ordem decrescente", mas a imagem esperada mostra a coluna `Quantidade` em ordem decrescente (1997 com 4 filmes primeiro). A consulta segue a imagem: `ORDER BY Quantidade DESC`.
- **Consultas 2 a 6:** as imagens trazem a coluna `Duracao` além de nome e ano, então ela foi incluída.
- **Consultas 8 e 9:** as imagens mostram `Id`, `PrimeiroNome`, `UltimoNome` e `Genero`, e as consultas retornam essas colunas.

## Como executar

Pré-requisito: Docker em execução.

```powershell
cd DesafioFilmes
./executar-consultas.ps1              # sobe o SQL Server, carrega o script e executa as 12 consultas
./executar-consultas.ps1 -Consulta 7  # executa só uma consulta
./executar-consultas.ps1 -Derrubar    # executa tudo e remove o contêiner no final
```

Também dá para usar o `sqlcmd` do próprio contêiner:

```bash
cd DesafioFilmes
docker compose up -d --wait
docker compose exec sqlserver /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P 'Dev_Only_Passw0rd!' -C -f 65001 -i /workspace/script-filmes.sql
docker compose exec sqlserver /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P 'Dev_Only_Passw0rd!' -C -f 65001 -d Filmes -i /workspace/Consultas/11-filme-genero-misterio.sql
docker compose down
```

A senha `Dev_Only_Passw0rd!` serve apenas para desenvolvimento local e pode ser trocada pela variável `MSSQL_SA_PASSWORD`.

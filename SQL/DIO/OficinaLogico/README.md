# Oficina mecânica: projeto lógico em MySQL — DIO

![Oficina lógico](../../../docs/capas/58-oficina-logico.png)

Resolução do desafio **Construa um Projeto Lógico de Banco de Dados do Zero** da DIO: o esquema da oficina mecânica em MySQL, com dados de teste e consultas que respondem perguntas do dia a dia da oficina.

## Origem do modelo

O ponto de partida é o [esquema conceitual da oficina](../OficinaConceitual/), feito no desafio anterior ([`oficina.dbml`](../OficinaConceitual/DesafioOficina/oficina.dbml) e a versão em PostgreSQL do `melhorando-repos`). As entidades e premissas são as mesmas: a equipe fica na OS, o preço é copiado para o item, o ciclo de status vai de `ABERTA` a `CONCLUIDA` (ou `CANCELADA`) e quem executa precisa ser da equipe. Aqui o modelo vira tabelas, chaves e constraints no MySQL. A descrição completa do projeto lógico, com o diagrama, está no [README da primeira entrega](DesafioOficinaLogico/README.md).

## Desafio proposto

- [x] **Esquema lógico da oficina** a partir do esquema conceitual, com PKs, FKs e constraints.
- [x] **Mesmos cuidados do desafio anterior:** N:N entre equipe e mecânico, tabelas associativas para serviços e peças da OS, valor copiado da tabela de referência.
- [x] **Script SQL de criação do esquema** ([`01_esquema.sql`](DesafioOficinaLogico/01_esquema.sql)).
- [x] **Persistência de dados para testes** ([`02_dados.sql`](DesafioOficinaLogico/02_dados.sql)).
- [x] **Consultas com `SELECT` simples, `WHERE`, atributos derivados, `ORDER BY`, `HAVING` e `JOIN`** ([`03_consultas.sql`](DesafioOficinaLogico/03_consultas.sql)).
- [x] **Perguntas que as consultas respondem**, escritas em comentário antes de cada uma.
- [x] **README com a descrição do projeto lógico.**

## Estrutura

- [`DesafioOficinaLogico/`](DesafioOficinaLogico/): **primeira entrega.**
  - Esquema MySQL 8 com 10 tabelas, 11 `CHECK`, `ENUM`s para tipo e status da OS e FKs nomeadas.
  - Dados fictícios: 6 clientes, 7 veículos, 5 mecânicos em 3 equipes, 8 OS passando por todos os status.
  - 14 consultas, cada uma com a pergunta e as cláusulas usadas.
  - Descrição do projeto lógico e diagrama Mermaid no [README](DesafioOficinaLogico/README.md).
- [`melhorando-repos/`](melhorando-repos/): **o mesmo esquema com a narrativa garantida pelo MySQL 8.4.**
  - 15 triggers e 12 `CHECK`: só a equipe designada executa (FK composta), valor da OS sempre derivado de serviços + peças, execução só depois da autorização do cliente, transições de status e estoque de peças com baixa e devolução.
  - 3 views e 12 consultas nomeadas com CTE e window functions (`RANK`, `ROW_NUMBER`, `LAG`, `SUM OVER`, `AVG OVER`).
  - 3 índices justificados, com o `EXPLAIN` no README e testes que conferem o plano.
  - **61 testes pytest** contra um MySQL real em `docker compose`: resposta exata de cada consulta, uma tentativa de violação por regra e carga da primeira entrega.
  - Cobertura de 100% de linhas e branches no código Python, e gate que exige teste para cada `CHECK` e trigger do banco.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Execução

Primeira entrega, só com Docker:

```bash
docker run -d --name oficina-mysql -e MYSQL_ROOT_PASSWORD=oficina mysql:8.4
until docker exec oficina-mysql mysqladmin ping -h 127.0.0.1 -uroot -poficina --silent; do sleep 2; done
cd DesafioOficinaLogico
cat 01_esquema.sql 02_dados.sql 03_consultas.sql | docker exec -i oficina-mysql mysql -uroot -poficina --default-character-set=utf8mb4 -t
docker rm -f oficina-mysql
```

Versão endurecida, com os testes:

```bash
cd melhorando-repos
docker compose up -d --wait
python -m pip install -r requirements.txt
python -m pytest
docker compose down -v
```

# E-commerce: projeto lógico em MySQL — DIO

![E-commerce lógico](../../../docs/capas/54-ecommerce-logico.png)

Resolução do desafio **Construindo seu Primeiro Projeto Lógico de Banco de Dados** da DIO: o esquema do e-commerce em MySQL, com dados de teste e consultas que respondem perguntas de negócio.

## Origem do modelo

O ponto de partida é o [esquema conceitual do e-commerce](../EcommerceConceitual/), feito no desafio anterior. As entidades são as mesmas (cliente, pedido, produto, estoque, fornecedor e vendedor terceiro), assim como os três refinamentos. Aqui o modelo vira tabelas, chaves e constraints no MySQL. A descrição completa do projeto lógico, com o diagrama, está no [README da primeira entrega](DesafioEcommerceLogico/README.md).

## Desafio proposto

- [x] **Replicar a modelagem lógica do e-commerce** com PKs, FKs e constraints.
- [x] **Mapear os relacionamentos do modelo EER** e os refinamentos do módulo conceitual.
- [x] **Cliente PJ e PF:** uma conta pode ser PJ ou PF, mas não as duas (FK composta + `CHECK`).
- [x] **Pagamento:** o cliente pode ter mais de uma forma de pagamento, e o pedido pode ser dividido entre elas.
- [x] **Entrega:** possui status e código de rastreio.
- [x] **Script SQL de criação do esquema** ([`01_esquema.sql`](DesafioEcommerceLogico/01_esquema.sql)).
- [x] **Persistência de dados para testes** ([`02_dados.sql`](DesafioEcommerceLogico/02_dados.sql)).
- [x] **Consultas com `SELECT` simples, `WHERE`, atributos derivados, `ORDER BY`, `HAVING` e `JOIN`** ([`03_consultas.sql`](DesafioEcommerceLogico/03_consultas.sql)).
- [x] **Perguntas que as consultas respondem**, escritas em comentário antes de cada uma.
- [x] **Perguntas sugeridas:** pedidos por cliente, vendedor que também é fornecedor, produtos × fornecedores × estoques e nomes de fornecedores e produtos.
- [x] **README com a descrição do projeto lógico.**

## Estrutura

- [`DesafioEcommerceLogico/`](DesafioEcommerceLogico/): **primeira entrega.**
  - Esquema MySQL 8 com 15 tabelas, 13 `CHECK`, `ENUM`s e FKs compostas para a especialização PF/PJ.
  - Dados fictícios: 6 clientes, 8 produtos, 8 pedidos, 5 entregas. Um vendedor e um fornecedor compartilham o mesmo CNPJ.
  - 14 consultas, cada uma com a pergunta e as cláusulas usadas.
  - Descrição do projeto lógico e diagrama Mermaid no [README](DesafioEcommerceLogico/README.md).
- [`melhorando-repos/`](melhorando-repos/): **o mesmo esquema endurecido em MySQL 8.4.**
  - 25 triggers e 15 `CHECK`: CPF/CNPJ validados, total do pedido derivado dos itens, pagamento só com formas do próprio cliente e no valor exato, transições de status da entrega e rastreio obrigatório e imutável depois do envio.
  - 3 views, 15 consultas nomeadas com CTE e window functions (`RANK`, `ROW_NUMBER`, `LAG`, `SUM OVER`).
  - 4 índices justificados, com o `EXPLAIN` no README e testes que conferem o plano.
  - **97 testes pytest** contra um MySQL real em `docker compose`: resposta exata de cada consulta, uma tentativa de violação por regra e carga da primeira entrega.
  - Cobertura de 100% de linhas e branches no código Python, e gate que exige teste para cada `CHECK` e trigger do banco.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Execução

Primeira entrega, só com Docker:

```bash
docker run -d --name ecommerce-mysql -e MYSQL_ROOT_PASSWORD=ecommerce mysql:8.4
until docker exec ecommerce-mysql mysqladmin ping -h 127.0.0.1 -uroot -pecommerce --silent; do sleep 2; done
cd DesafioEcommerceLogico
cat 01_esquema.sql 02_dados.sql 03_consultas.sql | docker exec -i ecommerce-mysql mysql -uroot -pecommerce --default-character-set=utf8mb4 -t
docker rm -f ecommerce-mysql
```

Versão endurecida, com os testes:

```bash
cd melhorando-repos
docker compose up -d --wait
python -m pip install -r requirements.txt
python -m pytest
docker compose down -v
```

# SQL — Modelagem 3FN, Constraints & Consultas Analíticas (`melhorando-repos`)

![SQL 3FN Analytics](../../docs/capas/11-sql-3fn-analytics.png)

Evolução do script original [`Manipulação Básica SQL.sql`](../Manipula%C3%A7%C3%A3o%20B%C3%A1sica%20SQL.sql) para um modelo relacional completo com integridade referencial, regras `CHECK`, *soft delete*, **CTEs** e **Window Functions**, acompanhado de suíte executável em `sqlite3`.

## Modelo Entidade-Relacionamento

```mermaid
erDiagram
    TB_CLIENTES ||--o{ TB_VENDAS : realiza
    TB_VENDEDORES ||--o{ TB_VENDAS : atende
    TB_VENDAS ||--|{ TB_ITENS_VENDA : contem
    TB_PRODUTOS ||--o{ TB_ITENS_VENDA : compoe
```

## Principais melhorias (Oracle básico -> SQL ANSI/PostgreSQL + 3FN)

| Antes | Depois (`melhorando-repos/`) |
|---|---|
| PKs adicionadas tardiamente via `ALTER TABLE`, sem `NOT NULL`, `UNIQUE`, `CHECK` ou FKs | [`01_schema_normalized.sql`](01_schema_normalized.sql) com PKs, FKs, `CHECK` (comissão, sexo, preço, CEP/UF), índices e `tb_vendas`/`tb_itens_venda` em 3FN |
| Campo redundante `IDADE` armazenado estaticamente na tabela | Removido em favor de derivação via `DATA_NASCIMENTO` |
| `DELETE FROM TB_VENDEDORES` apagando histórico potencial de vendas | [`02_seed_and_dml.sql`](02_seed_and_dml.sql) aplicando *soft delete* (`ativo = 0`) em transações seguras |
| Apenas `SELECT *` sem agregações ou janelas | [`03_analytics_queries.sql`](03_analytics_queries.sql) com CTEs (`WITH`), `RANK() OVER`, curva ABC acumulada (`SUM(...) OVER`) e análise de risco de crédito |

## Como executar a suíte de validação

```powershell
python -m unittest discover -v
```

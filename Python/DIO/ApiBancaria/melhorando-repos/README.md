# API Bancária Assíncrona (Python 3.13) — `melhorando-repos`

Evolução profissional da [primeira entrega](../DesafioApiBancaria/): arquitetura em camadas (**domain / application / infrastructure / api**), dinheiro em `Decimal` com 2 casas, SQLAlchemy 2.x assíncrono com Alembic, unidade de trabalho com **controle de concorrência otimista** (coluna `version`) e `SELECT ... FOR UPDATE` no PostgreSQL, OAuth2 password flow com JWT, Argon2, erros **RFC 9457** e 47 testes automatizados com **pytest**.

```mermaid
flowchart LR
    Client["Cliente HTTP"] --> API["api<br/>routers FastAPI, schemas, problem+json, OAuth2/JWT"]
    API --> App["application<br/>BankService, AuthService, ports (Protocol)"]
    App --> Domain["domain<br/>Money, Account, Transaction, erros"]
    Infra["infrastructure<br/>SQLAlchemy async, repositórios, UnitOfWork, Argon2, JWT, logs JSON"] -.implementa ports.-> App
    Infra --> DB[("SQLite / PostgreSQL<br/>Alembic")]
```

## Evoluções aplicadas

| Primeira entrega (`DesafioApiBancaria/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Valores em `float` e saldo recalculado no serviço | `Money` imutável em `Decimal` (2 casas, `ROUND_HALF_EVEN`, rejeita `float`), invariantes no agregado `Account` |
| Login apenas com `user_id`, sem senha | Cadastro de usuário, **OAuth2 password flow**, senha com **Argon2** (`pwdlib`), JWT com `exp`, `iss`, `aud`, `jti` e segredo vindo do ambiente |
| Qualquer token acessa qualquer conta | Contas pertencem ao usuário; conta de outro titular responde **404** sem revelar existência |
| Leitura e atualização de saldo sem proteção contra corrida | `UnitOfWork` + coluna `version` (lock otimista com retentativa) e `FOR UPDATE` no PostgreSQL: dois saques simultâneos nunca deixam o saldo negativo |
| Erros `{"detail": ...}` | `application/problem+json` (RFC 9457) com `type`, `title`, `status`, `detail`, `instance` e lista `errors` na validação |
| Extrato com `limit`/`skip` simples | Extrato com saldo, `total`, paginação e filtro por período (`start`/`end`) |
| Depósito e saque | + transferência entre contas do mesmo titular e header `Idempotency-Key` (repetição devolve a mesma transação com `200` e `Idempotent-Replayed: true`) |
| Configuração mínima | `pydantic-settings` (prefixo `BANK_`), logs estruturados em JSON com `X-Request-ID`, `GET /health`, Dockerfile multi-stage não-root e `docker-compose` com PostgreSQL |
| Sem testes automatizados | 47 testes pytest (domínio, casos de uso com repositórios em memória, API com `httpx.AsyncClient`, concorrência em SQLite e PostgreSQL, migração Alembic), `ruff` e `mypy --strict` |

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/auth/register` | Cadastra usuário |
| `POST` | `/auth/token` | Emite token JWT (form OAuth2) |
| `GET` / `POST` | `/accounts` | Lista / abre contas do usuário |
| `GET` | `/accounts/{id}` | Conta e saldo |
| `POST` | `/accounts/{id}/deposits` | Depósito (`Idempotency-Key` opcional) |
| `POST` | `/accounts/{id}/withdrawals` | Saque com validação de saldo |
| `POST` | `/accounts/{id}/transfers` | Transferência entre contas próprias |
| `GET` | `/accounts/{id}/statement` | Extrato paginado (`limit`, `offset`, `start`, `end`) |
| `GET` | `/health` | Saúde da API e do banco |

Documentação interativa em `/docs` (Swagger) e `/redoc`.

## Testes

| Arquivo | Testes | Cobertura |
|---|---|---|
| `test_domain.py` | 16 | arredondamento de `Money`, valores negativos/zero, saldo insuficiente, transferência |
| `test_services.py` | 11 | casos de uso com repositórios em memória, idempotência, retentativa em conflito, paginação |
| `test_api.py` | 16 | autenticação, token expirado/forjado, isolamento entre usuários, formato problem+json, extrato, OpenAPI |
| `test_persistence.py` | 4 | saques concorrentes em SQLite e PostgreSQL, migração Alembic `upgrade`/`downgrade` |

O teste marcado com `postgres` roda quando `BANK_TEST_POSTGRES_URL` está definida (no CI, via service container); localmente ele é ignorado sem essa variável.

## Como executar e testar

```powershell
python -m venv .venv
.venv\Scripts\python -m pip install -e ".[dev]"
copy .env.example .env

.venv\Scripts\ruff check .
.venv\Scripts\mypy src tests
.venv\Scripts\python -m pytest

.venv\Scripts\alembic upgrade head
.venv\Scripts\uvicorn bank_api.main:create_app --factory --reload
```

Com PostgreSQL via Docker:

```powershell
copy .env.example .env
docker compose up --build
```

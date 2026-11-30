# API Bancária Assíncrona (Python / FastAPI) — DIO Trilha Python

![API Bancária FastAPI](../../../docs/capas/22-api-bancaria-fastapi.png)

Implementação do desafio de projeto **API Bancária Assíncrona com FastAPI** da trilha Python (DIO), baseado no módulo *13 - APIs Assíncronas com FastAPI* de [`digitalinnovationone/trilha-python-dio`](https://github.com/digitalinnovationone/trilha-python-dio).

## Estrutura

- [`DesafioApiBancaria/`](DesafioApiBancaria/) — **Primeira entrega (fiel ao desafio oficial):** FastAPI assíncrono com `databases` + SQLAlchemy Core, contas correntes e transações (uma conta, várias transações), depósito e saque com rejeição de valores não positivos e de saque acima do saldo, extrato por conta, autenticação JWT nos endpoints protegidos, OpenAPI documentado, migração Alembic e 5 testes de fumaça com pytest.
- [`melhorando-repos/`](melhorando-repos/) — **Evolução profissional em Python 3.13:** camadas `domain` / `application` / `infrastructure` / `api`, `Money` em `Decimal`, SQLAlchemy 2.x assíncrono com Alembic, unidade de trabalho com lock otimista e `FOR UPDATE` contra saque duplo concorrente, OAuth2 password flow com JWT e Argon2, isolamento de contas por usuário, erros RFC 9457, extrato paginado com filtro por período, transferência entre contas próprias, `Idempotency-Key`, logs JSON, health check, Docker multi-stage não-root com PostgreSQL e 47 testes pytest com `ruff` e `mypy --strict`.

## Como executar e testar

```powershell
# Primeira entrega (desafio DIO)
cd DesafioApiBancaria
python -m venv .venv; .venv\Scripts\python -m pip install -r requirements.txt
.venv\Scripts\alembic upgrade head
.venv\Scripts\python -m pytest
.venv\Scripts\python -m uvicorn src.main:app --reload

# Versão avançada (Python 3.13 + pytest)
cd ..\melhorando-repos
python -m venv .venv; .venv\Scripts\python -m pip install -e ".[dev]"
.venv\Scripts\ruff check .; .venv\Scripts\mypy src tests
.venv\Scripts\python -m pytest
docker compose up --build
```

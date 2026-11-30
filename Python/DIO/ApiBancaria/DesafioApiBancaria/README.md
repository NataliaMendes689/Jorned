# API Bancária Assíncrona com FastAPI — Primeira entrega

Implementação fiel ao desafio **API Bancária Assíncrona com FastAPI** (módulo *13 - APIs Assíncronas com FastAPI* da trilha Python DIO), seguindo a estrutura da solução de referência: `config`, `database`, `models`, `schemas`, `services`, `controllers`, `views`, `security`, `exceptions` e migrações **Alembic**.

- `POST /auth/login` — gera token JWT (30 min) para um `user_id`.
- `POST /accounts/` e `GET /accounts/` — cria e lista contas correntes (protegidos por JWT).
- `POST /transactions/` — registra depósito ou saque; valores não positivos retornam `422` e saque acima do saldo retorna `409`.
- `GET /accounts/{id}/transactions` — extrato da conta.

Banco padrão SQLite via `databases[aiosqlite]`; para PostgreSQL basta alterar `DATABASE_URL`.

## Como executar e testar

```powershell
python -m venv .venv
.venv\Scripts\python -m pip install -r requirements.txt
copy .env.example .env
.venv\Scripts\alembic upgrade head
.venv\Scripts\python -m uvicorn src.main:app --reload
.venv\Scripts\python -m pytest
```

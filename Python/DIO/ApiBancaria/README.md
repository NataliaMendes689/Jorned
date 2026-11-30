# API Bancária Assíncrona (Python / FastAPI) — DIO Trilha Python

Implementação do desafio de projeto **API Bancária Assíncrona com FastAPI** da trilha Python (DIO), baseado no módulo *13 - APIs Assíncronas com FastAPI* de [`digitalinnovationone/trilha-python-dio`](https://github.com/digitalinnovationone/trilha-python-dio).

## Estrutura

- [`DesafioApiBancaria/`](DesafioApiBancaria/) — **Primeira entrega (fiel ao desafio oficial):** FastAPI assíncrono com `databases` + SQLAlchemy Core, contas correntes e transações (uma conta, várias transações), depósito e saque com rejeição de valores não positivos e de saque acima do saldo, extrato por conta, autenticação JWT nos endpoints protegidos, OpenAPI documentado, migração Alembic e 5 testes de fumaça com pytest.

## Como executar e testar

```powershell
cd DesafioApiBancaria
python -m venv .venv; .venv\Scripts\python -m pip install -r requirements.txt
.venv\Scripts\alembic upgrade head
.venv\Scripts\python -m pytest
.venv\Scripts\python -m uvicorn src.main:app --reload
```

from __future__ import annotations

from datetime import datetime
from typing import Annotated, Any

from fastapi import APIRouter, Depends, Header, Query, Request, Response, status
from fastapi.security import OAuth2PasswordRequestForm
from sqlalchemy import text

from bank_api.api.dependencies import Auth, Bank, CurrentUser, Tokens
from bank_api.api.schemas import (
    AccountOut,
    AmountIn,
    HealthOut,
    OpenAccountIn,
    ProblemDetails,
    RegisterIn,
    StatementOut,
    TokenOut,
    TransactionOut,
    TransferIn,
    UserOut,
)
from bank_api.application.services import OperationResult
from bank_api.domain import Money

PROBLEM: dict[str, Any] = {"model": ProblemDetails, "content": {"application/problem+json": {}}}
AUTH_ERRORS: dict[int | str, dict[str, Any]] = {401: {**PROBLEM, "description": "Token ausente, inválido ou expirado"}}
ACCOUNT_ERRORS: dict[int | str, dict[str, Any]] = {
    **AUTH_ERRORS,
    404: {**PROBLEM, "description": "Conta inexistente ou de outro usuário"},
    422: {**PROBLEM, "description": "Erro de validação"},
}
TX_ERRORS: dict[int | str, dict[str, Any]] = {
    **ACCOUNT_ERRORS,
    409: {**PROBLEM, "description": "Saldo insuficiente ou conflito de concorrência"},
}

IdempotencyKey = Annotated[
    str | None,
    Header(
        alias="Idempotency-Key",
        max_length=128,
        description="Chave opcional; repetir a mesma requisição com a mesma chave não duplica a transação.",
    ),
]

auth_router = APIRouter(prefix="/auth", tags=["auth"])
accounts_router = APIRouter(prefix="/accounts", tags=["accounts"], responses=AUTH_ERRORS)
health_router = APIRouter(tags=["health"])


@auth_router.post(
    "/register",
    status_code=status.HTTP_201_CREATED,
    response_model=UserOut,
    summary="Cadastra usuário",
    responses={409: {**PROBLEM, "description": "Usuário já existe"}, 422: PROBLEM},
)
async def register(body: RegisterIn, auth: Auth) -> UserOut:
    user = await auth.register(body.username, body.password)
    assert user.id is not None
    return UserOut(id=user.id, username=user.username)


@auth_router.post(
    "/token",
    response_model=TokenOut,
    summary="Emite token JWT (OAuth2 password flow)",
    responses={401: {**PROBLEM, "description": "Credenciais inválidas"}},
)
async def token(form: Annotated[OAuth2PasswordRequestForm, Depends()], auth: Auth, tokens: Tokens) -> TokenOut:
    user = await auth.authenticate(form.username, form.password)
    assert user.id is not None
    issued = tokens.issue(user.id)
    return TokenOut(access_token=issued.token, expires_in=issued.expires_in)


@accounts_router.get("", response_model=list[AccountOut], summary="Lista as contas do usuário autenticado")
async def list_accounts(user_id: CurrentUser, bank: Bank) -> list[AccountOut]:
    return [AccountOut.from_domain(a) for a in await bank.list_accounts(user_id)]


@accounts_router.post(
    "",
    status_code=status.HTTP_201_CREATED,
    response_model=AccountOut,
    summary="Abre conta corrente",
    responses={422: PROBLEM},
)
async def open_account(body: OpenAccountIn, user_id: CurrentUser, bank: Bank, response: Response) -> AccountOut:
    account = await bank.open_account(user_id, Money(body.initial_deposit))
    response.headers["Location"] = f"/accounts/{account.id}"
    return AccountOut.from_domain(account)


@accounts_router.get(
    "/{account_id}", response_model=AccountOut, summary="Consulta conta e saldo", responses=ACCOUNT_ERRORS
)
async def get_account(account_id: int, user_id: CurrentUser, bank: Bank) -> AccountOut:
    return AccountOut.from_domain(await bank.get_account(user_id, account_id))


def _tx_response(result: OperationResult, response: Response) -> TransactionOut:
    if result.replayed:
        response.status_code = status.HTTP_200_OK
        response.headers["Idempotent-Replayed"] = "true"
    return TransactionOut.from_domain(result.transaction)


@accounts_router.post(
    "/{account_id}/deposits",
    status_code=status.HTTP_201_CREATED,
    response_model=TransactionOut,
    summary="Registra depósito",
    responses=TX_ERRORS,
)
async def deposit(
    account_id: int, body: AmountIn, user_id: CurrentUser, bank: Bank, response: Response, key: IdempotencyKey = None
) -> TransactionOut:
    result = await bank.deposit(user_id, account_id, Money(body.amount), body.description, key)
    return _tx_response(result, response)


@accounts_router.post(
    "/{account_id}/withdrawals",
    status_code=status.HTTP_201_CREATED,
    response_model=TransactionOut,
    summary="Registra saque (valida saldo)",
    responses=TX_ERRORS,
)
async def withdraw(
    account_id: int, body: AmountIn, user_id: CurrentUser, bank: Bank, response: Response, key: IdempotencyKey = None
) -> TransactionOut:
    result = await bank.withdraw(user_id, account_id, Money(body.amount), body.description, key)
    return _tx_response(result, response)


@accounts_router.post(
    "/{account_id}/transfers",
    status_code=status.HTTP_201_CREATED,
    response_model=TransactionOut,
    summary="Transfere entre contas do próprio usuário",
    responses=TX_ERRORS,
)
async def transfer(
    account_id: int, body: TransferIn, user_id: CurrentUser, bank: Bank, response: Response, key: IdempotencyKey = None
) -> TransactionOut:
    result = await bank.transfer(user_id, account_id, body.to_account_id, Money(body.amount), key)
    return _tx_response(result, response)


@accounts_router.get(
    "/{account_id}/statement",
    response_model=StatementOut,
    summary="Extrato paginado com filtro por período",
    responses=ACCOUNT_ERRORS,
)
async def statement(
    account_id: int,
    user_id: CurrentUser,
    bank: Bank,
    start: Annotated[datetime | None, Query(description="Início (inclusivo), ISO 8601.")] = None,
    end: Annotated[datetime | None, Query(description="Fim (exclusivo), ISO 8601.")] = None,
    limit: Annotated[int, Query(ge=1, le=100)] = 20,
    offset: Annotated[int, Query(ge=0)] = 0,
) -> StatementOut:
    st = await bank.statement(user_id, account_id, start=start, end=end, limit=limit, offset=offset)
    return StatementOut(
        account=AccountOut.from_domain(st.account),
        items=[TransactionOut.from_domain(t) for t in st.items],
        total=st.total,
        limit=st.limit,
        offset=st.offset,
    )


@health_router.get("/health", response_model=HealthOut, summary="Verifica a saúde da API e do banco")
async def health(request: Request, response: Response) -> HealthOut:
    try:
        async with request.app.state.engine.connect() as conn:
            await conn.execute(text("SELECT 1"))
        return HealthOut(status="ok", database="ok")
    except Exception:
        response.status_code = status.HTTP_503_SERVICE_UNAVAILABLE
        return HealthOut(status="degraded", database="unavailable")

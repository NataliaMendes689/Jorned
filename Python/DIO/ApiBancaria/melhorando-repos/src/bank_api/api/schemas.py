"""Request/response models exposed in the OpenAPI document."""

from __future__ import annotations

from datetime import datetime
from decimal import Decimal
from typing import Annotated

from pydantic import BaseModel, ConfigDict, Field, PlainSerializer

from bank_api.domain import Account, Transaction, TransactionKind

MoneyOut = Annotated[Decimal, PlainSerializer(lambda v: f"{v:.2f}", return_type=str, when_used="json")]
PositiveAmount = Annotated[
    Decimal,
    Field(gt=0, max_digits=12, decimal_places=2, description="Valor positivo com até 2 casas decimais."),
]


class RegisterIn(BaseModel):
    username: str = Field(min_length=3, max_length=64, pattern=r"^[a-z0-9_.-]+$", examples=["maria.silva"])
    password: str = Field(min_length=8, max_length=128, examples=["senha-forte-123"])


class UserOut(BaseModel):
    id: int
    username: str


class TokenOut(BaseModel):
    access_token: str
    token_type: str = "bearer"  # noqa: S105
    expires_in: int = Field(description="Validade do token em segundos.")


class OpenAccountIn(BaseModel):
    model_config = ConfigDict(json_schema_extra={"examples": [{"initial_deposit": "100.00"}]})

    initial_deposit: Annotated[Decimal, Field(ge=0, max_digits=12, decimal_places=2)] = Field(
        default=Decimal("0"), description="Depósito inicial opcional (>= 0)."
    )


class AccountOut(BaseModel):
    id: int
    owner_id: int
    balance: MoneyOut = Field(description="Saldo atual serializado como string decimal.", examples=["150.00"])
    created_at: datetime

    @classmethod
    def from_domain(cls, account: Account) -> AccountOut:
        assert account.id is not None
        assert account.created_at is not None
        return cls(
            id=account.id, owner_id=account.owner_id, balance=account.balance.amount, created_at=account.created_at
        )


class AmountIn(BaseModel):
    model_config = ConfigDict(json_schema_extra={"examples": [{"amount": "50.00", "description": "Salário"}]})

    amount: PositiveAmount
    description: str | None = Field(default=None, max_length=140)


class TransferIn(BaseModel):
    model_config = ConfigDict(json_schema_extra={"examples": [{"to_account_id": 2, "amount": "25.00"}]})

    to_account_id: int = Field(gt=0, description="Conta de destino (precisa pertencer ao mesmo usuário).")
    amount: PositiveAmount


class TransactionOut(BaseModel):
    id: int
    account_id: int
    kind: TransactionKind
    amount: MoneyOut
    balance_after: MoneyOut
    description: str | None
    occurred_at: datetime

    @classmethod
    def from_domain(cls, tx: Transaction) -> TransactionOut:
        assert tx.id is not None
        return cls(
            id=tx.id,
            account_id=tx.account_id,
            kind=tx.kind,
            amount=tx.amount.amount,
            balance_after=tx.balance_after.amount,
            description=tx.description,
            occurred_at=tx.occurred_at,
        )


class StatementOut(BaseModel):
    account: AccountOut
    items: list[TransactionOut]
    total: int = Field(description="Total de transações que atendem aos filtros.")
    limit: int
    offset: int


class ProblemDetails(BaseModel):
    """RFC 9457 problem details."""

    type: str = "about:blank"
    title: str
    status: int
    detail: str | None = None
    instance: str | None = None
    errors: list[dict[str, object]] | None = None


class HealthOut(BaseModel):
    status: str
    database: str

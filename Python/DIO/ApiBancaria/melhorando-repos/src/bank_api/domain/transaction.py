from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime
from enum import StrEnum

from bank_api.domain.money import Money


class TransactionKind(StrEnum):
    DEPOSIT = "deposit"
    WITHDRAWAL = "withdrawal"
    TRANSFER_IN = "transfer_in"
    TRANSFER_OUT = "transfer_out"

    @property
    def is_credit(self) -> bool:
        return self in (TransactionKind.DEPOSIT, TransactionKind.TRANSFER_IN)


@dataclass(frozen=True, slots=True)
class Transaction:
    account_id: int
    kind: TransactionKind
    amount: Money
    balance_after: Money
    occurred_at: datetime
    description: str | None = None
    id: int | None = None

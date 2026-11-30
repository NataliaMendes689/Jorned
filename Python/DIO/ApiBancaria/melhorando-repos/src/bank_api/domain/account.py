"""Account aggregate: the only place where the balance changes."""

from __future__ import annotations

from dataclasses import dataclass, field
from datetime import datetime

from bank_api.domain.errors import InsufficientFundsError, InvalidAmountError, SameAccountTransferError
from bank_api.domain.money import Money
from bank_api.domain.transaction import Transaction, TransactionKind


@dataclass(slots=True)
class Account:
    owner_id: int
    balance: Money = field(default_factory=Money.zero)
    id: int | None = None
    created_at: datetime | None = None
    version: int = 1

    def __post_init__(self) -> None:
        if self.balance.is_negative:
            raise InvalidAmountError("balance cannot be negative")

    def deposit(self, amount: Money, at: datetime, description: str | None = None) -> Transaction:
        self._require_positive(amount)
        self.balance = self.balance + amount
        return self._record(TransactionKind.DEPOSIT, amount, at, description)

    def withdraw(self, amount: Money, at: datetime, description: str | None = None) -> Transaction:
        self._require_positive(amount)
        self._require_funds(amount)
        self.balance = self.balance - amount
        return self._record(TransactionKind.WITHDRAWAL, amount, at, description)

    def transfer_to(self, target: Account, amount: Money, at: datetime) -> tuple[Transaction, Transaction]:
        if target.id == self.id:
            raise SameAccountTransferError("source and target accounts must differ")
        self._require_positive(amount)
        self._require_funds(amount)
        self.balance = self.balance - amount
        target.balance = target.balance + amount
        out = self._record(TransactionKind.TRANSFER_OUT, amount, at, f"transfer to account {target.id}")
        inc = target._record(TransactionKind.TRANSFER_IN, amount, at, f"transfer from account {self.id}")
        return out, inc

    def _record(self, kind: TransactionKind, amount: Money, at: datetime, description: str | None) -> Transaction:
        if self.id is None:
            raise ValueError("account must be persisted before recording transactions")
        return Transaction(self.id, kind, amount, self.balance, at, description)

    @staticmethod
    def _require_positive(amount: Money) -> None:
        if not amount.is_positive:
            raise InvalidAmountError("amount must be greater than zero")

    def _require_funds(self, amount: Money) -> None:
        if amount > self.balance:
            raise InsufficientFundsError(f"balance {self.balance} is not enough to debit {amount}")

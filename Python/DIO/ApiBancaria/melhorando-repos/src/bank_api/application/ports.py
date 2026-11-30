"""Interfaces the application layer depends on; implemented by infrastructure."""

from __future__ import annotations

from collections.abc import Callable
from dataclasses import dataclass
from datetime import datetime
from types import TracebackType
from typing import Protocol, Self

from bank_api.domain import Account, Transaction, User


@dataclass(frozen=True, slots=True)
class IdempotencyRecord:
    fingerprint: str
    transaction_id: int


class AccountRepository(Protocol):
    async def add(self, account: Account) -> Account: ...
    async def get(self, account_id: int, *, for_update: bool = False) -> Account | None: ...
    async def list_by_owner(self, owner_id: int) -> list[Account]: ...
    async def save(self, account: Account) -> None:
        """Persist balance with optimistic locking; raise ConcurrencyConflictError on stale version."""
        ...


class TransactionRepository(Protocol):
    async def add(self, transaction: Transaction) -> Transaction: ...
    async def get(self, transaction_id: int) -> Transaction | None: ...
    async def list_for_account(
        self,
        account_id: int,
        *,
        start: datetime | None,
        end: datetime | None,
        limit: int,
        offset: int,
    ) -> tuple[list[Transaction], int]: ...


class UserRepository(Protocol):
    async def add(self, user: User) -> User: ...
    async def get(self, user_id: int) -> User | None: ...
    async def get_by_username(self, username: str) -> User | None: ...


class IdempotencyRepository(Protocol):
    async def get(self, user_id: int, key: str) -> IdempotencyRecord | None: ...
    async def add(self, user_id: int, key: str, record: IdempotencyRecord) -> None: ...


class UnitOfWork(Protocol):
    accounts: AccountRepository
    transactions: TransactionRepository
    users: UserRepository
    idempotency: IdempotencyRepository

    async def __aenter__(self) -> Self: ...
    async def __aexit__(
        self,
        exc_type: type[BaseException] | None,
        exc: BaseException | None,
        tb: TracebackType | None,
    ) -> None: ...
    async def commit(self) -> None: ...
    async def rollback(self) -> None: ...


class PasswordHasher(Protocol):
    def hash(self, password: str) -> str: ...
    def verify(self, password: str, password_hash: str) -> bool: ...


UnitOfWorkFactory = Callable[[], UnitOfWork]
Clock = Callable[[], datetime]

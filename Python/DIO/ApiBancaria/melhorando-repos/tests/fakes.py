"""In-memory adapters for application-layer tests."""

from __future__ import annotations

from dataclasses import replace
from datetime import datetime
from types import TracebackType
from typing import Self

from bank_api.application.ports import (
    AccountRepository,
    IdempotencyRecord,
    IdempotencyRepository,
    TransactionRepository,
    UserRepository,
)
from bank_api.domain import Account, Transaction, User
from bank_api.domain.errors import ConcurrencyConflictError


class Store:
    def __init__(self) -> None:
        self.accounts: dict[int, tuple[int, str, int]] = {}  # id -> (owner, balance, version)
        self.created: dict[int, datetime] = {}
        self.transactions: list[Transaction] = []
        self.users: list[User] = []
        self.keys: dict[tuple[int, str], IdempotencyRecord] = {}
        self.conflicts_to_inject = 0
        self.commits = 0


class _Accounts:
    def __init__(self, s: Store) -> None:
        self.s = s

    async def add(self, account: Account) -> Account:
        account.id = len(self.s.accounts) + 1
        self.s.accounts[account.id] = (account.owner_id, str(account.balance), account.version)
        self.s.created[account.id] = account.created_at or datetime.now()
        return account

    async def get(self, account_id: int, *, for_update: bool = False) -> Account | None:
        from bank_api.domain import Money

        if account_id not in self.s.accounts:
            return None
        owner, bal, ver = self.s.accounts[account_id]
        return Account(owner, Money.of(bal), account_id, self.s.created[account_id], ver)

    async def list_by_owner(self, owner_id: int) -> list[Account]:
        found = [await self.get(i) for i, v in self.s.accounts.items() if v[0] == owner_id]
        return [a for a in found if a]

    async def save(self, account: Account) -> None:
        assert account.id is not None
        if self.s.conflicts_to_inject > 0:
            self.s.conflicts_to_inject -= 1
            raise ConcurrencyConflictError("injected")
        owner, _, ver = self.s.accounts[account.id]
        if ver != account.version:
            raise ConcurrencyConflictError("stale")
        account.version += 1
        self.s.accounts[account.id] = (owner, str(account.balance), account.version)


class _Transactions:
    def __init__(self, s: Store) -> None:
        self.s = s

    async def add(self, transaction: Transaction) -> Transaction:
        saved = replace(transaction, id=len(self.s.transactions) + 1)
        self.s.transactions.append(saved)
        return saved

    async def get(self, transaction_id: int) -> Transaction | None:
        return next((t for t in self.s.transactions if t.id == transaction_id), None)

    async def list_for_account(
        self, account_id: int, *, start: datetime | None, end: datetime | None, limit: int, offset: int
    ) -> tuple[list[Transaction], int]:
        rows = [
            t
            for t in self.s.transactions
            if t.account_id == account_id
            and (start is None or t.occurred_at >= start)
            and (end is None or t.occurred_at < end)
        ]
        return rows[offset : offset + limit], len(rows)


class _Users:
    def __init__(self, s: Store) -> None:
        self.s = s

    async def add(self, user: User) -> User:
        saved = replace(user, id=len(self.s.users) + 1)
        self.s.users.append(saved)
        return saved

    async def get(self, user_id: int) -> User | None:
        return next((u for u in self.s.users if u.id == user_id), None)

    async def get_by_username(self, username: str) -> User | None:
        return next((u for u in self.s.users if u.username == username), None)


class _Keys:
    def __init__(self, s: Store) -> None:
        self.s = s

    async def get(self, user_id: int, key: str) -> IdempotencyRecord | None:
        return self.s.keys.get((user_id, key))

    async def add(self, user_id: int, key: str, record: IdempotencyRecord) -> None:
        self.s.keys[(user_id, key)] = record


class InMemoryUnitOfWork:
    def __init__(self, store: Store) -> None:
        self.store = store
        self.accounts: AccountRepository = _Accounts(store)
        self.transactions: TransactionRepository = _Transactions(store)
        self.users: UserRepository = _Users(store)
        self.idempotency: IdempotencyRepository = _Keys(store)

    async def __aenter__(self) -> Self:
        return self

    async def __aexit__(
        self, exc_type: type[BaseException] | None, exc: BaseException | None, tb: TracebackType | None
    ) -> None:
        return None

    async def commit(self) -> None:
        self.store.commits += 1

    async def rollback(self) -> None:
        return None


class PlainHasher:
    def hash(self, password: str) -> str:
        return "plain$" + password

    def verify(self, password: str, password_hash: str) -> bool:
        return password_hash == "plain$" + password

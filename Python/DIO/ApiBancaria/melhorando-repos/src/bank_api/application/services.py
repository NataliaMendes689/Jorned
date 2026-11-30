"""Use cases: open account, deposit, withdraw, transfer, statement and user auth."""

from __future__ import annotations

import hashlib
import logging
from collections.abc import Awaitable, Callable
from dataclasses import dataclass
from datetime import UTC, datetime

from bank_api.application.ports import (
    Clock,
    IdempotencyRecord,
    PasswordHasher,
    UnitOfWork,
    UnitOfWorkFactory,
)
from bank_api.domain import Account, Money, Transaction, User
from bank_api.domain.errors import (
    AccountNotFoundError,
    ConcurrencyConflictError,
    IdempotencyKeyReuseError,
    InvalidAmountError,
    InvalidCredentialsError,
    UserAlreadyExistsError,
)

logger = logging.getLogger(__name__)


def utc_now() -> datetime:
    return datetime.now(UTC)


@dataclass(frozen=True, slots=True)
class Statement:
    account: Account
    items: list[Transaction]
    total: int
    limit: int
    offset: int


@dataclass(frozen=True, slots=True)
class OperationResult:
    transaction: Transaction
    replayed: bool = False


class BankService:
    def __init__(self, uow_factory: UnitOfWorkFactory, clock: Clock = utc_now, max_retries: int = 8) -> None:
        self._uow_factory = uow_factory
        self._clock = clock
        self._max_retries = max_retries

    async def open_account(self, owner_id: int, initial_deposit: Money | None = None) -> Account:
        if initial_deposit is not None and initial_deposit.is_negative:
            raise InvalidAmountError("initial deposit cannot be negative")
        async with self._uow_factory() as uow:
            account = await uow.accounts.add(Account(owner_id=owner_id, created_at=self._clock()))
            if initial_deposit is not None and initial_deposit.is_positive:
                tx = account.deposit(initial_deposit, self._clock(), "initial deposit")
                await uow.accounts.save(account)
                await uow.transactions.add(tx)
            await uow.commit()
            return account

    async def list_accounts(self, owner_id: int) -> list[Account]:
        async with self._uow_factory() as uow:
            return await uow.accounts.list_by_owner(owner_id)

    async def get_account(self, owner_id: int, account_id: int) -> Account:
        async with self._uow_factory() as uow:
            return await self._owned(uow, owner_id, account_id)

    async def deposit(
        self,
        owner_id: int,
        account_id: int,
        amount: Money,
        description: str | None = None,
        idempotency_key: str | None = None,
    ) -> OperationResult:
        async def op(uow: UnitOfWork) -> Transaction:
            account = await self._owned(uow, owner_id, account_id, for_update=True)
            tx = account.deposit(amount, self._clock(), description)
            await uow.accounts.save(account)
            return await uow.transactions.add(tx)

        fingerprint = _fingerprint("deposit", account_id, amount, description)
        return await self._run(owner_id, idempotency_key, fingerprint, op)

    async def withdraw(
        self,
        owner_id: int,
        account_id: int,
        amount: Money,
        description: str | None = None,
        idempotency_key: str | None = None,
    ) -> OperationResult:
        async def op(uow: UnitOfWork) -> Transaction:
            account = await self._owned(uow, owner_id, account_id, for_update=True)
            tx = account.withdraw(amount, self._clock(), description)
            await uow.accounts.save(account)
            return await uow.transactions.add(tx)

        fingerprint = _fingerprint("withdraw", account_id, amount, description)
        return await self._run(owner_id, idempotency_key, fingerprint, op)

    async def transfer(
        self,
        owner_id: int,
        source_id: int,
        target_id: int,
        amount: Money,
        idempotency_key: str | None = None,
    ) -> OperationResult:
        async def op(uow: UnitOfWork) -> Transaction:
            # Lock in a stable order to avoid deadlocks between opposite transfers.
            first, second = sorted((source_id, target_id))
            locked = {
                first: await self._owned(uow, owner_id, first, for_update=True),
                second: await self._owned(uow, owner_id, second, for_update=True),
            }
            source, target = locked[source_id], locked[target_id]
            out, inc = source.transfer_to(target, amount, self._clock())
            await uow.accounts.save(source)
            await uow.accounts.save(target)
            saved_out = await uow.transactions.add(out)
            await uow.transactions.add(inc)
            return saved_out

        fingerprint = _fingerprint("transfer", source_id, amount, str(target_id))
        return await self._run(owner_id, idempotency_key, fingerprint, op)

    async def statement(
        self,
        owner_id: int,
        account_id: int,
        *,
        start: datetime | None = None,
        end: datetime | None = None,
        limit: int = 50,
        offset: int = 0,
    ) -> Statement:
        async with self._uow_factory() as uow:
            account = await self._owned(uow, owner_id, account_id)
            items, total = await uow.transactions.list_for_account(
                account_id, start=start, end=end, limit=limit, offset=offset
            )
            return Statement(account, items, total, limit, offset)

    async def _run(
        self,
        owner_id: int,
        idempotency_key: str | None,
        fingerprint: str,
        op: Callable[[UnitOfWork], Awaitable[Transaction]],
    ) -> OperationResult:
        for attempt in range(1, self._max_retries + 1):
            async with self._uow_factory() as uow:
                if idempotency_key:
                    replay = await self._replay(uow, owner_id, idempotency_key, fingerprint)
                    if replay is not None:
                        return OperationResult(replay, replayed=True)
                try:
                    tx = await op(uow)
                    if idempotency_key:
                        assert tx.id is not None
                        await uow.idempotency.add(owner_id, idempotency_key, IdempotencyRecord(fingerprint, tx.id))
                    await uow.commit()
                    return OperationResult(tx)
                except ConcurrencyConflictError:
                    await uow.rollback()
                    logger.info("optimistic lock conflict, retrying", extra={"attempt": attempt})
        raise ConcurrencyConflictError("account was modified concurrently, try again")

    @staticmethod
    async def _replay(uow: UnitOfWork, owner_id: int, key: str, fingerprint: str) -> Transaction | None:
        record = await uow.idempotency.get(owner_id, key)
        if record is None:
            return None
        if record.fingerprint != fingerprint:
            raise IdempotencyKeyReuseError("Idempotency-Key already used with a different request")
        return await uow.transactions.get(record.transaction_id)

    @staticmethod
    async def _owned(uow: UnitOfWork, owner_id: int, account_id: int, *, for_update: bool = False) -> Account:
        account = await uow.accounts.get(account_id, for_update=for_update)
        if account is None or account.owner_id != owner_id:
            raise AccountNotFoundError(f"account {account_id} not found")
        return account


class AuthService:
    def __init__(self, uow_factory: UnitOfWorkFactory, hasher: PasswordHasher) -> None:
        self._uow_factory = uow_factory
        self._hasher = hasher

    async def register(self, username: str, password: str) -> User:
        async with self._uow_factory() as uow:
            if await uow.users.get_by_username(username) is not None:
                raise UserAlreadyExistsError(f"username {username!r} is already taken")
            user = await uow.users.add(User(username=username, password_hash=self._hasher.hash(password)))
            await uow.commit()
            return user

    async def user_exists(self, user_id: int) -> bool:
        async with self._uow_factory() as uow:
            return await uow.users.get(user_id) is not None

    async def authenticate(self, username: str, password: str) -> User:
        async with self._uow_factory() as uow:
            user = await uow.users.get_by_username(username)
        if user is None or not self._hasher.verify(password, user.password_hash):
            raise InvalidCredentialsError("invalid username or password")
        return user


def _fingerprint(operation: str, account_id: int, amount: Money, extra: str | None) -> str:
    raw = f"{operation}|{account_id}|{amount}|{extra or ''}"
    return hashlib.sha256(raw.encode()).hexdigest()

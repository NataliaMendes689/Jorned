"""SQLAlchemy implementations of the application ports."""

from __future__ import annotations

from datetime import UTC, datetime

from sqlalchemy import func, select, update
from sqlalchemy.exc import IntegrityError
from sqlalchemy.ext.asyncio import AsyncSession

from bank_api.application.ports import IdempotencyRecord
from bank_api.domain import Account, Money, Transaction, TransactionKind, User
from bank_api.domain.errors import ConcurrencyConflictError
from bank_api.infrastructure.orm import AccountRow, IdempotencyKeyRow, TransactionRow, UserRow


def as_utc(value: datetime) -> datetime:
    """SQLite drops tzinfo; every stored timestamp is UTC."""
    return value.replace(tzinfo=UTC) if value.tzinfo is None else value.astimezone(UTC)


def _to_account(row: AccountRow) -> Account:
    return Account(
        owner_id=row.owner_id,
        balance=Money(row.balance),
        id=row.id,
        created_at=as_utc(row.created_at),
        version=row.version,
    )


def _to_transaction(row: TransactionRow) -> Transaction:
    return Transaction(
        account_id=row.account_id,
        kind=TransactionKind(row.kind),
        amount=Money(row.amount),
        balance_after=Money(row.balance_after),
        occurred_at=as_utc(row.occurred_at),
        description=row.description,
        id=row.id,
    )


class SqlAccountRepository:
    def __init__(self, session: AsyncSession) -> None:
        self._session = session

    async def add(self, account: Account) -> Account:
        row = AccountRow(
            owner_id=account.owner_id,
            balance=account.balance.amount,
            version=account.version,
            created_at=account.created_at or datetime.now(UTC),
        )
        self._session.add(row)
        await self._session.flush()
        account.id = row.id
        account.created_at = as_utc(row.created_at)
        return account

    async def get(self, account_id: int, *, for_update: bool = False) -> Account | None:
        stmt = select(AccountRow).where(AccountRow.id == account_id).execution_options(populate_existing=True)
        if for_update:
            # Pessimistic row lock on PostgreSQL; ignored by SQLite, where the version check protects us.
            stmt = stmt.with_for_update()
        row = (await self._session.execute(stmt)).scalar_one_or_none()
        return _to_account(row) if row else None

    async def list_by_owner(self, owner_id: int) -> list[Account]:
        stmt = select(AccountRow).where(AccountRow.owner_id == owner_id).order_by(AccountRow.id)
        return [_to_account(r) for r in (await self._session.execute(stmt)).scalars()]

    async def save(self, account: Account) -> None:
        stmt = (
            update(AccountRow)
            .where(AccountRow.id == account.id, AccountRow.version == account.version)
            .values(balance=account.balance.amount, version=account.version + 1)
            .execution_options(synchronize_session=False)
        )
        result = await self._session.execute(stmt)
        if result.rowcount != 1:  # type: ignore[attr-defined]
            raise ConcurrencyConflictError(f"account {account.id} changed concurrently")
        account.version += 1


class SqlTransactionRepository:
    def __init__(self, session: AsyncSession) -> None:
        self._session = session

    async def add(self, transaction: Transaction) -> Transaction:
        row = TransactionRow(
            account_id=transaction.account_id,
            kind=transaction.kind.value,
            amount=transaction.amount.amount,
            balance_after=transaction.balance_after.amount,
            description=transaction.description,
            occurred_at=transaction.occurred_at,
        )
        self._session.add(row)
        await self._session.flush()
        return _to_transaction(row)

    async def get(self, transaction_id: int) -> Transaction | None:
        row = await self._session.get(TransactionRow, transaction_id)
        return _to_transaction(row) if row else None

    async def list_for_account(
        self,
        account_id: int,
        *,
        start: datetime | None,
        end: datetime | None,
        limit: int,
        offset: int,
    ) -> tuple[list[Transaction], int]:
        conditions = [TransactionRow.account_id == account_id]
        if start is not None:
            conditions.append(TransactionRow.occurred_at >= as_utc(start))
        if end is not None:
            conditions.append(TransactionRow.occurred_at < as_utc(end))
        total = await self._session.scalar(select(func.count()).select_from(TransactionRow).where(*conditions))
        stmt = (
            select(TransactionRow)
            .where(*conditions)
            .order_by(TransactionRow.occurred_at, TransactionRow.id)
            .limit(limit)
            .offset(offset)
        )
        rows = (await self._session.execute(stmt)).scalars()
        return [_to_transaction(r) for r in rows], int(total or 0)


class SqlUserRepository:
    def __init__(self, session: AsyncSession) -> None:
        self._session = session

    async def add(self, user: User) -> User:
        row = UserRow(username=user.username, password_hash=user.password_hash)
        self._session.add(row)
        await self._session.flush()
        return User(username=row.username, password_hash=row.password_hash, id=row.id)

    async def get(self, user_id: int) -> User | None:
        row = await self._session.get(UserRow, user_id)
        return User(row.username, row.password_hash, row.id) if row else None

    async def get_by_username(self, username: str) -> User | None:
        row = (await self._session.execute(select(UserRow).where(UserRow.username == username))).scalar_one_or_none()
        return User(row.username, row.password_hash, row.id) if row else None


class SqlIdempotencyRepository:
    def __init__(self, session: AsyncSession) -> None:
        self._session = session

    async def get(self, user_id: int, key: str) -> IdempotencyRecord | None:
        stmt = select(IdempotencyKeyRow).where(IdempotencyKeyRow.user_id == user_id, IdempotencyKeyRow.key == key)
        row = (await self._session.execute(stmt)).scalar_one_or_none()
        return IdempotencyRecord(row.fingerprint, row.transaction_id) if row else None

    async def add(self, user_id: int, key: str, record: IdempotencyRecord) -> None:
        self._session.add(
            IdempotencyKeyRow(
                user_id=user_id, key=key, fingerprint=record.fingerprint, transaction_id=record.transaction_id
            )
        )
        try:
            await self._session.flush()
        except IntegrityError as exc:
            # A concurrent request with the same key won the race; retrying will replay it.
            raise ConcurrencyConflictError("idempotency key registered concurrently") from exc

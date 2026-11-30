"""Integration tests against real databases: concurrency safety and Alembic migrations."""

from __future__ import annotations

import asyncio
from pathlib import Path

import pytest
from alembic import command
from alembic.config import Config
from sqlalchemy import inspect

from bank_api.application.services import BankService
from bank_api.domain import Money
from bank_api.domain.errors import InsufficientFundsError
from bank_api.infrastructure.database import SqlAlchemyUnitOfWork, build_engine, build_session_factory
from bank_api.infrastructure.orm import UserRow
from tests.conftest import create_schema, postgres_url

ROOT = Path(__file__).resolve().parents[1]


async def _race(url: str, withdrawals: int, amount: str, initial: str) -> tuple[int, int, Money]:
    await create_schema(url)
    engine = build_engine(url)
    factory = build_session_factory(engine)
    async with factory() as session:
        session.add(UserRow(id=1, username="race", password_hash="x"))
        await session.commit()
    bank = BankService(lambda: SqlAlchemyUnitOfWork(factory), max_retries=withdrawals + 2)
    account = await bank.open_account(1, Money.of(initial))
    assert account.id is not None
    account_id = account.id

    results = await asyncio.gather(
        *(bank.withdraw(1, account_id, Money.of(amount)) for _ in range(withdrawals)), return_exceptions=True
    )
    ok = sum(1 for r in results if not isinstance(r, BaseException))
    rejected = sum(1 for r in results if isinstance(r, InsufficientFundsError))
    final = (await bank.get_account(1, account_id)).balance
    statement = await bank.statement(1, account_id, limit=100)
    await engine.dispose()
    assert statement.total == ok + 1  # withdrawals + initial deposit
    return ok, rejected, final


async def test_concurrent_withdrawals_never_overdraw_sqlite(sqlite_url: str) -> None:
    ok, rejected, final = await _race(sqlite_url, withdrawals=2, amount="70", initial="100")
    assert (ok, rejected, final) == (1, 1, Money.of("30"))


async def test_many_concurrent_withdrawals_sqlite(sqlite_url: str) -> None:
    ok, rejected, final = await _race(sqlite_url, withdrawals=6, amount="30", initial="100")
    assert (ok, rejected, final) == (3, 3, Money.of("10"))


@pytest.mark.postgres
@pytest.mark.skipif(not postgres_url, reason="BANK_TEST_POSTGRES_URL not set")
async def test_concurrent_withdrawals_never_overdraw_postgres() -> None:
    assert postgres_url is not None
    ok, rejected, final = await _race(postgres_url, withdrawals=10, amount="30", initial="100")
    assert (ok, rejected, final) == (3, 7, Money.of("10"))


def test_alembic_migration_matches_orm(tmp_path: Path) -> None:
    db = tmp_path / "migrated.db"
    cfg = Config(str(ROOT / "alembic.ini"))
    cfg.attributes["configure_logger"] = False
    cfg.set_main_option("sqlalchemy.url", f"sqlite+aiosqlite:///{db.as_posix()}")
    command.upgrade(cfg, "head")

    async def tables() -> set[str]:
        engine = build_engine(f"sqlite+aiosqlite:///{db.as_posix()}")
        async with engine.connect() as conn:
            names = await conn.run_sync(lambda c: set(inspect(c).get_table_names()))
        await engine.dispose()
        return names

    assert {"users", "accounts", "transactions", "idempotency_keys"} <= asyncio.run(tables())
    command.downgrade(cfg, "base")

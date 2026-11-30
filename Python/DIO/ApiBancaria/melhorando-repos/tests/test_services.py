from datetime import UTC, datetime, timedelta

import pytest

from bank_api.application.services import AuthService, BankService
from bank_api.domain import Money, TransactionKind
from bank_api.domain.errors import (
    AccountNotFoundError,
    ConcurrencyConflictError,
    IdempotencyKeyReuseError,
    InsufficientFundsError,
    InvalidCredentialsError,
    UserAlreadyExistsError,
)
from tests.fakes import InMemoryUnitOfWork, PlainHasher, Store


class FakeClock:
    def __init__(self) -> None:
        self.now = datetime(2026, 1, 1, tzinfo=UTC)

    def __call__(self) -> datetime:
        self.now += timedelta(hours=1)
        return self.now


@pytest.fixture
def store() -> Store:
    return Store()


@pytest.fixture
def bank(store: Store) -> BankService:
    return BankService(lambda: InMemoryUnitOfWork(store), clock=FakeClock(), max_retries=3)


async def test_open_account_with_initial_deposit_records_transaction(bank: BankService, store: Store) -> None:
    account = await bank.open_account(owner_id=1, initial_deposit=Money.of("100"))
    assert account.balance == Money.of("100")
    assert [t.kind for t in store.transactions] == [TransactionKind.DEPOSIT]


async def test_other_owner_gets_not_found(bank: BankService) -> None:
    account = await bank.open_account(owner_id=1)
    assert account.id is not None
    with pytest.raises(AccountNotFoundError):
        await bank.deposit(owner_id=2, account_id=account.id, amount=Money.of("10"))


async def test_withdraw_over_balance_is_rejected(bank: BankService) -> None:
    account = await bank.open_account(1, Money.of("20"))
    assert account.id is not None
    with pytest.raises(InsufficientFundsError):
        await bank.withdraw(1, account.id, Money.of("20.01"))
    assert (await bank.get_account(1, account.id)).balance == Money.of("20")


async def test_idempotency_key_replays_without_duplicating(bank: BankService, store: Store) -> None:
    account = await bank.open_account(1)
    assert account.id is not None
    first = await bank.deposit(1, account.id, Money.of("10"), idempotency_key="k-1")
    second = await bank.deposit(1, account.id, Money.of("10"), idempotency_key="k-1")
    assert not first.replayed
    assert second.replayed
    assert first.transaction.id == second.transaction.id
    assert (await bank.get_account(1, account.id)).balance == Money.of("10")


async def test_idempotency_key_reuse_with_different_payload_fails(bank: BankService) -> None:
    account = await bank.open_account(1)
    assert account.id is not None
    await bank.deposit(1, account.id, Money.of("10"), idempotency_key="k-2")
    with pytest.raises(IdempotencyKeyReuseError):
        await bank.deposit(1, account.id, Money.of("99"), idempotency_key="k-2")


async def test_optimistic_conflict_is_retried(bank: BankService, store: Store) -> None:
    account = await bank.open_account(1, Money.of("50"))
    assert account.id is not None
    store.conflicts_to_inject = 2
    result = await bank.withdraw(1, account.id, Money.of("20"))
    assert result.transaction.balance_after == Money.of("30")


async def test_conflict_after_max_retries_surfaces(bank: BankService, store: Store) -> None:
    account = await bank.open_account(1, Money.of("50"))
    assert account.id is not None
    store.conflicts_to_inject = 10
    with pytest.raises(ConcurrencyConflictError):
        await bank.withdraw(1, account.id, Money.of("20"))


async def test_transfer_between_own_accounts(bank: BankService) -> None:
    a = await bank.open_account(1, Money.of("100"))
    b = await bank.open_account(1)
    assert a.id is not None
    assert b.id is not None
    await bank.transfer(1, a.id, b.id, Money.of("35.50"))
    assert (await bank.get_account(1, a.id)).balance == Money.of("64.50")
    assert (await bank.get_account(1, b.id)).balance == Money.of("35.50")


async def test_transfer_to_foreign_account_is_not_found(bank: BankService) -> None:
    a = await bank.open_account(1, Money.of("100"))
    foreign = await bank.open_account(2)
    assert a.id is not None
    assert foreign.id is not None
    with pytest.raises(AccountNotFoundError):
        await bank.transfer(1, a.id, foreign.id, Money.of("10"))


async def test_statement_paginates_and_filters_by_date(bank: BankService) -> None:
    account = await bank.open_account(1)
    assert account.id is not None
    for value in ("1", "2", "3", "4", "5"):
        await bank.deposit(1, account.id, Money.of(value))
    page = await bank.statement(1, account.id, limit=2, offset=2)
    assert page.total == 5
    assert [str(t.amount) for t in page.items] == ["3.00", "4.00"]
    cutoff = page.items[0].occurred_at
    filtered = await bank.statement(1, account.id, start=cutoff)
    assert filtered.total == 3


async def test_register_and_authenticate(store: Store) -> None:
    auth = AuthService(lambda: InMemoryUnitOfWork(store), PlainHasher())
    await auth.register("ana", "segredo-123")
    with pytest.raises(UserAlreadyExistsError):
        await auth.register("ana", "outra-senha")
    assert (await auth.authenticate("ana", "segredo-123")).username == "ana"
    with pytest.raises(InvalidCredentialsError):
        await auth.authenticate("ana", "errada")

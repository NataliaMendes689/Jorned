from datetime import UTC, datetime
from decimal import Decimal

import pytest

from bank_api.domain import Account, Money, TransactionKind
from bank_api.domain.errors import InsufficientFundsError, InvalidAmountError, SameAccountTransferError

NOW = datetime(2026, 11, 30, 12, 0, tzinfo=UTC)


def acc(balance: str = "100.00", id_: int = 1) -> Account:
    return Account(owner_id=1, balance=Money.of(balance), id=id_)


@pytest.mark.parametrize(
    ("raw", "expected"),
    [("10.005", "10.00"), ("10.015", "10.02"), ("0.125", "0.12"), ("7", "7.00"), (3, "3.00")],
)
def test_money_rounds_half_even_to_two_places(raw: str | int, expected: str) -> None:
    assert str(Money.of(raw)) == expected


def test_money_rejects_float() -> None:
    with pytest.raises(TypeError):
        Money.of(0.1)  # type: ignore[arg-type]


def test_money_rejects_garbage_and_infinity() -> None:
    with pytest.raises(InvalidAmountError):
        Money.of("dez reais")
    with pytest.raises(InvalidAmountError):
        Money(Decimal("Infinity"))


def test_money_arithmetic_is_exact() -> None:
    total = Money.of("0.10") + Money.of("0.20")
    assert total == Money.of("0.30")
    assert (Money.of("1.00") - Money.of("0.99")).amount == Decimal("0.01")


def test_deposit_increases_balance_and_records_transaction() -> None:
    a = acc()
    tx = a.deposit(Money.of("50.25"), NOW, "salário")
    assert a.balance == Money.of("150.25")
    assert tx.kind is TransactionKind.DEPOSIT
    assert tx.balance_after == Money.of("150.25")


@pytest.mark.parametrize("amount", ["0", "-10"])
def test_deposit_and_withdraw_reject_non_positive(amount: str) -> None:
    a = acc()
    with pytest.raises(InvalidAmountError):
        a.deposit(Money.of(amount), NOW)
    with pytest.raises(InvalidAmountError):
        a.withdraw(Money.of(amount), NOW)
    assert a.balance == Money.of("100")


def test_withdraw_insufficient_funds_keeps_balance() -> None:
    a = acc("30")
    with pytest.raises(InsufficientFundsError):
        a.withdraw(Money.of("30.01"), NOW)
    assert a.balance == Money.of("30")


def test_withdraw_entire_balance_is_allowed() -> None:
    a = acc("30")
    a.withdraw(Money.of("30"), NOW)
    assert a.balance == Money.zero()


def test_account_cannot_start_negative() -> None:
    with pytest.raises(InvalidAmountError):
        Account(owner_id=1, balance=Money.of("-1"))


def test_transfer_moves_money_and_creates_two_entries() -> None:
    src, dst = acc("100", 1), acc("0", 2)
    out, inc = src.transfer_to(dst, Money.of("40"), NOW)
    assert (src.balance, dst.balance) == (Money.of("60"), Money.of("40"))
    assert (out.kind, inc.kind) == (TransactionKind.TRANSFER_OUT, TransactionKind.TRANSFER_IN)
    assert inc.account_id == 2


def test_transfer_to_same_account_is_rejected() -> None:
    a = acc()
    with pytest.raises(SameAccountTransferError):
        a.transfer_to(a, Money.of("1"), NOW)

"""Value object for monetary amounts, always Decimal with two places."""

from __future__ import annotations

from dataclasses import dataclass
from decimal import ROUND_HALF_EVEN, Decimal, InvalidOperation

from bank_api.domain.errors import InvalidAmountError

CENTS = Decimal("0.01")


@dataclass(frozen=True, slots=True, order=True)
class Money:
    amount: Decimal

    def __post_init__(self) -> None:
        if isinstance(self.amount, float):
            raise TypeError("Money does not accept float; use str, int or Decimal")
        if not self.amount.is_finite():
            raise InvalidAmountError("amount must be a finite number")
        object.__setattr__(self, "amount", self.amount.quantize(CENTS, rounding=ROUND_HALF_EVEN))

    @classmethod
    def of(cls, value: str | int | Decimal) -> Money:
        if isinstance(value, float):
            raise TypeError("Money does not accept float; use str, int or Decimal")
        try:
            return cls(Decimal(value))
        except InvalidOperation as exc:
            raise InvalidAmountError(f"invalid amount: {value!r}") from exc

    @classmethod
    def zero(cls) -> Money:
        return cls(Decimal(0))

    @property
    def is_positive(self) -> bool:
        return self.amount > 0

    @property
    def is_negative(self) -> bool:
        return self.amount < 0

    def __add__(self, other: Money) -> Money:
        return Money(self.amount + other.amount)

    def __sub__(self, other: Money) -> Money:
        return Money(self.amount - other.amount)

    def __str__(self) -> str:
        return f"{self.amount:.2f}"

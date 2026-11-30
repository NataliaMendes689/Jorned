"""Domain and application errors mapped to problem+json responses by the API layer."""


class DomainError(Exception):
    """Base class for business rule violations."""

    title = "Business rule violation"


class InvalidAmountError(DomainError):
    title = "Invalid amount"


class InsufficientFundsError(DomainError):
    title = "Insufficient funds"


class SameAccountTransferError(DomainError):
    title = "Invalid transfer"


class AccountNotFoundError(DomainError):
    title = "Account not found"


class UserAlreadyExistsError(DomainError):
    title = "User already exists"


class InvalidCredentialsError(DomainError):
    title = "Invalid credentials"


class ConcurrencyConflictError(DomainError):
    title = "Concurrent modification"


class IdempotencyKeyReuseError(DomainError):
    title = "Idempotency key reuse"

from dataclasses import dataclass


@dataclass(frozen=True, slots=True)
class User:
    username: str
    password_hash: str
    id: int | None = None

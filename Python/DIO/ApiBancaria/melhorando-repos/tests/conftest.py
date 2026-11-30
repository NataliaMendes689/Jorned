from __future__ import annotations

import os
from collections.abc import AsyncIterator, Awaitable, Callable
from pathlib import Path

import httpx
import pytest
from fastapi import FastAPI

from bank_api.infrastructure.database import build_engine
from bank_api.infrastructure.orm import Base
from bank_api.main import create_app
from bank_api.settings import Settings

TEST_SECRET = "test-only-secret-with-at-least-32-characters!"
PASSWORD = "senha-forte-123"


def make_settings(database_url: str, **overrides: object) -> Settings:
    values: dict[str, object] = {
        "database_url": database_url,
        "jwt_secret": TEST_SECRET,
        "log_json": False,
        "log_level": "WARNING",
    }
    values.update(overrides)
    return Settings(**values)  # type: ignore[arg-type]


async def create_schema(url: str) -> None:
    engine = build_engine(url)
    async with engine.begin() as conn:
        await conn.run_sync(Base.metadata.drop_all)
        await conn.run_sync(Base.metadata.create_all)
    await engine.dispose()


@pytest.fixture
def sqlite_url(tmp_path: Path) -> str:
    return f"sqlite+aiosqlite:///{(tmp_path / 'bank.db').as_posix()}"


@pytest.fixture
async def app(sqlite_url: str) -> AsyncIterator[FastAPI]:
    await create_schema(sqlite_url)
    application = create_app(make_settings(sqlite_url))
    async with application.router.lifespan_context(application):
        yield application


@pytest.fixture
async def client(app: FastAPI) -> AsyncIterator[httpx.AsyncClient]:
    async with httpx.AsyncClient(transport=httpx.ASGITransport(app=app), base_url="http://test") as c:
        yield c


LoginFn = Callable[[str], Awaitable[dict[str, str]]]


@pytest.fixture
def login(client: httpx.AsyncClient) -> LoginFn:
    async def _login(username: str) -> dict[str, str]:
        await client.post("/auth/register", json={"username": username, "password": PASSWORD})
        r = await client.post("/auth/token", data={"username": username, "password": PASSWORD})
        assert r.status_code == 200, r.text
        return {"Authorization": f"Bearer {r.json()['access_token']}"}

    return _login


postgres_url = os.environ.get("BANK_TEST_POSTGRES_URL")

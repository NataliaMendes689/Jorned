"""Application factory: wires settings, database, services and routers."""

from __future__ import annotations

import logging
import time
import uuid
from collections.abc import AsyncIterator, Awaitable, Callable
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request, Response

from bank_api.api.problems import register_problem_handlers
from bank_api.api.routers import accounts_router, auth_router, health_router
from bank_api.application.services import AuthService, BankService
from bank_api.infrastructure.database import SqlAlchemyUnitOfWork, build_engine, build_session_factory
from bank_api.infrastructure.logging import configure_logging
from bank_api.infrastructure.security import Argon2PasswordHasher, TokenService
from bank_api.settings import Settings, get_settings

logger = logging.getLogger("bank_api.http")

DESCRIPTION = """
API assíncrona para **contas correntes**: depósitos, saques, transferências entre contas do
mesmo titular e extrato paginado.

* Autenticação **OAuth2 password flow** com **JWT** (`POST /auth/token`).
* Valores monetários em `Decimal` com 2 casas, serializados como string.
* Erros no formato **RFC 9457** (`application/problem+json`).
* Header opcional `Idempotency-Key` nas operações financeiras.
"""

TAGS = [
    {"name": "auth", "description": "Cadastro de usuário e emissão de token."},
    {"name": "accounts", "description": "Contas, transações e extrato do usuário autenticado."},
    {"name": "health", "description": "Verificação de disponibilidade."},
]


def create_app(settings: Settings | None = None) -> FastAPI:
    settings = settings or get_settings()
    configure_logging(settings.log_level, settings.log_json)

    @asynccontextmanager
    async def lifespan(app: FastAPI) -> AsyncIterator[None]:
        engine = build_engine(settings.database_url)
        session_factory = build_session_factory(engine)

        def uow_factory() -> SqlAlchemyUnitOfWork:
            return SqlAlchemyUnitOfWork(session_factory)

        app.state.engine = engine
        app.state.bank_service = BankService(uow_factory)
        app.state.auth_service = AuthService(uow_factory, Argon2PasswordHasher())
        app.state.token_service = TokenService(settings)
        yield
        await engine.dispose()

    app = FastAPI(
        title=settings.app_name,
        version="2.0.0",
        summary="Depósitos, saques e extrato de contas correntes com FastAPI assíncrono.",
        description=DESCRIPTION,
        openapi_tags=TAGS,
        lifespan=lifespan,
    )
    register_problem_handlers(app)
    app.include_router(health_router)
    app.include_router(auth_router)
    app.include_router(accounts_router)

    @app.middleware("http")
    async def access_log(request: Request, call_next: Callable[[Request], Awaitable[Response]]) -> Response:
        request_id = request.headers.get("X-Request-ID") or uuid.uuid4().hex
        started = time.perf_counter()
        response = await call_next(request)
        response.headers["X-Request-ID"] = request_id
        logger.info(
            "request",
            extra={
                "request_id": request_id,
                "method": request.method,
                "path": request.url.path,
                "status": response.status_code,
                "duration_ms": round((time.perf_counter() - started) * 1000, 2),
            },
        )
        return response

    return app

"""Exception handlers that render RFC 9457 application/problem+json responses."""

from __future__ import annotations

from typing import Any

from fastapi import FastAPI, Request, status
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from starlette.exceptions import HTTPException as StarletteHTTPException

from bank_api.domain import errors

PROBLEM_JSON = "application/problem+json"
TYPE_BASE = "https://bank-api.local/problems/"

_DOMAIN_STATUS: dict[type[errors.DomainError], tuple[int, str]] = {
    errors.AccountNotFoundError: (status.HTTP_404_NOT_FOUND, "account-not-found"),
    errors.InsufficientFundsError: (status.HTTP_409_CONFLICT, "insufficient-funds"),
    errors.ConcurrencyConflictError: (status.HTTP_409_CONFLICT, "concurrent-modification"),
    errors.UserAlreadyExistsError: (status.HTTP_409_CONFLICT, "user-already-exists"),
    errors.InvalidCredentialsError: (status.HTTP_401_UNAUTHORIZED, "invalid-credentials"),
    errors.IdempotencyKeyReuseError: (status.HTTP_422_UNPROCESSABLE_CONTENT, "idempotency-key-reuse"),
    errors.InvalidAmountError: (status.HTTP_422_UNPROCESSABLE_CONTENT, "invalid-amount"),
    errors.SameAccountTransferError: (status.HTTP_422_UNPROCESSABLE_CONTENT, "invalid-transfer"),
}


def problem(
    request: Request,
    status_code: int,
    title: str,
    detail: str | None = None,
    type_: str = "about:blank",
    headers: dict[str, str] | None = None,
    **extra: Any,
) -> JSONResponse:
    body: dict[str, Any] = {
        "type": type_,
        "title": title,
        "status": status_code,
        "detail": detail,
        "instance": request.url.path,
    }
    body.update(extra)
    return JSONResponse(body, status_code=status_code, media_type=PROBLEM_JSON, headers=headers)


async def _domain_handler(request: Request, exc: Exception) -> JSONResponse:
    assert isinstance(exc, errors.DomainError)
    code, slug = _DOMAIN_STATUS.get(type(exc), (status.HTTP_422_UNPROCESSABLE_CONTENT, "business-rule"))
    headers = {"WWW-Authenticate": "Bearer"} if code == status.HTTP_401_UNAUTHORIZED else None
    return problem(request, code, exc.title, str(exc), TYPE_BASE + slug, headers)


async def _validation_handler(request: Request, exc: Exception) -> JSONResponse:
    assert isinstance(exc, RequestValidationError)
    details = [
        {"loc": list(e.get("loc", ())), "msg": e.get("msg", ""), "type": e.get("type", "")} for e in exc.errors()
    ]
    return problem(
        request,
        status.HTTP_422_UNPROCESSABLE_CONTENT,
        "Validation error",
        "The request has invalid fields.",
        TYPE_BASE + "validation-error",
        errors=details,
    )


async def _http_handler(request: Request, exc: Exception) -> JSONResponse:
    assert isinstance(exc, StarletteHTTPException)
    title = {401: "Unauthorized", 403: "Forbidden", 404: "Not Found", 405: "Method Not Allowed"}.get(
        exc.status_code, "HTTP error"
    )
    return problem(request, exc.status_code, title, str(exc.detail), headers=getattr(exc, "headers", None))


def register_problem_handlers(app: FastAPI) -> None:
    app.add_exception_handler(errors.DomainError, _domain_handler)
    app.add_exception_handler(RequestValidationError, _validation_handler)
    app.add_exception_handler(StarletteHTTPException, _http_handler)

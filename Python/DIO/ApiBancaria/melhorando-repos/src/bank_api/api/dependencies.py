from __future__ import annotations

from typing import Annotated

from fastapi import Depends, HTTPException, Request, status
from fastapi.security import OAuth2PasswordBearer

from bank_api.application.services import AuthService, BankService
from bank_api.infrastructure.security import InvalidTokenError, TokenService

oauth2_scheme = OAuth2PasswordBearer(tokenUrl="/auth/token")


def get_bank_service(request: Request) -> BankService:
    service: BankService = request.app.state.bank_service
    return service


def get_auth_service(request: Request) -> AuthService:
    service: AuthService = request.app.state.auth_service
    return service


def get_token_service(request: Request) -> TokenService:
    service: TokenService = request.app.state.token_service
    return service


async def get_current_user_id(
    token: Annotated[str, Depends(oauth2_scheme)],
    tokens: Annotated[TokenService, Depends(get_token_service)],
    auth: Annotated[AuthService, Depends(get_auth_service)],
) -> int:
    try:
        user_id = tokens.decode_user_id(token)
    except InvalidTokenError as exc:
        raise HTTPException(
            status.HTTP_401_UNAUTHORIZED, "Invalid or expired token.", headers={"WWW-Authenticate": "Bearer"}
        ) from exc
    if not await auth.user_exists(user_id):
        raise HTTPException(
            status.HTTP_401_UNAUTHORIZED, "User no longer exists.", headers={"WWW-Authenticate": "Bearer"}
        )
    return user_id


CurrentUser = Annotated[int, Depends(get_current_user_id)]
Bank = Annotated[BankService, Depends(get_bank_service)]
Auth = Annotated[AuthService, Depends(get_auth_service)]
Tokens = Annotated[TokenService, Depends(get_token_service)]

from fastapi import APIRouter, Depends, status

from src.schemas.transaction import TransactionIn
from src.security import login_required
from src.services.transaction import TransactionService
from src.views.transaction import TransactionOut

router = APIRouter(prefix="/transactions", dependencies=[Depends(login_required)])

service = TransactionService()


@router.post(
    "/",
    status_code=status.HTTP_201_CREATED,
    response_model=TransactionOut,
    summary="Registra depósito ou saque",
    responses={404: {"description": "Conta não encontrada"}, 409: {"description": "Saldo insuficiente"}},
)
async def create_transaction(transaction: TransactionIn):
    return await service.create(transaction)

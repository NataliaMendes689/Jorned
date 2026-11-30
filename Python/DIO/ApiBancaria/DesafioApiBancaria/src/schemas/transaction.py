from pydantic import BaseModel, ConfigDict, Field, PositiveFloat

from src.models.transaction import TransactionType


class TransactionIn(BaseModel):
    model_config = ConfigDict(use_enum_values=True)

    account_id: int = Field(description="Conta corrente da transação.", examples=[1])
    type: TransactionType = Field(description="Tipo da transação: depósito ou saque.", examples=["deposit"])
    amount: PositiveFloat = Field(description="Valor positivo da transação.", examples=[50.0])

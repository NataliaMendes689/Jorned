from pydantic import BaseModel, Field


class AccountIn(BaseModel):
    user_id: int = Field(description="Identificador do usuário titular da conta.", examples=[1])
    balance: float = Field(ge=0, description="Saldo inicial da conta (não pode ser negativo).", examples=[100.0])

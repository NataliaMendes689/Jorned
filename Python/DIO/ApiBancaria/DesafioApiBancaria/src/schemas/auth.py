from pydantic import BaseModel, Field


class LoginIn(BaseModel):
    user_id: int = Field(description="Identificador do usuário que deseja autenticar.", examples=[1])

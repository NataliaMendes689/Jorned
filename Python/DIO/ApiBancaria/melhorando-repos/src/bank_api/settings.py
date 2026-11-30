from functools import lru_cache

from pydantic import Field
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_prefix="BANK_", env_file=".env", extra="ignore")

    app_name: str = "API Bancária Assíncrona"
    environment: str = "local"
    database_url: str = "sqlite+aiosqlite:///./bank.db"
    jwt_secret: str = Field(min_length=32)
    jwt_algorithm: str = "HS256"
    jwt_issuer: str = "bank-api"
    jwt_audience: str = "bank-api-clients"
    access_token_expire_minutes: int = Field(default=30, gt=0)
    log_level: str = "INFO"
    log_json: bool = True


@lru_cache
def get_settings() -> Settings:
    return Settings()

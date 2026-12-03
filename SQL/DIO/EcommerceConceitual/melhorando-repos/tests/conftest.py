"""Cada teste recebe o esquema recriado do zero com os dados de exemplo num PostgreSQL real."""
import os
from pathlib import Path

import psycopg
import pytest

SQL = Path(__file__).resolve().parent.parent / "sql"
URL = os.environ.get("DATABASE_URL", "postgresql://ecommerce:ecommerce@localhost:55432/ecommerce")


def carregar(conn, nome):
    conn.execute((SQL / nome).read_text(encoding="utf-8"))


@pytest.fixture
def db():
    with psycopg.connect(URL, autocommit=True, cursor_factory=psycopg.ClientCursor) as conn:
        carregar(conn, "01_esquema.sql")
        carregar(conn, "02_dados.sql")
        conn.execute("SET search_path TO ecommerce")
        yield conn


@pytest.fixture
def consultas():
    nomes, atual = {}, None
    for linha in (SQL / "03_consultas.sql").read_text(encoding="utf-8").splitlines():
        if linha.startswith("-- @name:"):
            atual = linha.split(":", 1)[1].strip()
            nomes[atual] = []
        elif atual:
            nomes[atual].append(linha)
    return {nome: "\n".join(linhas) for nome, linhas in nomes.items()}

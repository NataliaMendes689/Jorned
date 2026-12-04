"""Fixtures: cada teste recebe o banco recriado do zero (esquema + dados) num MySQL 8.4 real."""
import os
from pathlib import Path

import pymysql
import pytest

from sqlscript import consultas as separar_consultas
from sqlscript import executar

RAIZ = Path(__file__).resolve().parent.parent
SQL = RAIZ / "sql"
PRIMEIRA_ENTREGA = RAIZ.parent / "DesafioEcommerceLogico"


def conectar():
    return pymysql.connect(
        host=os.environ.get("MYSQL_HOST", "127.0.0.1"),
        port=int(os.environ.get("MYSQL_PORT", "53306")),
        user=os.environ.get("MYSQL_USER", "root"),
        password=os.environ.get("MYSQL_PASSWORD", "ecommerce"),
        charset="utf8mb4",
        autocommit=True,
    )


def carregar(pasta: Path):
    conexao = conectar()
    executar(conexao, pasta / "01_esquema.sql")
    executar(conexao, pasta / "02_dados.sql")
    return conexao


@pytest.fixture
def db():
    """Banco endurecido (`ecommerce_seguro`) com os dados de exemplo."""
    conexao = carregar(SQL)
    yield conexao
    conexao.close()


@pytest.fixture
def primeira():
    """Banco da primeira entrega (`ecommerce`) com os dados de exemplo."""
    conexao = carregar(PRIMEIRA_ENTREGA)
    yield conexao
    conexao.close()


@pytest.fixture(scope="session")
def consultas():
    return separar_consultas((SQL / "03_consultas.sql").read_text(encoding="utf-8"))


@pytest.fixture(scope="session")
def consultas_primeira():
    return separar_consultas((PRIMEIRA_ENTREGA / "03_consultas.sql").read_text(encoding="utf-8"))


def linhas(conexao, sql, *parametros):
    with conexao.cursor() as cursor:
        cursor.execute(sql, parametros or None)
        return [tuple(linha) for linha in cursor.fetchall()]


def recusa(conexao, sql, regra, *parametros):
    """O comando precisa falhar, e a mensagem do MySQL precisa citar a regra (constraint ou trigger)."""
    with pytest.raises(pymysql.MySQLError) as erro:
        linhas(conexao, sql, *parametros)
    assert regra in str(erro.value)

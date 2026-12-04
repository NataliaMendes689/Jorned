"""Fixtures: cada teste recebe os bancos recriados do zero num MySQL 8.4 real."""
import os
from pathlib import Path

import pymysql
import pytest

from sqlscript import executar

RAIZ = Path(__file__).resolve().parent.parent
SQL = RAIZ / "sql"
PRIMEIRA_ENTREGA = RAIZ.parent / "DesafioViewsTriggers"
COMPANY = ("01_company_esquema.sql", "02_company_dados.sql", "03_company_views.sql", "04_company_acessos.sql")
USUARIOS = {"gerente": ("ana_gerente", "Gerente#Ficticio1"), "empregado": ("bruno_empregado", "Empregado#Ficticio1")}


def conectar(usuario=None, senha=None, banco=None):
    return pymysql.connect(
        host=os.environ.get("MYSQL_HOST", "127.0.0.1"),
        port=int(os.environ.get("MYSQL_PORT", "53309")),
        user=usuario or os.environ.get("MYSQL_USER", "root"),
        password=senha or os.environ.get("MYSQL_PASSWORD", "views"),
        database=banco,
        charset="utf8mb4",
        autocommit=True,
    )


def carregar(pasta: Path, *arquivos: str):
    conexao = conectar()
    for arquivo in arquivos:
        executar(conexao, pasta / arquivo)
    return conexao


@pytest.fixture
def company():
    """company_views com dados, views, papéis e usuários."""
    conexao = carregar(SQL, *COMPANY)
    yield conexao
    conexao.close()


@pytest.fixture
def como(company):
    """Abre conexões como os usuários criados no script de acessos."""
    abertas = []

    def abrir(tipo):
        usuario, senha = USUARIOS[tipo]
        conexao = conectar(usuario, senha, "company_views")
        abertas.append(conexao)
        return conexao

    yield abrir
    for conexao in abertas:
        conexao.close()


@pytest.fixture
def ecommerce():
    conexao = carregar(SQL, "05_ecommerce.sql")
    yield conexao
    conexao.close()


@pytest.fixture
def primeira():
    """Todos os scripts da primeira entrega, inclusive os comandos de exemplo."""
    nomes = sorted(caminho.name for caminho in PRIMEIRA_ENTREGA.glob("0*.sql"))
    conexao = carregar(PRIMEIRA_ENTREGA, *nomes)
    yield conexao
    conexao.close()


def linhas(conexao, sql, *parametros):
    with conexao.cursor() as cursor:
        cursor.execute(sql, parametros or None)
        return [tuple(linha) for linha in cursor.fetchall()]


def recusa(conexao, sql, codigo, mensagem=""):
    """O comando precisa falhar com o código de erro do MySQL e a mensagem esperada."""
    with pytest.raises(pymysql.MySQLError) as erro:
        linhas(conexao, sql)
    assert erro.value.args[0] == codigo
    assert mensagem in erro.value.args[1]

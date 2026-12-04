"""Fixtures: cada teste recebe os bancos recriados do zero num MySQL 8.4 real."""
import os
from pathlib import Path

import pymysql
import pytest

from sqlscript import executar

RAIZ = Path(__file__).resolve().parent.parent
SQL = RAIZ / "sql"
PRIMEIRA_ENTREGA = RAIZ.parent / "DesafioTransacoesBackup"
SENHA = os.environ.get("MYSQL_PASSWORD", "transacoes")


def conectar(banco=None, autocommit=True):
    return pymysql.connect(
        host=os.environ.get("MYSQL_HOST", "127.0.0.1"),
        port=int(os.environ.get("MYSQL_PORT", "53310")),
        user=os.environ.get("MYSQL_USER", "root"),
        password=SENHA,
        database=banco,
        charset="utf8mb4",
        autocommit=autocommit,
    )


def carregar(pasta: Path, *arquivos: str):
    conexao = conectar()
    for arquivo in arquivos:
        executar(conexao, pasta / arquivo)
    return conexao


@pytest.fixture
def loja():
    """loja_tx e fidelidade_tx recriados; a conexão começa em loja_tx."""
    conexao = carregar(SQL, "01_loja.sql", "02_fidelidade.sql")
    conexao.select_db("loja_tx")
    yield conexao
    conexao.close()


@pytest.fixture
def outra(loja):
    """Segunda sessão, sem autocommit, para os testes de isolamento."""
    conexoes = []

    def abrir(banco="loja_tx"):
        conexao = conectar(banco, autocommit=False)
        conexoes.append(conexao)
        return conexao

    yield abrir
    for conexao in conexoes:
        conexao.close()


@pytest.fixture
def primeira():
    """Scripts da primeira entrega, do 01 ao 05, com os comandos de exemplo."""
    nomes = sorted(caminho.name for caminho in PRIMEIRA_ENTREGA.glob("0*.sql"))
    conexao = carregar(PRIMEIRA_ENTREGA, *nomes)
    yield conexao
    conexao.close()


def linhas(conexao, sql, *parametros):
    with conexao.cursor() as cursor:
        cursor.execute(sql, parametros or None)
        return [tuple(linha) for linha in cursor.fetchall()]


def recusa(conexao, sql, codigo, mensagem="", *parametros):
    """O comando precisa falhar com o código de erro do MySQL e a mensagem esperada."""
    with pytest.raises(pymysql.MySQLError) as erro:
        linhas(conexao, sql, *parametros)
    assert erro.value.args[0] == codigo
    assert mensagem in erro.value.args[1]


def estado(conexao, banco="loja_tx"):
    """Fotografia do banco para comparar antes e depois de uma falha."""
    return {tabela: linhas(conexao, f"SELECT * FROM {banco}.{tabela} ORDER BY 1")
            for (tabela,) in linhas(conexao, "SELECT table_name FROM information_schema.tables "
                                             "WHERE table_schema = %s ORDER BY 1", banco)}

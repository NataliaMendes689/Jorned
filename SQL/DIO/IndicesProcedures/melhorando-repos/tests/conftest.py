"""Fixtures: cada teste recebe os bancos recriados do zero num MySQL 8.4 real."""
import os
from pathlib import Path

import pymysql
import pytest

from sqlscript import consultas as separar_consultas
from sqlscript import executar

RAIZ = Path(__file__).resolve().parent.parent
SQL = RAIZ / "sql"
PRIMEIRA_ENTREGA = RAIZ.parent / "DesafioIndicesProcedures"
COMPANY = ("01_company_esquema.sql", "02_company_dados.sql")


def conectar():
    return pymysql.connect(
        host=os.environ.get("MYSQL_HOST", "127.0.0.1"),
        port=int(os.environ.get("MYSQL_PORT", "53308")),
        user=os.environ.get("MYSQL_USER", "root"),
        password=os.environ.get("MYSQL_PASSWORD", "indices"),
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
    """company_otimizada com os dados de exemplo e os índices extras."""
    conexao = carregar(SQL, *COMPANY, "03_company_indices.sql")
    yield conexao
    conexao.close()


@pytest.fixture
def company_sem_indices():
    """company_otimizada só com PK, UNIQUE e FKs, para comparar os planos."""
    conexao = carregar(SQL, *COMPANY)
    linhas(conexao, "ANALYZE TABLE employee, department, dept_locations")
    yield conexao
    conexao.close()


@pytest.fixture
def universidade():
    conexao = carregar(SQL, "05_universidade.sql")
    yield conexao
    conexao.close()


@pytest.fixture
def ecommerce():
    conexao = carregar(SQL, "06_ecommerce.sql")
    yield conexao
    conexao.close()


@pytest.fixture
def primeira():
    """Todos os scripts da primeira entrega, inclusive as chamadas de exemplo das procedures."""
    nomes = sorted(caminho.name for caminho in PRIMEIRA_ENTREGA.glob("0*.sql"))
    conexao = carregar(PRIMEIRA_ENTREGA, *nomes)
    yield conexao
    conexao.close()


@pytest.fixture(scope="session")
def consultas():
    return separar_consultas((SQL / "04_company_consultas.sql").read_text(encoding="utf-8"))


@pytest.fixture(scope="session")
def consultas_primeira():
    return separar_consultas((PRIMEIRA_ENTREGA / "04_company_consultas.sql").read_text(encoding="utf-8"))


def linhas(conexao, sql, *parametros):
    with conexao.cursor() as cursor:
        cursor.execute(sql, parametros or None)
        return [tuple(linha) for linha in cursor.fetchall()]


def plano(conexao, sql):
    """Linhas do EXPLAIN tradicional indexadas pela tabela (alias) da consulta."""
    with conexao.cursor(pymysql.cursors.DictCursor) as cursor:
        cursor.execute("EXPLAIN " + sql)
        return {linha["table"]: linha for linha in cursor.fetchall()}


def chamar(conexao, procedure, *argumentos):
    """Chama a procedure com o OUT p_linhas no fim; devolve (linhas do SELECT, p_linhas)."""
    marcas = ", ".join(["%s"] * len(argumentos) + ["@p_linhas"])
    with conexao.cursor() as cursor:
        cursor.execute(f"CALL {procedure}({marcas})", argumentos)
        resultado = [tuple(linha) for linha in cursor.fetchall()] if cursor.description else []
        while cursor.nextset():
            pass
        cursor.execute("SELECT @p_linhas")
        return resultado, cursor.fetchone()[0]


def recusa(conexao, procedure, mensagem, *argumentos):
    """A chamada precisa falhar com a mensagem esperada (SIGNAL ou erro do próprio MySQL)."""
    linhas(conexao, "SET @p_linhas = NULL")
    with pytest.raises(pymysql.MySQLError) as erro:
        chamar(conexao, procedure, *argumentos)
    assert mensagem in str(erro.value)

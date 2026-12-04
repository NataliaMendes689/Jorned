"""Índices: o otimizador passa a usá-los, são BTREE e nenhum é redundante.

O marcador `cobre` lista os índices exercitados; test_catalogo.py exige que todos estejam cobertos.
"""
import pymysql
import pytest

from conftest import SQL, linhas, plano
from sqlscript import executar

cobre = pytest.mark.cobre

EMPREGADOS_DO_DEPTO = "SELECT e.fname, e.lname FROM employee e WHERE e.dno = 5 ORDER BY e.fname, e.lname"
DEPTOS_NA_CIDADE = ("SELECT d.dname FROM dept_locations l JOIN department d ON d.dnumber = l.dnumber "
                    "WHERE l.dlocation = 'Recife'")
CONTAGEM = ("SELECT d.dname, COUNT(*) FROM employee e JOIN department d ON d.dnumber = e.dno "
            "GROUP BY d.dnumber, d.dname")
RELACAO = ("SELECT d.dname, e.fname, e.lname FROM department d JOIN employee e ON e.dno = d.dnumber "
           "ORDER BY d.dname, e.fname, e.lname")


def criar_indices(conexao):
    executar(conexao, SQL / "03_company_indices.sql")


def indices(conexao):
    """{(tabela, índice): [colunas em ordem]} do company_otimizada."""
    registros = linhas(conexao, "SELECT table_name, index_name, column_name FROM information_schema.statistics "
                                "WHERE table_schema = 'company_otimizada' ORDER BY table_name, index_name, seq_in_index")
    saida = {}
    for tabela, indice, coluna in registros:
        saida.setdefault((tabela, indice), []).append(coluna)
    return saida


@cobre("idx_employee_dno_nome")
def test_empregados_do_departamento_antes_e_depois(company_sem_indices):
    antes = plano(company_sem_indices, EMPREGADOS_DO_DEPTO)["e"]
    criar_indices(company_sem_indices)
    depois = plano(company_sem_indices, EMPREGADOS_DO_DEPTO)["e"]
    assert antes["key"] == "fk_employee_department" and "Using filesort" in antes["Extra"]
    assert (depois["type"], depois["key"]) == ("ref", "idx_employee_dno_nome")
    assert depois["Extra"] == "Using index"


@cobre("idx_dept_locations_cidade")
def test_departamentos_na_cidade_antes_e_depois(company_sem_indices):
    antes = plano(company_sem_indices, DEPTOS_NA_CIDADE)
    criar_indices(company_sem_indices)
    depois = plano(company_sem_indices, DEPTOS_NA_CIDADE)
    assert antes["l"]["key"] != "idx_dept_locations_cidade"
    assert (depois["l"]["type"], depois["l"]["key"], depois["l"]["Extra"]) == (
        "ref", "idx_dept_locations_cidade", "Using index")
    assert depois["d"]["type"] == "eq_ref"


@cobre("idx_employee_dno_nome")
@pytest.mark.parametrize("sql", [CONTAGEM, RELACAO])
def test_perguntas_do_desafio_usam_o_indice_covering(company, sql):
    empregado = plano(company, sql)["e"]
    assert empregado["key"] == "idx_employee_dno_nome"
    assert "Using index" in empregado["Extra"]


@cobre("idx_employee_dno_nome")
def test_explain_analyze_mostra_leitura_so_do_indice(company):
    (arvore,), = linhas(company, "EXPLAIN ANALYZE " + CONTAGEM)
    assert "Covering index scan on e using idx_employee_dno_nome" in arvore
    assert "actual time=" in arvore


@cobre("idx_employee_dno_nome", "idx_dept_locations_cidade")
def test_indices_extras_sao_btree_com_as_colunas_certas(company):
    assert linhas(company, "SELECT index_name, GROUP_CONCAT(column_name ORDER BY seq_in_index), MAX(index_type) "
                           "FROM information_schema.statistics WHERE table_schema = 'company_otimizada' "
                           "AND index_name LIKE 'idx\\_%' GROUP BY index_name ORDER BY index_name") == [
        ("idx_dept_locations_cidade", "dlocation", "BTREE"),
        ("idx_employee_dno_nome", "dno,fname,lname", "BTREE"),
    ]


def test_innodb_troca_hash_por_btree(company):
    linhas(company, "CREATE INDEX idx_tmp_hash ON project (plocation) USING HASH")
    assert linhas(company, "SELECT index_type FROM information_schema.statistics WHERE table_schema = "
                           "'company_otimizada' AND index_name = 'idx_tmp_hash'") == [("BTREE",)]


def test_indice_automatico_da_fk_foi_substituido(company_sem_indices):
    assert ("employee", "fk_employee_department") in indices(company_sem_indices)
    criar_indices(company_sem_indices)
    assert ("employee", "fk_employee_department") not in indices(company_sem_indices)
    with pytest.raises(pymysql.MySQLError, match="needed in a foreign key constraint"):
        linhas(company_sem_indices, "DROP INDEX idx_employee_dno_nome ON employee")


def test_nenhum_indice_e_prefixo_de_outro(company):
    por_tabela = {}
    for (tabela, nome), colunas in indices(company).items():
        por_tabela.setdefault(tabela, []).append((nome, colunas))
    redundantes = [
        (tabela, a, b)
        for tabela, lista in por_tabela.items()
        for a, cols_a in lista
        for b, cols_b in lista
        if a != b and cols_b[: len(cols_a)] == cols_a
    ]
    assert len(por_tabela) == 6
    assert redundantes == []

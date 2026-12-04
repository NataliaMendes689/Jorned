"""Cada consulta nomeada do 04_company_consultas.sql responde exatamente o esperado com os dados de exemplo."""
import pytest

from conftest import SQL, linhas

ESPERADO = {
    "departamento_mais_pessoas": [("Pesquisa", 5)],
    "departamentos_por_cidade": [
        ("Campinas", 2, "Inovação, Pesquisa"),
        ("Curitiba", 2, "Administração, Operações"),
        ("Recife", 2, "Operações, Pesquisa"),
        ("São Paulo", 2, "Diretoria, Pesquisa"),
    ],
    "empregados_por_departamento": [
        ("Administração", "Lívia Prates"), ("Administração", "Otávio Brandão"), ("Administração", "Rafael Antunes"),
        ("Diretoria", "Helena Duarte"), ("Inovação", None),
        ("Operações", "Gustavo Nery"), ("Operações", "Paula Rezende"), ("Operações", "Renan Quintela"),
        ("Pesquisa", "Bianca Moreira"), ("Pesquisa", "Caio Valente"), ("Pesquisa", "Marina Siqueira"),
        ("Pesquisa", "Tiago Lacerda"), ("Pesquisa", "Yara Fontes"),
    ],
    "departamentos_na_cidade": [("Operações",), ("Pesquisa",)],
    "empregados_do_departamento": [
        ("Bianca", "Moreira"), ("Caio", "Valente"), ("Marina", "Siqueira"), ("Tiago", "Lacerda"), ("Yara", "Fontes"),
    ],
}


def test_todas_as_consultas_tem_resposta_esperada(consultas):
    assert set(consultas) == set(ESPERADO)


@pytest.mark.parametrize("nome", sorted(ESPERADO))
def test_resposta_exata(company, consultas, nome):
    assert linhas(company, consultas[nome]) == ESPERADO[nome]


def test_empate_no_maior_departamento_mostra_os_dois(company, consultas):
    linhas(company, "UPDATE employee SET dno = 7 WHERE ssn IN ('100000003', '100000004')")
    assert linhas(company, consultas["departamento_mais_pessoas"]) == [("Operações", 5), ("Pesquisa", 5)]


def test_cada_consulta_tem_a_pergunta_que_responde():
    blocos = (SQL / "04_company_consultas.sql").read_text(encoding="utf-8").split("-- @name:")[1:]
    assert len(blocos) == len(ESPERADO)
    assert all("-- Pergunta:" in bloco for bloco in blocos)

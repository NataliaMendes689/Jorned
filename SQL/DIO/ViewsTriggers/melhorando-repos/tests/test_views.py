"""Resultado de cada view com os dados fictícios."""
from decimal import Decimal

import pytest

from conftest import linhas, recusa


@pytest.mark.cobre("vw_empregados_por_departamento_local")
def test_empregados_por_departamento_e_local(company):
    assert linhas(company, "SELECT * FROM company_views.vw_empregados_por_departamento_local "
                           "ORDER BY departamento, localidade") == [
        ("Administração", "Curitiba", 3), ("Diretoria", "São Paulo", 1), ("Inovação", "Campinas", 0),
        ("Operações", "Curitiba", 3), ("Operações", "Recife", 3),
        ("Pesquisa", "Campinas", 5), ("Pesquisa", "Recife", 5), ("Pesquisa", "São Paulo", 5)]


@pytest.mark.cobre("vw_departamentos_gerentes")
def test_departamentos_e_gerentes(company):
    resultado = linhas(company, "SELECT numero, departamento, gerente FROM company_views.vw_departamentos_gerentes "
                                "ORDER BY numero")
    assert resultado == [(1, "Diretoria", "Helena Duarte"), (4, "Administração", "Rafael Antunes"),
                         (5, "Pesquisa", "Marina Siqueira"), (7, "Operações", "Gustavo Nery"), (8, "Inovação", None)]


@pytest.mark.cobre("vw_projetos_mais_empregados")
def test_projetos_em_ordem_decrescente(company):
    assert linhas(company, "SELECT * FROM company_views.vw_projetos_mais_empregados") == [
        (1, "Laboratório Vivo", "São Paulo", 3), (1, "Sensor Aurora", "Campinas", 3),
        (2, "Portal Interno", "Curitiba", 2), (2, "Rota Expressa", "Recife", 2)]


@pytest.mark.cobre("vw_projetos_departamentos_gerentes")
def test_projetos_departamentos_e_gerentes(company):
    assert linhas(company, "SELECT * FROM company_views.vw_projetos_departamentos_gerentes ORDER BY projeto") == [
        ("Laboratório Vivo", "Pesquisa", "Marina Siqueira"), ("Portal Interno", "Administração", "Rafael Antunes"),
        ("Rota Expressa", "Operações", "Gustavo Nery"), ("Sensor Aurora", "Pesquisa", "Marina Siqueira")]


@pytest.mark.cobre("vw_empregados_dependentes_gerentes")
def test_empregados_com_dependentes_e_se_sao_gerentes(company):
    assert linhas(company, "SELECT * FROM company_views.vw_empregados_dependentes_gerentes ORDER BY empregado") == [
        ("Caio Valente", 1, 0), ("Gustavo Nery", 1, 1), ("Marina Siqueira", 1, 1), ("Rafael Antunes", 1, 1)]


@pytest.mark.cobre("vw_projetos_e_horas")
def test_projetos_e_horas_sem_departamento(company):
    colunas = linhas(company, "SELECT column_name FROM information_schema.columns WHERE table_schema = "
                              "'company_views' AND table_name = 'vw_projetos_e_horas' ORDER BY ordinal_position")
    assert colunas == [("projeto",), ("empregado",), ("horas",)]
    assert linhas(company, "SELECT SUM(horas), COUNT(*) FROM company_views.vw_projetos_e_horas") == [
        (Decimal("264.5"), 10)]


@pytest.mark.cobre("vw_ficha_empregado")
def test_ficha_atualizavel_respeita_check_option(company):
    linhas(company, "UPDATE company_views.vw_ficha_empregado SET salary = 7000 WHERE ssn = '100000003'")
    assert linhas(company, "SELECT salary FROM company_views.employee WHERE ssn = '100000003'") == [(Decimal("7000.00"),)]
    recusa(company, "UPDATE company_views.vw_ficha_empregado SET dno = 1 WHERE ssn = '100000003'", 1369, "CHECK OPTION")
    assert linhas(company, "SELECT COUNT(*) FROM company_views.vw_ficha_empregado") == [(11,)]


def test_views_sao_definer_e_so_a_ficha_tem_check_option(company):
    assert linhas(company, "SELECT table_name, security_type, is_updatable, check_option FROM information_schema.views "
                           "WHERE table_schema = 'company_views' AND check_option <> 'NONE'") == [
        ("vw_ficha_empregado", "DEFINER", "YES", "CASCADED")]
    assert linhas(company, "SELECT DISTINCT security_type FROM information_schema.views "
                           "WHERE table_schema = 'company_views'") == [("DEFINER",)]

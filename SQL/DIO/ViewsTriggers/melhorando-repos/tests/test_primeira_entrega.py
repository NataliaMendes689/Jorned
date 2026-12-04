"""A primeira entrega (DesafioViewsTriggers/) carrega no MySQL e atende o que o desafio pede."""
from decimal import Decimal

import pymysql
import pytest

from conftest import PRIMEIRA_ENTREGA, conectar, linhas, recusa


def texto(nome):
    return (PRIMEIRA_ENTREGA / nome).read_text(encoding="utf-8")


def test_cinco_views_respondem(primeira):
    views = linhas(primeira, "SELECT table_name FROM information_schema.views WHERE table_schema = 'company' ORDER BY 1")
    assert len(views) == 5
    assert linhas(primeira, "SELECT projeto, qtd_empregados FROM company.vw_projetos_mais_empregados")[0] == (
        "Laboratório Vivo", 3)
    assert linhas(primeira, "SELECT empregado, eh_gerente FROM company.vw_empregados_dependentes_gerentes "
                            "ORDER BY 1") == [("Caio Valente", "Não"), ("Gustavo Nery", "Sim"),
                                              ("Marina Siqueira", "Sim"), ("Rafael Antunes", "Sim")]


@pytest.mark.parametrize("usuario, senha, permitido, proibido", [
    ("gerente", "Gerente#123", "vw_departamentos_gerentes", "works_on"),
    ("employee", "Employee#123", "vw_projetos_mais_empregados", "vw_departamentos_gerentes"),
])
def test_usuarios_da_primeira_entrega(primeira, usuario, senha, permitido, proibido):
    conexao = conectar(usuario, senha, "company")
    try:
        assert linhas(conexao, f"SELECT COUNT(*) FROM {permitido}")[0][0] > 0
        recusa(conexao, f"SELECT * FROM {proibido}", 1142)
    finally:
        conexao.close()


def test_employee_nao_ve_departamento_nem_gerente(primeira):
    conexao = conectar("employee", "Employee#123", "company")
    try:
        for tabela in ("department", "employee", "vw_projetos_departamentos_gerentes"):
            with pytest.raises(pymysql.MySQLError):
                linhas(conexao, f"SELECT * FROM {tabela}")
    finally:
        conexao.close()


def test_gatilhos_before_delete_e_before_update(primeira):
    gatilhos = linhas(primeira, "SELECT trigger_name, action_timing, event_manipulation FROM information_schema.triggers "
                                "WHERE trigger_schema = 'ecommerce' ORDER BY 1")
    assert ("trg_cliente_before_delete", "BEFORE", "DELETE") in gatilhos
    assert ("trg_colaborador_before_update", "BEFORE", "UPDATE") in gatilhos
    assert "DELIMITER $$" in texto("06_ecommerce_triggers.sql")


def test_exemplos_dispararam_os_gatilhos(primeira):
    assert linhas(primeira, "SELECT id_cliente, nome FROM ecommerce.cliente_excluido") == [(2, "Cliente Exemplo B")]
    assert linhas(primeira, "SELECT salario_base FROM ecommerce.colaborador WHERE nome = 'Colaborador Quatro'") == [
        (Decimal("2750.00"),)]
    assert linhas(primeira, "SELECT id_colaborador, salario_antigo, salario_novo FROM ecommerce.historico_salario "
                            "ORDER BY 1") == [(1, Decimal("2800.00"), Decimal("3080.00")),
                                              (4, Decimal("2500.00"), Decimal("2750.00"))]
    recusa(primeira, "UPDATE ecommerce.colaborador SET salario_base = 0 WHERE id_colaborador = 1", 1644, "maior que zero")

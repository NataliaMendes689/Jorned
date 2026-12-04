"""A primeira entrega (DesafioIndicesProcedures/) carrega no MySQL e atende o que o desafio pede."""
import re

import pytest

from conftest import PRIMEIRA_ENTREGA, linhas, plano


def texto(nome):
    return (PRIMEIRA_ENTREGA / nome).read_text(encoding="utf-8")


def test_as_tres_perguntas_respondem(primeira, consultas_primeira):
    linhas(primeira, "USE company")
    assert linhas(primeira, consultas_primeira["departamento_mais_pessoas"]) == [("Pesquisa", 5)]
    cidades = linhas(primeira, consultas_primeira["departamentos_por_cidade"])
    assert len(cidades) == 8 and cidades[0] == ("Campinas", "Inovação")
    relacao = linhas(primeira, consultas_primeira["empregados_por_departamento"])
    assert len(relacao) == 12 and relacao[0] == ("Administração", "Lívia Prates")


def test_cada_consulta_tem_a_pergunta():
    blocos = texto("04_company_consultas.sql").split("-- @name:")[1:]
    assert len(blocos) == 3 and all("-- Pergunta:" in bloco for bloco in blocos)


def test_indices_btree_criados_com_alter_table_e_create_index(primeira):
    sql = texto("03_company_indices.sql")
    assert re.search(r"^CREATE INDEX idx_employee_dno_nome", sql, re.M)
    assert re.search(r"^ALTER TABLE dept_locations ADD INDEX", sql, re.M)
    assert linhas(primeira, "SELECT DISTINCT index_name, index_type FROM information_schema.statistics "
                            "WHERE table_schema = 'company' AND index_name LIKE 'idx\\_%' ORDER BY 1") == [
        ("idx_dept_locations_cidade", "BTREE"), ("idx_employee_dno_nome", "BTREE")]
    linhas(primeira, "USE company")
    assert plano(primeira, "SELECT dno, COUNT(*) FROM employee GROUP BY dno")["employee"]["key"] == "idx_employee_dno_nome"


@pytest.mark.parametrize("arquivo, banco, estrutura", [
    ("05_universidade_procedure.sql", "universidade", r"CASE p_acao"),
    ("06_ecommerce_procedure.sql", "ecommerce", r"IF p_acao = 1 THEN"),
])
def test_procedures_selecionam_o_banco_e_usam_condicional(arquivo, banco, estrutura):
    sql = texto(arquivo)
    assert sql.index(f"USE {banco};") < sql.index("CREATE PROCEDURE")
    assert re.search(estrutura, sql)
    assert all(f"CALL sp_gerenciar_" in sql and re.search(rf"CALL sp_gerenciar_\w+\({acao},", sql) for acao in range(1, 5))


def test_chamadas_de_exemplo_manipularam_os_dados(primeira):
    assert linhas(primeira, "SELECT id_aluno, nome, id_curso FROM universidade.aluno ORDER BY 1") == [
        (1, "Aline Barros", 1), (2, "Bruno Teles", 1), (3, "Celina Rocha", 2), (5, "Elisa Fonseca", 1)]
    assert linhas(primeira, "SELECT id_produto, estoque FROM ecommerce.produto ORDER BY 1") == [
        (1, 120), (2, 12), (3, 40), (5, 25)]


@pytest.mark.parametrize("chamada", [
    "CALL universidade.sp_gerenciar_aluno(9, NULL, NULL, NULL, NULL)",
    "CALL ecommerce.sp_gerenciar_produto(0, NULL, NULL, NULL, NULL, NULL)",
])
def test_acao_invalida_devolve_mensagem(primeira, chamada):
    (mensagem,), = linhas(primeira, chamada)
    assert mensagem.startswith("Ação inválida")

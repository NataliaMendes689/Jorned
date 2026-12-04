"""Cada ramo dos gatilhos do e-commerce."""
from datetime import date, datetime, timedelta
from decimal import Decimal

import pytest

from conftest import linhas, recusa


@pytest.mark.cobre("trg_cliente_before_delete")
def test_exclusao_arquiva_cliente_com_data_e_usuario(ecommerce):
    antes = linhas(ecommerce, "SELECT NOW(6)")[0][0]
    linhas(ecommerce, "DELETE FROM ecommerce_gatilhos.cliente WHERE id_cliente = 2")
    (id_cliente, nome, email, cpf, excluido_em, por), = linhas(
        ecommerce, "SELECT id_cliente, nome, email, cpf, excluido_em, excluido_por FROM ecommerce_gatilhos.cliente_arquivo")
    assert (id_cliente, nome, email, cpf, por) == (2, "Cliente Exemplo B", "cliente.b@exemplo.com", "00000000002", "root@%")
    assert antes <= excluido_em < antes + timedelta(seconds=5)
    assert linhas(ecommerce, "SELECT id_cliente FROM ecommerce_gatilhos.cliente ORDER BY 1") == [(1,), (3,)]


def test_exclusao_em_massa_arquiva_cada_linha(ecommerce):
    linhas(ecommerce, "DELETE FROM ecommerce_gatilhos.cliente")
    assert linhas(ecommerce, "SELECT COUNT(*) FROM ecommerce_gatilhos.cliente_arquivo") == [(3,)]


@pytest.mark.cobre("trg_colaborador_before_insert")
def test_insercao_sem_salario_recebe_piso_e_admissao_hoje(ecommerce):
    linhas(ecommerce, "INSERT INTO ecommerce_gatilhos.colaborador (nome, cargo) VALUES ('Novo', 'Analista')")
    salario, admissao = linhas(ecommerce, "SELECT salario_base, admissao FROM ecommerce_gatilhos.colaborador "
                                          "WHERE nome = 'Novo'")[0]
    assert salario == Decimal("4500.00")
    assert admissao == linhas(ecommerce, "SELECT CURDATE()")[0][0]


def test_insercao_com_salario_e_admissao_mantem_valores(ecommerce):
    linhas(ecommerce, "INSERT INTO ecommerce_gatilhos.colaborador (nome, cargo, salario_base, admissao) "
                      "VALUES ('Outro', 'Atendente', 3000, '2024-03-01')")
    assert linhas(ecommerce, "SELECT salario_base, admissao FROM ecommerce_gatilhos.colaborador WHERE nome = 'Outro'") == [
        (Decimal("3000.00"), date(2024, 3, 1))]


@pytest.mark.parametrize("cargo, salario, mensagem", [
    ("Atendente", 2000, "abaixo do piso"),
    ("Gerente Geral", "NULL", "Cargo inexistente"),
])
def test_insercao_invalida_e_recusada(ecommerce, cargo, salario, mensagem):
    recusa(ecommerce, f"INSERT INTO ecommerce_gatilhos.colaborador (nome, cargo, salario_base) "
                      f"VALUES ('X', '{cargo}', {salario})", 1644, mensagem)
    assert linhas(ecommerce, "SELECT COUNT(*) FROM ecommerce_gatilhos.colaborador") == [(3,)]


@pytest.mark.cobre("trg_colaborador_before_update")
def test_reajuste_grava_historico(ecommerce):
    antes = linhas(ecommerce, "SELECT NOW(6)")[0][0]
    linhas(ecommerce, "UPDATE ecommerce_gatilhos.colaborador SET salario_base = salario_base * 1.10")
    historico = linhas(ecommerce, "SELECT id_colaborador, salario_antigo, salario_novo, alterado_em "
                                  "FROM ecommerce_gatilhos.salario_historico ORDER BY 1")
    assert [linha[:3] for linha in historico] == [
        (1, Decimal("2800.00"), Decimal("3080.00")), (2, Decimal("3100.00"), Decimal("3410.00")),
        (3, Decimal("5200.00"), Decimal("5720.00"))]
    assert all(isinstance(linha[3], datetime) and linha[3] >= antes for linha in historico)


def test_atualizacao_sem_mudar_salario_nao_grava_historico(ecommerce):
    linhas(ecommerce, "UPDATE ecommerce_gatilhos.colaborador SET nome = 'Colaborador 1' WHERE id_colaborador = 1")
    assert linhas(ecommerce, "SELECT COUNT(*) FROM ecommerce_gatilhos.salario_historico") == [(0,)]


@pytest.mark.parametrize("salario, mensagem", [
    (0, "maior que zero"), (-10, "maior que zero"), (2000, "Redução de salário-base não permitida")])
def test_salario_invalido_e_recusado(ecommerce, salario, mensagem):
    recusa(ecommerce, f"UPDATE ecommerce_gatilhos.colaborador SET salario_base = {salario} WHERE id_colaborador = 1",
           1644, mensagem)
    assert linhas(ecommerce, "SELECT salario_base FROM ecommerce_gatilhos.colaborador WHERE id_colaborador = 1") == [
        (Decimal("2800.00"),)]
    assert linhas(ecommerce, "SELECT COUNT(*) FROM ecommerce_gatilhos.salario_historico") == [(0,)]

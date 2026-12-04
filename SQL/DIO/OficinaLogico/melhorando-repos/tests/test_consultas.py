"""Cada consulta nomeada do 03_consultas.sql responde exatamente o esperado com os dados de exemplo."""
from datetime import date
from decimal import Decimal as D

import pytest

from conftest import linhas

ESPERADO = {
    "os_por_cliente": [
        (3, "Transportes Exemplo Ltda", 3, D("697.00")),
        (1, "Ana Lima", 2, D("593.00")),
        (2, "Bruno Reis", 1, D("330.00")),
        (4, "Carla Nunes", 1, D("0.00")),
        (5, "Padaria Horizonte Ltda", 1, D("0.00")),
        (6, "Diego Prado", 0, D("0.00")),
    ],
    "composicao_do_valor": [
        (1, D("340.00"), D("253.00"), D("593.00"), D("42.7")),
        (2, D("360.00"), D("520.00"), D("880.00"), D("59.1")),
        (3, D("120.00"), D("210.00"), D("330.00"), D("63.6")),
        (4, D("580.00"), D("890.00"), D("1470.00"), D("60.5")),
        (5, D("250.00"), D("253.00"), D("503.00"), D("50.3")),
        (6, D("180.00"), D("70.00"), D("250.00"), D("28.0")),
        (7, D("90.00"), D("0.00"), D("90.00"), D("0.0")),
        (8, D("340.00"), D("357.00"), D("697.00"), D("51.2")),
    ],
    "os_aguardando_cliente": [(2, "Transportes Exemplo Ltda", "XYZ9876", "Equipe Utilitários", D("880.00"))],
    "servicos_pendentes": [(4, "EM_EXECUCAO", "Diagnóstico elétrico"), (6, "AUTORIZADA", "Diagnóstico elétrico")],
    "equipes_e_mecanicos": [
        ("Equipe Elétrica", "Diego Ramos, Fábio Teixeira"),
        ("Equipe Leves", "Beatriz Alves, Carlos Souza, Elisa Moura"),
        ("Equipe Utilitários", "Carlos Souza, Diego Ramos"),
    ],
    "mecanicos_produtivos": [("Carlos Souza", 3, D("740.00")), ("Beatriz Alves", 2, D("210.00"))],
    "estoque_critico": [
        ("Kit de embreagem", 1, D("1")),
        ("Bateria 60Ah", 2, D("1")),
        ("Lâmpada de farol", 2, D("2")),
    ],
    "ranking_clientes": [
        (1, "Transportes Exemplo Ltda", D("697.00"), D("43.02")),
        (2, "Ana Lima", D("593.00"), D("36.60")),
        (3, "Bruno Reis", D("330.00"), D("20.37")),
    ],
    "faturamento_acumulado": [
        (1, date(2025, 3, 5), D("593.00"), D("593.00"), None),
        (3, date(2025, 3, 6), D("330.00"), D("923.00"), 1),
        (8, date(2025, 3, 15), D("697.00"), D("1620.00"), 9),
    ],
    "ultima_os_por_veiculo": [
        ("ABC1D23", 7, date(2025, 3, 12), "ABERTA"),
        ("BRA2E19", 3, date(2025, 3, 5), "CONCLUIDA"),
        ("JKL3456", 5, date(2025, 3, 8), "CANCELADA"),
        ("MNO7P89", 6, date(2025, 3, 10), "AUTORIZADA"),
        ("QWE4R56", 4, date(2025, 3, 6), "EM_EXECUCAO"),
        ("XYZ9876", 8, date(2025, 3, 12), "CONCLUIDA"),
    ],
    "participacao_servicos": [("Revisão periódica", D("500.00"), D("41.67")), ("Troca de embreagem", D("400.00"), D("33.33"))],
    "tempo_ate_autorizacao": [
        (1, "Equipe Leves", 15, D("13.0")),
        (3, "Equipe Leves", 11, D("13.0")),
        (4, "Equipe Utilitários", 17, D("13.5")),
        (6, "Equipe Elétrica", 9, D("9.0")),
        (8, "Equipe Utilitários", 10, D("13.5")),
    ],
}


def test_todas_as_consultas_tem_resposta_esperada(consultas):
    assert set(consultas) == set(ESPERADO)


@pytest.mark.parametrize("nome", sorted(ESPERADO))
def test_resposta_exata(db, consultas, nome):
    assert linhas(db, consultas[nome]) == ESPERADO[nome]


def test_views_batem_com_os_itens(db):
    assert linhas(db, "SELECT COUNT(*) FROM vw_os_resumo WHERE valor <> mao_obra + pecas") == [(0,)]
    assert linhas(db, "SELECT SUM(servicos_executados) FROM vw_produtividade_mecanico") == [(D("6"),)]


def plano(db, sql):
    linhas(db, "ANALYZE TABLE ordem_servico, peca")
    with db.cursor() as cursor:
        cursor.execute("EXPLAIN " + sql)
        colunas = [c[0] for c in cursor.description]
        return dict(zip(colunas, cursor.fetchone()))


@pytest.mark.parametrize("sql, indice, tipo", [
    ("SELECT numero, data_emissao FROM ordem_servico WHERE status = 'ABERTA' ORDER BY data_emissao",
     "ix_os_status_emissao", "ref"),
    ("SELECT numero FROM ordem_servico WHERE id_veiculo = 3 ORDER BY data_emissao DESC", "ix_os_veiculo_emissao", "ref"),
    ("SELECT codigo, estoque FROM peca WHERE estoque < 3 ORDER BY estoque", "ix_peca_estoque", "range"),
])
def test_consulta_usa_o_indice(db, sql, indice, tipo):
    resultado = plano(db, sql)
    assert (resultado["key"], resultado["type"]) == (indice, tipo)
    assert "filesort" not in (resultado["Extra"] or "")

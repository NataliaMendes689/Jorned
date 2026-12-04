"""A primeira entrega (DesafioOficinaLogico/) carrega no MySQL e responde às perguntas do desafio."""
import re
from decimal import Decimal as D

import pytest

from conftest import PRIMEIRA_ENTREGA, linhas, recusa

TEXTO = (PRIMEIRA_ENTREGA / "03_consultas.sql").read_text(encoding="utf-8")


def test_todas_as_consultas_rodam_e_devolvem_linhas(primeira, consultas_primeira):
    assert len(consultas_primeira) == 14
    for nome, sql in consultas_primeira.items():
        assert linhas(primeira, sql), nome


def test_cada_consulta_tem_a_pergunta_que_responde():
    blocos = TEXTO.split("-- @name:")[1:]
    assert len(blocos) == 14
    assert all("-- Pergunta:" in bloco for bloco in blocos)


@pytest.mark.parametrize("clausula", [
    r"^SELECT id_cliente, nome, tipo, documento\nFROM cliente;$",
    r"\bWHERE\b",
    r"\bAS (dias_de_prazo|total_calculado|ticket_medio)\b",
    r"\bORDER BY\b",
    r"\bHAVING\b",
    r"\bJOIN\b",
])
def test_clausulas_pedidas_no_enunciado_estao_presentes(clausula):
    assert re.search(clausula, TEXTO, re.MULTILINE)


def test_valor_registrado_bate_com_servicos_e_pecas(primeira, consultas_primeira):
    resposta = linhas(primeira, consultas_primeira["valor_derivado_da_os"])
    assert len(resposta) == 8
    assert {conferencia for *_, conferencia in resposta} == {"OK"}
    assert resposta[3] == (4, D("580.00"), D("890.00"), D("1470.00"), D("1470.00"), "OK")


def test_os_por_cliente(primeira, consultas_primeira):
    assert linhas(primeira, consultas_primeira["os_por_cliente"]) == [
        (3, "Transportes Exemplo Ltda", 2, 3), (1, "Ana Lima", 1, 2), (2, "Bruno Reis", 1, 1),
        (4, "Carla Nunes", 1, 1), (5, "Padaria Horizonte Ltda", 1, 1), (6, "Diego Prado", 1, 0),
    ]


def test_having_filtra_os_grupos(primeira, consultas_primeira):
    assert linhas(primeira, consultas_primeira["clientes_recorrentes"]) == [
        ("Ana Lima", 2), ("Transportes Exemplo Ltda", 3),
    ]
    assert linhas(primeira, consultas_primeira["faturamento_por_tipo"]) == [("REVISAO", 2, D("1290.00"), D("645.00"))]
    assert [nome for nome, *_ in linhas(primeira, consultas_primeira["mecanicos_que_mais_executaram"])] == [
        "Carlos Souza", "Beatriz Alves",
    ]


def test_ordem_e_filtros(primeira, consultas_primeira):
    assert [n for n, *_ in linhas(primeira, consultas_primeira["ordens_por_prazo"])] == [1, 3, 2, 5, 6, 4, 7, 8]
    assert linhas(primeira, consultas_primeira["pecas_para_repor"]) == [
        ("Kit de embreagem", 2), ("Bateria 60Ah", 3), ("Lâmpada de farol", 4),
    ]
    assert linhas(primeira, consultas_primeira["veiculos_sem_os"]) == [("DEF5678", "Hatch 1.0", "Diego Prado")]


def test_primeira_entrega_ja_tem_as_constraints_basicas(primeira):
    recusa(primeira, "INSERT INTO cliente (nome, tipo, documento) VALUES ('X', 'PJ', '52998224725')",
           "ck_cliente_documento")
    recusa(primeira, "UPDATE ordem_servico SET status = 'AUTORIZADA' WHERE numero = 2", "ck_os_autorizacao")
    recusa(primeira, "UPDATE peca SET estoque = -1 WHERE codigo = 1", "ck_peca_estoque")

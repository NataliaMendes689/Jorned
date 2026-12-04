"""A primeira entrega (DesafioEcommerceLogico/) carrega no MySQL e responde às perguntas do enunciado."""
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
    assert all("-- Pergunta:" in bloco for bloco in blocos)


@pytest.mark.parametrize("clausula", [
    r"^SELECT id_produto, nome, categoria, valor\nFROM produto;$",
    r"\bWHERE\b",
    r"\bAS (total|saldo|valor_itens)\b",
    r"\bORDER BY\b",
    r"\bHAVING\b",
    r"\bJOIN\b",
])
def test_clausulas_pedidas_no_enunciado_estao_presentes(clausula):
    assert re.search(clausula, TEXTO, re.MULTILINE)


def test_pedidos_por_cliente(primeira, consultas_primeira):
    assert linhas(primeira, consultas_primeira["pedidos_por_cliente"]) == [
        (1, "Ana Lima", "PF", 2), (2, "Bruno Reis", "PF", 2), (3, "Gráfica Exemplo Ltda", "PJ", 2),
        (4, "Carla Nunes", "PF", 1), (5, "Papelaria Horizonte Ltda", "PJ", 1), (6, "Diego Prado", "PF", 0),
    ]


def test_vendedor_que_tambem_e_fornecedor(primeira, consultas_primeira):
    assert linhas(primeira, consultas_primeira["vendedor_tambem_fornecedor"]) == [
        ("Ponto Fino Loja Virtual", "Têxtil Ponto Fino Ltda", "20203040000148"),
    ]


def test_produtos_fornecedores_e_estoques(primeira, consultas_primeira):
    resposta = linhas(primeira, consultas_primeira["produtos_fornecedores_estoques"])
    assert len(resposta) == 9
    assert ("Fone sem fio", "Distribuidora Aurora Ltda", "CD Campinas", 12) in resposta


def test_nomes_de_fornecedores_e_produtos(primeira, consultas_primeira):
    assert linhas(primeira, consultas_primeira["fornecedores_e_produtos"]) == [
        ("Distribuidora Aurora Ltda", "Carregador USB-C, Fone sem fio, Luminária de mesa"),
        ("Papéis Serra Azul S.A.", "Caderno espiral, Resma papel A4"),
        ("Têxtil Ponto Fino Ltda", "Camiseta algodão, Moletom com capuz"),
    ]


def test_total_derivado_e_saldo(primeira, consultas_primeira):
    resposta = linhas(primeira, consultas_primeira["total_dos_pedidos"])
    assert resposta[0] == (1, "PAGO", D("259.80"), D("30.00"), D("289.80"), D("289.80"), D("0.00"))
    assert resposta[-1] == (8, "EM_PROCESSAMENTO", D("179.70"), D("15.00"), D("194.70"), D("100.00"), D("94.70"))


def test_having_filtra_os_grupos(primeira, consultas_primeira):
    assert [c for c, *_ in linhas(primeira, consultas_primeira["faturamento_por_categoria"])] == ["Papelaria", "Vestuário"]
    assert [c for c, *_ in linhas(primeira, consultas_primeira["clientes_recorrentes"])] == [
        "Ana Lima", "Bruno Reis", "Gráfica Exemplo Ltda",
    ]


def test_primeira_entrega_ja_impede_pf_e_pj_juntos(primeira):
    recusa(primeira, "INSERT INTO cliente_pj (id_cliente, razao_social, cnpj) VALUES (1, 'Ana ME', '45099748000121')",
           "fk_cliente_pj_cliente")
    recusa(primeira, "UPDATE entrega SET status = 'ENVIADO' WHERE id_pedido = 2", "ck_entrega_rastreio")
    recusa(primeira, "UPDATE produto_estoque SET quantidade = -1 WHERE id_produto = 1", "ck_produto_estoque_quantidade")

"""Cada consulta nomeada do 03_consultas.sql responde exatamente o esperado com os dados de exemplo."""
from datetime import date
from decimal import Decimal as D

import pytest

from conftest import linhas

ESPERADO = {
    "pedidos_por_cliente": [
        (1, "Ana Lima", "PF", 2, 2),
        (2, "Bruno Reis", "PF", 2, 0),
        (3, "Gráfica Exemplo Ltda", "PJ", 2, 1),
        (4, "Carla Nunes", "PF", 1, 1),
        (5, "Papelaria Horizonte Ltda", "PJ", 1, 1),
        (6, "Diego Prado", "PF", 0, 0),
    ],
    "vendedor_tambem_fornecedor": [
        ("Ponto Fino Loja Virtual", "Têxtil Ponto Fino Ltda", "20203040000148"),
    ],
    "produtos_fornecedores_estoques": [
        ("Caderno espiral", "Papéis Serra Azul S.A.", D("120")),
        ("Camiseta algodão", "Têxtil Ponto Fino Ltda", D("80")),
        ("Caneca térmica", "(só vendedor terceiro)", D("15")),
        ("Carregador USB-C", "Distribuidora Aurora Ltda", D("45")),
        ("Fone sem fio", "Distribuidora Aurora Ltda", D("42")),
        ("Luminária de mesa", "Distribuidora Aurora Ltda", D("4")),
        ("Moletom com capuz", "Têxtil Ponto Fino Ltda", D("8")),
        ("Resma papel A4", "Papéis Serra Azul S.A.", D("460")),
    ],
    "fornecedores_e_produtos": [
        ("Distribuidora Aurora Ltda", "Carregador USB-C"),
        ("Distribuidora Aurora Ltda", "Fone sem fio"),
        ("Distribuidora Aurora Ltda", "Luminária de mesa"),
        ("Papéis Serra Azul S.A.", "Caderno espiral"),
        ("Papéis Serra Azul S.A.", "Resma papel A4"),
        ("Têxtil Ponto Fino Ltda", "Camiseta algodão"),
        ("Têxtil Ponto Fino Ltda", "Moletom com capuz"),
    ],
    "ranking_clientes": [
        (1, "Papelaria Horizonte Ltda", 1, D("1300.00"), D("43.68")),
        (2, "Gráfica Exemplo Ltda", 1, D("823.00"), D("27.65")),
        (3, "Ana Lima", 2, D("528.70"), D("17.76")),
        (4, "Carla Nunes", 1, D("324.80"), D("10.91")),
    ],
    "faturamento_acumulado": [
        (1, date(2025, 3, 2), D("289.80"), D("289.80"), None),
        (2, date(2025, 3, 3), D("823.00"), D("1112.80"), 1),
        (4, date(2025, 3, 8), D("238.90"), D("1351.70"), 5),
        (5, date(2025, 3, 10), D("324.80"), D("1676.50"), 2),
        (6, date(2025, 3, 12), D("1300.00"), D("2976.50"), 2),
    ],
    "participacao_categoria": [
        ("Papelaria", D("2123.00"), D("73.17")),
        ("Vestuário", D("359.70"), D("12.40")),
        ("Eletrônicos", D("289.80"), D("9.99")),
    ],
    "categorias_relevantes": [
        ("Papelaria", 70, D("2123.00")),
        ("Vestuário", 3, D("359.70")),
    ],
    "ultimo_pedido_por_cliente": [
        ("Ana Lima", 4, "PAGO", D("238.90")),
        ("Bruno Reis", 8, "EM_PROCESSAMENTO", D("194.70")),
        ("Carla Nunes", 5, "PAGO", D("324.80")),
        ("Gráfica Exemplo Ltda", 7, "CANCELADO", D("439.80")),
        ("Papelaria Horizonte Ltda", 6, "PAGO", D("1300.00")),
    ],
    "ticket_medio_por_tipo": [
        ("PJ", 2, D("1061.50"), D("1300.00")),
        ("PF", 3, D("284.50"), D("324.80")),
    ],
    "pedidos_com_saldo": [
        (3, "Bruno Reis", D("173.00"), D("0.00"), D("173.00")),
        (8, "Bruno Reis", D("194.70"), D("100.00"), D("94.70")),
    ],
    "entregas_em_andamento": [
        (2, "AGUARDANDO_ENVIO", "(aguardando postagem)", 1),
        (4, "EM_TRANSITO", "BR987654321SP", 3),
        (5, "ENVIADO", "BR555666777SP", 2),
    ],
    "clientes_com_varias_formas": [
        ("Ana Lima", 2, "CARTAO, PIX"),
        ("Gráfica Exemplo Ltda", 2, "CARTAO, BOLETO"),
    ],
    "estoque_para_repor": [
        ("Luminária de mesa", "Casa", D("4"), 1, 1),
        ("Moletom com capuz", "Vestuário", D("8"), 1, 1),
        ("Caneca térmica", "Casa", D("15"), 0, 1),
    ],
    "produtos_eletronicos_por_preco": [
        ("Fone sem fio", D("199.90"), D("179.91")),
        ("Carregador USB-C", D("89.90"), D("80.91")),
    ],
}


def test_todas_as_consultas_tem_resposta_esperada(consultas):
    assert set(consultas) == set(ESPERADO)


@pytest.mark.parametrize("nome", ESPERADO)
def test_resposta_da_consulta(db, consultas, nome):
    assert linhas(db, consultas[nome]) == ESPERADO[nome]


def test_respostas_acompanham_os_dados(db, consultas):
    """Um pedido pago a mais muda a contagem, o ranking e as entregas, sem editar as consultas."""
    linhas(db, "INSERT INTO pedido (id_pedido, id_cliente, frete, criado_em) VALUES (9, 6, 10, '2025-03-20 10:00')")
    linhas(db, "INSERT INTO produto_pedido (id_pedido, id_produto, quantidade) VALUES (9, 2, 1)")
    linhas(db, "INSERT INTO pagamento_pedido (id_pedido, id_forma_pagamento, valor) VALUES (9, 8, 99.90)")
    linhas(db, "UPDATE pedido SET status = 'PAGO' WHERE id_pedido = 9")
    linhas(db, "INSERT INTO entrega (id_pedido) VALUES (9)")
    assert (6, "Diego Prado", "PF", 1, 1) in linhas(db, consultas["pedidos_por_cliente"])
    assert linhas(db, consultas["ranking_clientes"])[-1] == (5, "Diego Prado", 1, D("99.90"), D("3.25"))
    assert linhas(db, consultas["entregas_em_andamento"])[-1] == (9, "AGUARDANDO_ENVIO", "(aguardando postagem)", 1)


def chaves_do_plano(db, sql):
    """Índices escolhidos pelo otimizador, com estatísticas atualizadas para o plano não depender do acaso."""
    linhas(db, "ANALYZE TABLE pedido, produto, entrega")
    with db.cursor() as cursor:
        cursor.execute("EXPLAIN " + sql)
        colunas = [c[0] for c in cursor.description]
        return {dict(zip(colunas, linha))["key"] for linha in cursor.fetchall()}


@pytest.mark.parametrize("nome,indice", [
    ("entregas_em_andamento", "ix_entrega_status"),
    ("faturamento_acumulado", "ix_pedido_status_data"),
    ("produtos_eletronicos_por_preco", "ix_produto_categoria_valor"),
])
def test_consulta_usa_o_indice(db, consultas, nome, indice):
    assert indice in chaves_do_plano(db, consultas[nome])


def test_historico_do_cliente_usa_indice_composto(db):
    sql = "SELECT id_pedido FROM pedido WHERE id_cliente = 1 ORDER BY criado_em DESC"
    assert chaves_do_plano(db, sql) == {"ix_pedido_cliente_data"}


def test_views_de_leitura(db):
    assert linhas(db, "SELECT nome, documento FROM vw_cliente WHERE id_cliente IN (1, 3) ORDER BY 1") == [
        ("Ana Lima", "52998224725"), ("Gráfica Exemplo Ltda", "11222333000181"),
    ]
    assert linhas(db, "SELECT COUNT(*), SUM(total), SUM(pago) FROM vw_pedido_resumo") == [
        (8, D("3784.00"), D("3076.50")),
    ]

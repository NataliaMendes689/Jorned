"""Regras do desafio verificadas contra o banco: cada violação precisa ser recusada pelo PostgreSQL."""
from decimal import Decimal

import psycopg
import pytest
from psycopg import errors


def transacao(db, *comandos):
    """Executa os comandos numa transação; restrições adiadas são conferidas no COMMIT."""
    with db.transaction():
        for comando in comandos:
            db.execute(comando)


def recusa(db, *comandos, erro=psycopg.errors.IntegrityError):
    with pytest.raises(erro):
        transacao(db, *comandos)


# Cliente PF ou PJ, nunca os dois

def test_cliente_pf_nao_pode_ter_dados_de_pj(db):
    recusa(db, "INSERT INTO cliente_pj (id_cliente, razao_social, cnpj) VALUES (1, 'X', '11222333000181')")


def test_tipo_do_cliente_nao_muda_com_especializacao_existente(db):
    recusa(db, "UPDATE cliente SET tipo = 'PJ' WHERE id_cliente = 1", erro=errors.ForeignKeyViolation)


def test_cliente_sem_especializacao_e_recusado_no_commit(db):
    recusa(db, "INSERT INTO cliente (tipo, email, endereco) VALUES ('PF', 'novo@exemplo.com', 'Rua A')")


def test_cliente_pj_completo_e_aceito(db):
    transacao(
        db,
        "INSERT INTO cliente (id_cliente, tipo, email, endereco) OVERRIDING SYSTEM VALUE "
        "VALUES (10, 'PJ', 'loja@exemplo.com', 'Rua B')",
        "INSERT INTO cliente_pj (id_cliente, razao_social, cnpj) VALUES (10, 'Loja', '45099748000121')",
    )
    assert db.execute("SELECT tipo FROM cliente WHERE id_cliente = 10").fetchone() == ("PJ",)


@pytest.mark.parametrize("documento,valido", [
    ("52998224725", True), ("52998224724", False), ("11111111111", False),
    ("11222333000181", True), ("11222333000180", False), ("123", False), ("abcdefghijk", False),
])
def test_digitos_verificadores(db, documento, valido):
    assert db.execute("SELECT documento_valido(%s)", [documento]).fetchone()[0] is valido


def test_cpf_invalido_e_recusado(db):
    recusa(
        db,
        "INSERT INTO cliente (id_cliente, tipo, email, endereco) OVERRIDING SYSTEM VALUE "
        "VALUES (11, 'PF', 'x@exemplo.com', 'Rua C')",
        "INSERT INTO cliente_pf (id_cliente, nome, cpf) VALUES (11, 'X', '52998224724')",
    )


# Mais de uma forma de pagamento

def test_cliente_tem_varias_formas_e_pedido_dividido(db, consultas):
    formas = db.execute("SELECT count(*) FROM forma_pagamento WHERE id_cliente = 1").fetchone()[0]
    assert formas == 2
    assert db.execute(consultas["pagamentos_divididos"]).fetchall() == [(1, 2, Decimal("289.80"))]


def test_pedido_nao_usa_forma_de_pagamento_de_outro_cliente(db):
    recusa(db, "INSERT INTO pagamento_pedido VALUES (3, 4, 2, 10.00)", erro=errors.ForeignKeyViolation)
    recusa(db, "INSERT INTO pagamento_pedido VALUES (3, 1, 2, 10.00)", erro=errors.ForeignKeyViolation)


def test_pedido_so_fica_pago_com_valor_exato(db, consultas):
    recusa(db, "UPDATE pedido SET status = 'PAGO' WHERE id_pedido = 3")
    recusa(
        db,
        "INSERT INTO pagamento_pedido VALUES (3, 3, 2, 100.00)",
        "UPDATE pedido SET status = 'PAGO' WHERE id_pedido = 3",
    )
    assert db.execute(consultas["pedidos_sem_pagamento_completo"]).fetchall() == [
        (3, Decimal("173.00"), Decimal("0"), Decimal("173.00"))
    ]
    transacao(
        db,
        "INSERT INTO pagamento_pedido VALUES (3, 3, 2, 173.00)",
        "UPDATE pedido SET status = 'PAGO' WHERE id_pedido = 3",
    )


def test_pedido_vazio_nao_fica_pago(db):
    recusa(db, "INSERT INTO pedido (id_cliente, status) VALUES (2, 'PAGO')")


def test_cartao_exige_final_e_pix_nao_aceita(db):
    recusa(db, "INSERT INTO forma_pagamento (id_cliente, tipo) VALUES (2, 'CARTAO')")
    recusa(db, "INSERT INTO forma_pagamento (id_cliente, tipo, final_cartao) VALUES (2, 'PIX', '1234')")


# Entrega com status e código de rastreio

def test_entrega_tem_historico_e_rastreio(db, consultas):
    assert db.execute(consultas["rastreio_de_entregas"]).fetchall() == [
        (1, "ENTREGUE", "BR123456789SP", 4),
        (2, "AGUARDANDO_ENVIO", None, 1),
    ]


def test_envio_exige_codigo_de_rastreio(db):
    recusa(db, "UPDATE entrega SET status = 'ENVIADO' WHERE id_pedido = 2")


@pytest.mark.parametrize("comando", [
    "UPDATE entrega SET status = 'ENTREGUE', codigo_rastreio = 'BR000000001SP' WHERE id_pedido = 2",
    "UPDATE entrega SET status = 'EM_TRANSITO' WHERE id_pedido = 1",
    "UPDATE entrega SET codigo_rastreio = 'BR999999999SP' WHERE id_pedido = 1",
])
def test_transicoes_e_rastreio_imutavel(db, comando):
    recusa(db, comando, erro=errors.CheckViolation)


def test_codigo_de_rastreio_tem_formato_e_e_unico(db):
    recusa(db, "UPDATE entrega SET status = 'ENVIADO', codigo_rastreio = 'abc' WHERE id_pedido = 2")
    recusa(
        db,
        "UPDATE entrega SET status = 'ENVIADO', codigo_rastreio = 'BR123456789SP' WHERE id_pedido = 2",
        erro=errors.UniqueViolation,
    )


def test_devolucao_depois_do_envio(db):
    transacao(db, "UPDATE entrega SET status = 'ENVIADO', codigo_rastreio = 'BR000000002SP' WHERE id_pedido = 2")
    transacao(db, "UPDATE entrega SET status = 'DEVOLVIDO' WHERE id_pedido = 2")
    eventos = db.execute(
        "SELECT ev.status::text FROM entrega_evento ev JOIN entrega en USING (id_entrega) "
        "WHERE en.id_pedido = 2 ORDER BY ev.id_evento").fetchall()
    assert [e[0] for e in eventos] == ["AGUARDANDO_ENVIO", "ENVIADO", "DEVOLVIDO"]


# Modelo base

def test_consultas_do_modelo_base(db, consultas):
    assert db.execute(consultas["pedidos_por_cliente"]).fetchall() == [
        (1, "Ana Lima", "PF", 1), (2, "Bruno Reis", "PF", 1), (3, "Gráfica Exemplo Ltda", "PJ", 1)
    ]
    assert db.execute(consultas["vendedores_que_tambem_fornecem"]).fetchall() == []
    assert db.execute(consultas["produto_fornecedor_estoque"]).fetchall() == [
        ("Caneca térmica", "Distribuidora Aurora", "Campinas", 15),
        ("Fone sem fio", "Distribuidora Aurora", "Sorocaba", 30),
    ]


def test_estoque_nao_fica_negativo(db):
    recusa(db, "UPDATE produto_estoque SET quantidade = -1 WHERE id_produto = 1", erro=errors.CheckViolation)

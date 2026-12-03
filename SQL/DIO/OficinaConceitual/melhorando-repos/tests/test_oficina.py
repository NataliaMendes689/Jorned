"""Regras da narrativa verificadas contra o banco: cada violação precisa ser recusada pelo PostgreSQL."""
from decimal import Decimal

import psycopg
import pytest
from psycopg import errors


def transacao(db, *comandos):
    with db.transaction():
        for comando in comandos:
            db.execute(comando)


def recusa(db, *comandos, erro=psycopg.errors.IntegrityError):
    with pytest.raises(erro):
        transacao(db, *comandos)


def nova_os(db, equipe=1):
    return db.execute(
        "INSERT INTO ordem_servico (id_veiculo, id_equipe, tipo, data_conclusao) "
        "VALUES (1, %s, 'CONSERTO', current_date + 1) RETURNING numero", [equipe]).fetchone()[0]


def test_valor_da_os_soma_mao_de_obra_da_tabela_e_pecas(db, consultas):
    assert db.execute(consultas["valor_das_os"]).fetchall() == [
        (1, "ABC1D23", "CONCLUIDA", Decimal("833.00"), Decimal("370.00"), Decimal("463.00")),
        (2, "XYZ9876", "AGUARDANDO_AUTORIZACAO", Decimal("360.00"), Decimal("360.00"), Decimal("0")),
    ]


def test_preco_do_item_vem_da_tabela_mesmo_se_informado(db):
    numero = nova_os(db)
    db.execute("INSERT INTO os_servico (numero_os, codigo_servico, quantidade, valor_unitario) "
               "VALUES (%s, 2, 1, 1.00)", [numero])
    assert db.execute("SELECT valor FROM ordem_servico WHERE numero = %s", [numero]).fetchone() == (Decimal("120.00"),)
    db.execute("DELETE FROM os_servico WHERE numero_os = %s", [numero])
    assert db.execute("SELECT valor FROM ordem_servico WHERE numero = %s", [numero]).fetchone() == (Decimal("0.00"),)


def test_reajuste_da_tabela_nao_muda_os_emitida(db):
    db.execute("UPDATE servico_referencia SET valor_mao_obra = 999 WHERE codigo = 1")
    assert db.execute("SELECT valor FROM ordem_servico WHERE numero = 1").fetchone() == (Decimal("833.00"),)


def test_itens_congelam_depois_da_avaliacao(db):
    recusa(db, "INSERT INTO os_peca (numero_os, codigo_peca, quantidade) VALUES (2, 1, 1)")
    recusa(db, "UPDATE os_servico SET quantidade = 5 WHERE numero_os = 2")
    recusa(db, "DELETE FROM os_servico WHERE numero_os = 2")


def test_os_sem_servico_nao_vai_ao_cliente(db):
    numero = nova_os(db)
    recusa(db, f"UPDATE ordem_servico SET status = 'AGUARDANDO_AUTORIZACAO' WHERE numero = {numero}")


def test_execucao_so_depois_da_autorizacao(db):
    recusa(db, "UPDATE os_servico SET executado_por = 3, executado_em = now() WHERE numero_os = 2")
    transacao(db, "UPDATE ordem_servico SET status = 'AUTORIZADA' WHERE numero = 2")
    assert db.execute("SELECT autorizada_em IS NOT NULL FROM ordem_servico WHERE numero = 2").fetchone() == (True,)
    recusa(db, "UPDATE os_servico SET executado_por = 3, executado_em = now() WHERE numero_os = 2")
    transacao(db, "UPDATE ordem_servico SET status = 'EM_EXECUCAO' WHERE numero = 2",
              "UPDATE os_servico SET executado_por = 3, executado_em = now() WHERE numero_os = 2",
              "UPDATE ordem_servico SET status = 'CONCLUIDA' WHERE numero = 2")


def test_so_mecanico_da_equipe_da_os_executa(db):
    transacao(db, "UPDATE ordem_servico SET status = 'AUTORIZADA' WHERE numero = 2",
              "UPDATE ordem_servico SET status = 'EM_EXECUCAO' WHERE numero = 2")
    recusa(db, "UPDATE os_servico SET executado_por = 2, executado_em = now() WHERE numero_os = 2",
           erro=errors.ForeignKeyViolation)


def test_conclusao_exige_todos_os_servicos_executados(db):
    transacao(db, "UPDATE ordem_servico SET status = 'AUTORIZADA' WHERE numero = 2",
              "UPDATE ordem_servico SET status = 'EM_EXECUCAO' WHERE numero = 2")
    recusa(db, "UPDATE ordem_servico SET status = 'CONCLUIDA' WHERE numero = 2")


@pytest.mark.parametrize("de,para", [
    (1, "ABERTA"), (2, "EM_EXECUCAO"), (2, "CONCLUIDA"), (1, "CANCELADA"),
])
def test_transicoes_invalidas(db, de, para):
    recusa(db, f"UPDATE ordem_servico SET status = '{para}' WHERE numero = {de}")


def test_cliente_pode_recusar_o_orcamento(db, consultas):
    assert db.execute(consultas["os_aguardando_cliente"]).fetchall() == [
        (2, "Transportes Exemplo", "(15) 3333-0002", Decimal("360.00"))
    ]
    transacao(db, "UPDATE ordem_servico SET status = 'CANCELADA' WHERE numero = 2")
    assert db.execute(consultas["os_aguardando_cliente"]).fetchall() == []


def test_autorizacao_nao_pode_ser_forjada(db):
    recusa(db, "UPDATE ordem_servico SET autorizada_em = now() WHERE numero = 2", erro=errors.CheckViolation)


@pytest.mark.parametrize("comando", [
    "INSERT INTO veiculo (id_cliente, placa, marca, modelo) VALUES (1, 'AB12345', 'X', 'Y')",
    "INSERT INTO veiculo (id_cliente, placa, marca, modelo, ano) VALUES (1, 'DEF5G67', 'X', 'Y', 1900)",
    "INSERT INTO cliente (nome, documento) VALUES ('X', '123')",
    "INSERT INTO ordem_servico (id_veiculo, id_equipe, tipo, data_emissao, data_conclusao) "
    "VALUES (1, 1, 'CONSERTO', current_date, current_date - 1)",
    "INSERT INTO ordem_servico (id_veiculo, id_equipe, tipo, data_conclusao) VALUES (1, 1, 'LAVAGEM', current_date)",
])
def test_dados_invalidos(db, comando):
    recusa(db, comando, erro=errors.CheckViolation)


def test_placa_mercosul_e_antiga_sao_aceitas(db):
    transacao(db, "INSERT INTO veiculo (id_cliente, placa, marca, modelo) VALUES (1, 'DEF5G67', 'X', 'Y')",
              "INSERT INTO veiculo (id_cliente, placa, marca, modelo) VALUES (1, 'GHI1234', 'X', 'Y')")


def test_servicos_por_mecanico(db, consultas):
    assert db.execute(consultas["servicos_por_mecanico"]).fetchall() == [
        ("Beatriz Alves", 1), ("Carlos Souza", 1), ("Diego Ramos", 0)
    ]

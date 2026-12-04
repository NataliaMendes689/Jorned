"""Parte 2: cada ramo das procedures transacionais, dos gatilhos e dos eventos."""
from decimal import Decimal

import pytest

from conftest import estado, linhas, recusa


def pedido(conexao, cliente, produto, qtd):
    linhas(conexao, "CALL sp_registrar_pedido(%s, %s, %s, @pedido)", cliente, produto, qtd)
    return linhas(conexao, "SELECT @pedido")[0][0]


def lote(conexao, cliente, itens):
    linhas(conexao, "CALL sp_registrar_lote(%s, %s, @p, @a, @r)", cliente, itens)
    return linhas(conexao, "SELECT @p, @a, @r")[0]


@pytest.mark.cobre("sp_registrar_pedido", "sp_baixar_item", "trg_produto_after_update")
def test_pedido_confirmado_baixa_estoque_e_registra_movimento(loja):
    numero = pedido(loja, 1, 1, 3)
    assert linhas(loja, "SELECT id_cliente, status, total FROM pedido WHERE id_pedido = %s", numero) == [
        (1, "pago", Decimal("149.70"))]
    assert linhas(loja, "SELECT id_produto, anterior, atual FROM movimento_estoque") == [(1, 10, 7)]


@pytest.mark.parametrize(("cliente", "produto", "qtd", "codigo", "mensagem"), [
    (1, 3, 2, 1644, "Estoque insuficiente"),
    (1, 99, 1, 1644, "Produto inexistente"),
    (99, 1, 1, 1452, "fk_pedido_cliente"),
    (1, 1, -2, 3819, "ck_item_quantidade"),
])
def test_qualquer_falha_desfaz_o_pedido_inteiro(loja, cliente, produto, qtd, codigo, mensagem):
    antes = estado(loja)
    recusa(loja, "CALL sp_registrar_pedido(%s, %s, %s, @pedido)", codigo, mensagem, cliente, produto, qtd)
    assert estado(loja) == antes
    assert linhas(loja, "SELECT @pedido") == [(None,)]


def test_falha_depois_da_baixa_desfaz_a_baixa(loja):
    """Quantidade negativa passa pela baixa (o estoque subiria) e só falha no INSERT do item."""
    recusa(loja, "CALL sp_registrar_pedido(1, 1, -2, @pedido)", 3819)
    assert linhas(loja, "SELECT estoque FROM produto WHERE id_produto = 1") == [(10,)]
    assert linhas(loja, "SELECT COUNT(*) FROM movimento_estoque") == [(0,)]


def test_atualizacao_sem_mudar_estoque_nao_gera_movimento(loja):
    linhas(loja, "UPDATE produto SET preco = 59.90 WHERE id_produto = 1")
    assert linhas(loja, "SELECT COUNT(*) FROM movimento_estoque") == [(0,)]


@pytest.mark.cobre("sp_registrar_lote")
def test_lote_desfaz_so_os_itens_com_erro(loja):
    numero, aceitos, recusados = lote(loja, 2, '[{"produto": 3, "qtd": 5}, {"produto": 1, "qtd": 2},'
                                              ' {"produto": 2, "qtd": -1}, {"produto": 99, "qtd": 1}]')
    assert (aceitos, recusados) == (1, 3)
    assert linhas(loja, "SELECT id_produto, quantidade FROM item_pedido WHERE id_pedido = %s", numero) == [(1, 2)]
    assert linhas(loja, "SELECT total FROM pedido WHERE id_pedido = %s", numero) == [(Decimal("99.80"),)]
    assert linhas(loja, "SELECT estoque FROM produto ORDER BY id_produto") == [(8,), (5,), (1,)]
    assert linhas(loja, "SELECT id_produto, anterior, atual FROM movimento_estoque") == [(1, 10, 8)]


def test_lote_sem_item_aceito_faz_rollback_total(loja):
    antes = estado(loja)
    assert lote(loja, 2, '[{"produto": 3, "qtd": 9}, {"produto": 1, "qtd": 0}]') == (None, 0, 2)
    assert lote(loja, 2, "[]") == (None, 0, 0)
    assert estado(loja) == antes


def test_lote_com_erro_fora_dos_itens_desfaz_tudo(loja):
    antes = estado(loja)
    recusa(loja, "CALL sp_registrar_lote(99, '[{\"produto\": 1, \"qtd\": 1}]', @p, @a, @r)", 1452)
    recusa(loja, "CALL sp_registrar_lote(1, 'nao e json', @p, @a, @r)", 3140)
    assert estado(loja) == antes


@pytest.mark.cobre("sp_expirar_pedidos", "ev_expirar_pedidos")
def test_expiracao_devolve_estoque_so_dos_pedidos_antigos(loja):
    for dias, produto in ((3, 1), (0, 2)):
        linhas(loja, "INSERT INTO pedido (id_cliente, criado_em) VALUES (1, NOW() - INTERVAL %s DAY)", dias)
        linhas(loja, "INSERT INTO item_pedido SELECT LAST_INSERT_ID(), %s, 2, 10", produto)
        linhas(loja, "UPDATE produto SET estoque = estoque - 2 WHERE id_produto = %s", produto)
    linhas(loja, "CALL sp_expirar_pedidos(@n)")
    assert linhas(loja, "SELECT @n") == [(1,)]
    assert linhas(loja, "SELECT status FROM pedido ORDER BY id_pedido") == [("expirado",), ("aberto",)]
    assert linhas(loja, "SELECT estoque FROM produto ORDER BY id_produto") == [(10,), (3,), (1,)]
    assert linhas(loja, "SELECT status, interval_value, interval_field, event_definition FROM information_schema.events "
                        "WHERE event_schema = 'loja_tx'") == [
        ("ENABLED", "1", "HOUR", "CALL sp_expirar_pedidos(@expirados)")]


def test_expiracao_que_falha_nao_muda_nada(loja):
    linhas(loja, "INSERT INTO pedido (id_cliente, criado_em) VALUES (1, NOW() - INTERVAL 3 DAY)")
    linhas(loja, "INSERT INTO item_pedido SELECT LAST_INSERT_ID(), 1, 2, 10")
    linhas(loja, "UPDATE produto SET estoque = 2147483646 WHERE id_produto = 1")
    antes = estado(loja)
    recusa(loja, "CALL sp_expirar_pedidos(@n)", 1264)
    assert estado(loja) == antes


@pytest.mark.cobre("sp_transferir_pontos", "trg_movimento_after_insert")
def test_transferencia_move_pontos_entre_contas(loja):
    linhas(loja, "CALL fidelidade_tx.sp_transferir_pontos(1, 2, 50, '2030-04-01 09:00:00')")
    assert linhas(loja, "SELECT pontos FROM fidelidade_tx.conta ORDER BY id_conta") == [(70,), (130,)]


@pytest.mark.parametrize(("origem", "destino", "pontos", "codigo", "mensagem"), [
    (2, 1, 81, 3819, "ck_conta_pontos"),
    (1, 9, 10, 1644, "Conta inexistente"),
    (1, 1, 10, 1644, "Transferência inválida"),
    (1, 2, 0, 1644, "Transferência inválida"),
])
def test_transferencia_recusada_nao_deixa_credito_sem_debito(loja, origem, destino, pontos, codigo, mensagem):
    antes = estado(loja, "fidelidade_tx")
    recusa(loja, "CALL fidelidade_tx.sp_transferir_pontos(%s, %s, %s, NOW())", codigo, mensagem,
           origem, destino, pontos)
    assert estado(loja, "fidelidade_tx") == antes


@pytest.mark.cobre("ev_limpar_movimentos")
def test_evento_de_limpeza_mensal(loja):
    assert linhas(loja, "SELECT status, interval_value, interval_field, event_definition FROM information_schema.events "
                        "WHERE event_schema = 'fidelidade_tx'") == [
        ("ENABLED", "1", "MONTH", "DELETE FROM movimento WHERE criado_em < NOW() - INTERVAL 1 YEAR")]

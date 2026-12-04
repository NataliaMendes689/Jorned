"""Parte 1: transações escritas à mão, sem procedure."""
from decimal import Decimal

from conftest import SQL, conectar, linhas
from sqlscript import executar


def test_script_confirma_o_pedido_e_descarta_a_desistencia(loja):
    executar(loja, SQL / "03_transacao_manual.sql")
    assert linhas(loja, "SELECT id_cliente, status, total FROM pedido") == [(1, "pago", Decimal("99.80"))]
    assert linhas(loja, "SELECT estoque FROM produto ORDER BY id_produto") == [(8,), (5,), (1,)]
    assert linhas(loja, "SELECT @@autocommit") == [(1,)]


def test_mudanca_sem_commit_e_invisivel_e_some_ao_fechar(loja):
    sessao = conectar("loja_tx", autocommit=False)
    linhas(sessao, "UPDATE produto SET estoque = 0 WHERE id_produto = 1")
    assert linhas(sessao, "SELECT estoque FROM produto WHERE id_produto = 1") == [(0,)]
    assert linhas(loja, "SELECT estoque FROM produto WHERE id_produto = 1") == [(10,)]
    sessao.close()
    assert linhas(loja, "SELECT estoque FROM produto WHERE id_produto = 1") == [(10,)]


def test_rollback_desfaz_tambem_o_que_o_gatilho_gravou(loja, outra):
    sessao = outra()
    linhas(sessao, "UPDATE produto SET estoque = estoque - 1 WHERE id_produto = 2")
    assert linhas(sessao, "SELECT anterior, atual FROM movimento_estoque") == [(5, 4)]
    sessao.rollback()
    assert linhas(loja, "SELECT COUNT(*) FROM movimento_estoque") == [(0,)]

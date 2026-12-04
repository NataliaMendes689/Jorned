"""Isolamento entre sessões: venda além do estoque, atualização perdida e deadlock."""
import threading
import time

import pymysql
import pytest

from conftest import linhas


def em_paralelo(funcao):
    """Roda a função numa thread e devolve o resultado ou a exceção que ela levantou."""
    saida = {}

    def alvo():
        try:
            saida["valor"] = funcao()
        except pymysql.MySQLError as erro:
            saida["erro"] = erro

    thread = threading.Thread(target=alvo)
    thread.start()
    return thread, saida


def esperando_bloqueio(conexao, minimo=1):
    """Espera até alguma sessão estar parada aguardando um lock de linha."""
    for _ in range(100):
        if linhas(conexao, "SELECT COUNT(*) FROM performance_schema.data_lock_waits")[0][0] >= minimo:
            return
        time.sleep(0.05)
    raise AssertionError("nenhuma sessão ficou aguardando lock")


def test_for_update_impede_vender_a_ultima_unidade_duas_vezes(loja, outra):
    """A sessão A segura a linha; o pedido de B espera, relê o estoque já zerado e é recusado."""
    a, b = outra(), outra()
    linhas(a, "SELECT estoque FROM produto WHERE id_produto = 3 FOR UPDATE")
    thread, saida = em_paralelo(lambda: linhas(b, "CALL sp_registrar_pedido(2, 3, 1, @p)"))
    esperando_bloqueio(loja)
    linhas(a, "UPDATE produto SET estoque = estoque - 1 WHERE id_produto = 3")
    a.commit()
    thread.join()
    assert saida["erro"].args == (1644, "Estoque insuficiente")
    assert linhas(loja, "SELECT estoque FROM produto WHERE id_produto = 3") == [(0,)]
    assert linhas(loja, "SELECT COUNT(*) FROM pedido") == [(0,)]


def test_sem_bloqueio_a_leitura_antiga_causa_atualizacao_perdida(loja, outra):
    """Contraexemplo: as duas sessões leem 1 unidade, as duas gravam 0 e duas vendas somem num único estoque."""
    a, b = outra(), outra()
    lido_a = linhas(a, "SELECT estoque FROM produto WHERE id_produto = 3")[0][0]
    lido_b = linhas(b, "SELECT estoque FROM produto WHERE id_produto = 3")[0][0]
    linhas(a, "UPDATE produto SET estoque = %s WHERE id_produto = 3", lido_a - 1)
    a.commit()
    linhas(b, "UPDATE produto SET estoque = %s WHERE id_produto = 3", lido_b - 1)
    b.commit()
    assert (lido_a, lido_b) == (1, 1)
    assert linhas(loja, "SELECT estoque FROM produto WHERE id_produto = 3") == [(0,)]
    assert linhas(loja, "SELECT anterior, atual FROM movimento_estoque") == [(1, 0)]


def test_ordem_oposta_de_bloqueio_gera_deadlock_e_a_vitima_volta_inteira(loja, outra):
    """A trava 1 e pede 2; B trava 2 e pede 1. O InnoDB desfaz uma delas (1213) e a outra termina."""
    a, b = outra(), outra()
    linhas(a, "UPDATE produto SET estoque = estoque - 1 WHERE id_produto = 1")
    linhas(b, "UPDATE produto SET estoque = estoque - 1 WHERE id_produto = 2")
    thread, saida_a = em_paralelo(lambda: linhas(a, "UPDATE produto SET estoque = estoque - 1 WHERE id_produto = 2"))
    esperando_bloqueio(loja)
    thread_b, saida_b = em_paralelo(lambda: linhas(b, "UPDATE produto SET estoque = estoque - 1 WHERE id_produto = 1"))
    thread_b.join()
    thread.join()
    a.commit()
    b.commit()
    assert [saida["erro"].args[0] for saida in (saida_a, saida_b) if "erro" in saida] == [1213]
    assert linhas(loja, "SELECT estoque FROM produto ORDER BY id_produto") == [(9,), (4,), (1,)]


def test_transferencias_opostas_em_paralelo_nao_travam_e_conservam_pontos(loja, outra):
    """sp_transferir_pontos bloqueia as contas em ordem de id, então 1→2 e 2→1 ao mesmo tempo só se esperam."""
    sessoes = [outra("fidelidade_tx"), outra("fidelidade_tx")]
    for sessao in sessoes:
        sessao.autocommit(True)

    def transferir(sessao, origem, destino):
        return lambda: [linhas(sessao, "CALL sp_transferir_pontos(%s, %s, 1, NOW())", origem, destino)
                        for _ in range(30)]

    execucoes = [em_paralelo(transferir(sessoes[0], 1, 2)), em_paralelo(transferir(sessoes[1], 2, 1))]
    for thread, _ in execucoes:
        thread.join()
    assert [saida for _, saida in execucoes if "erro" in saida] == []
    assert linhas(loja, "SELECT pontos FROM fidelidade_tx.conta ORDER BY id_conta") == [(120,), (80,)]
    assert linhas(loja, "SELECT COUNT(*) FROM fidelidade_tx.movimento") == [(122,)]


def test_espera_sem_bloqueio_falha_com_mensagem(loja):
    with pytest.raises(AssertionError, match="nenhuma sessão"):
        esperando_bloqueio(loja, minimo=99)

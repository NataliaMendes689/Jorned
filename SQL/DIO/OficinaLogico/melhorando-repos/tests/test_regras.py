"""Regras da narrativa impostas pelo MySQL: cada teste tenta violar uma regra e confere qual delas recusou.

O marcador `regra` lista as constraints e triggers exercitadas; test_catalogo.py exige que todas estejam cobertas.
"""
from datetime import datetime
from decimal import Decimal as D

import pytest

from conftest import linhas, recusa

regra = pytest.mark.regra


def um(db, sql, *parametros):
    return linhas(db, sql, *parametros)[0]


def valor(db, numero):
    return um(db, "SELECT valor FROM ordem_servico WHERE numero = %s", numero)[0]


def estoque(db, codigo):
    return um(db, "SELECT estoque FROM peca WHERE codigo = %s", codigo)[0]


def status(db, numero, novo):
    linhas(db, "UPDATE ordem_servico SET status = %s WHERE numero = %s", novo, numero)


def nova_os(db, equipe=1):
    """OS 9 do Hatch da Ana, ABERTA, com um alinhamento no orçamento."""
    linhas(db, "INSERT INTO ordem_servico (numero, id_veiculo, id_equipe, tipo, data_emissao, data_conclusao) "
               "VALUES (9, 1, %s, 'CONSERTO', '2025-03-20', '2025-03-21')", equipe)
    linhas(db, "INSERT INTO os_servico (numero_os, codigo_servico) VALUES (9, 4)")


# Cadastro.

@regra("ck_cliente_documento")
def test_documento_combina_com_o_tipo_e_so_tem_digitos(db):
    recusa(db, "INSERT INTO cliente (nome, tipo, documento) VALUES ('X', 'PF', '11222333000181')", "ck_cliente_documento")
    recusa(db, "INSERT INTO cliente (nome, tipo, documento) VALUES ('X', 'PJ', '529982247')", "ck_cliente_documento")
    recusa(db, "INSERT INTO cliente (nome, tipo, documento) VALUES ('X', 'PF', '529.982.247')", "ck_cliente_documento")


@regra("ck_veiculo_placa", "ck_veiculo_ano")
def test_placa_no_padrao_e_ano_plausivel(db):
    for placa in ("abc1d23", "AB12345", "ABC-123"):
        recusa(db, "INSERT INTO veiculo (id_cliente, placa, marca, modelo) VALUES (1, %s, 'Brisa', 'X')",
               "ck_veiculo_placa", placa)
    linhas(db, "INSERT INTO veiculo (id_cliente, placa, marca, modelo) VALUES (6, 'GHI1234', 'Brisa', 'X')")
    recusa(db, "UPDATE veiculo SET ano = 1900 WHERE id_veiculo = 1", "ck_veiculo_ano")


@regra("ck_servico_valor", "ck_peca_valor", "ck_peca_estoque")
def test_precos_positivos_e_estoque_nao_negativo(db):
    recusa(db, "UPDATE servico_referencia SET valor_mao_obra = 0 WHERE codigo = 1", "ck_servico_valor")
    recusa(db, "UPDATE peca SET valor = -1 WHERE codigo = 1", "ck_peca_valor")
    recusa(db, "UPDATE peca SET estoque = -1 WHERE codigo = 1", "ck_peca_estoque")


# Abertura da OS.

@regra("trg_os_bi")
def test_os_nasce_aberta_sem_autorizacao_e_sem_valor(db):
    recusa(db, "INSERT INTO ordem_servico (id_veiculo, id_equipe, tipo, data_emissao, data_conclusao, status) "
               "VALUES (1, 1, 'REVISAO', '2025-03-20', '2025-03-21', 'CONCLUIDA')", "trg_os_bi")
    recusa(db, "INSERT INTO ordem_servico (id_veiculo, id_equipe, tipo, data_emissao, data_conclusao, autorizada_em) "
               "VALUES (1, 1, 'REVISAO', '2025-03-20', '2025-03-21', NOW())", "trg_os_bi")
    linhas(db, "INSERT INTO ordem_servico (numero, id_veiculo, id_equipe, tipo, data_emissao, data_conclusao, valor) "
               "VALUES (9, 1, 1, 'REVISAO', '2025-03-20', '2025-03-21', 999)")
    assert valor(db, 9) == D("0.00")


@regra("ck_os_prazo")
def test_entrega_nao_antes_da_emissao(db):
    recusa(db, "INSERT INTO ordem_servico (id_veiculo, id_equipe, tipo, data_emissao, data_conclusao) "
               "VALUES (1, 1, 'REVISAO', '2025-03-20', '2025-03-19')", "ck_os_prazo")


# Valor derivado de serviços + peças.

@regra("trg_os_bu", "trg_os_servico_ai", "trg_os_servico_au", "trg_os_servico_ad",
       "trg_os_peca_ai", "trg_os_peca_au", "trg_os_peca_ad")
def test_valor_acompanha_cada_item_e_ignora_digitacao(db):
    nova_os(db)
    assert valor(db, 9) == D("90.00")
    linhas(db, "UPDATE os_servico SET quantidade = 2 WHERE numero_os = 9")
    assert valor(db, 9) == D("180.00")
    linhas(db, "INSERT INTO os_peca (numero_os, codigo_peca, quantidade) VALUES (9, 3, 1)")
    assert valor(db, 9) == D("390.00")
    linhas(db, "UPDATE os_peca SET quantidade = 2 WHERE numero_os = 9")
    assert valor(db, 9) == D("600.00")
    linhas(db, "DELETE FROM os_peca WHERE numero_os = 9")
    linhas(db, "DELETE FROM os_servico WHERE numero_os = 9")
    assert valor(db, 9) == D("0.00")
    linhas(db, "UPDATE ordem_servico SET valor = 1 WHERE numero = 1")
    assert valor(db, 1) == D("593.00")


@regra("trg_os_servico_bi", "trg_os_peca_bi")
def test_item_copia_o_preco_de_referencia(db):
    nova_os(db)
    linhas(db, "INSERT INTO os_peca (numero_os, codigo_peca, valor_unitario) VALUES (9, 1, 0.01)")
    linhas(db, "UPDATE servico_referencia SET valor_mao_obra = 95 WHERE codigo = 4")
    assert linhas(db, "SELECT valor_unitario FROM os_servico WHERE numero_os = 9") == [(D("90.00"),)]
    assert linhas(db, "SELECT valor_unitario FROM os_peca WHERE numero_os = 9") == [(D("45.00"),)]
    assert linhas(db, "SELECT valor_unitario FROM os_servico WHERE numero_os = 7") == [(D("90.00"),)]


@regra("trg_os_servico_bu")
def test_reajuste_so_entra_quando_o_orcamento_muda(db):
    nova_os(db)
    linhas(db, "UPDATE servico_referencia SET valor_mao_obra = 95 WHERE codigo = 4")
    linhas(db, "UPDATE os_servico SET valor_unitario = 1 WHERE numero_os = 9")
    assert valor(db, 9) == D("90.00")
    linhas(db, "UPDATE os_servico SET quantidade = 2 WHERE numero_os = 9")
    assert valor(db, 9) == D("190.00")
    recusa(db, "UPDATE os_servico SET numero_os = 7 WHERE numero_os = 9", "trg_os_servico_bu: o serviço não troca de OS")


@regra("ck_os_servico_quantidade", "ck_os_peca_quantidade")
def test_quantidades_positivas(db):
    recusa(db, "INSERT INTO os_servico (numero_os, codigo_servico, quantidade) VALUES (7, 1, 0)",
           "ck_os_servico_quantidade")
    recusa(db, "INSERT INTO os_peca (numero_os, codigo_peca, quantidade) VALUES (7, 1, 0)", "ck_os_peca_quantidade")


@regra("ck_os_valor", "ck_os_autorizacao")
def test_checks_seguram_mesmo_sem_o_trigger(db):
    """Defesa em profundidade: sem trg_os_bu, as CHECK ainda recusam valor negativo e autorização incoerente."""
    linhas(db, "DROP TRIGGER trg_os_bu")
    recusa(db, "UPDATE ordem_servico SET valor = -5 WHERE numero = 7", "ck_os_valor")
    recusa(db, "UPDATE ordem_servico SET status = 'AUTORIZADA' WHERE numero = 2", "ck_os_autorizacao")
    recusa(db, "UPDATE ordem_servico SET autorizada_em = NULL WHERE numero = 1", "ck_os_autorizacao")


# Itens congelam depois da avaliação.

@regra("trg_os_servico_bi", "trg_os_servico_bu", "trg_os_servico_bd")
def test_servicos_so_mudam_com_a_os_aberta(db):
    recusa(db, "INSERT INTO os_servico (numero_os, codigo_servico) VALUES (2, 1)", "trg_os_servico_bi: itens só entram")
    recusa(db, "UPDATE os_servico SET quantidade = 3 WHERE numero_os = 2", "trg_os_servico_bu: orçamento só muda")
    recusa(db, "DELETE FROM os_servico WHERE numero_os = 1", "trg_os_servico_bd")
    recusa(db, "INSERT INTO os_servico (numero_os, codigo_servico, executado_por, executado_em) "
               "VALUES (7, 1, 1, NOW())", "trg_os_servico_bi: serviço entra no orçamento sem execução")


@regra("trg_os_peca_bi", "trg_os_peca_bu", "trg_os_peca_bd")
def test_pecas_so_mudam_com_a_os_aberta(db):
    recusa(db, "INSERT INTO os_peca (numero_os, codigo_peca) VALUES (2, 1)", "trg_os_peca_bi: itens só entram")
    recusa(db, "UPDATE os_peca SET quantidade = 2 WHERE numero_os = 2", "trg_os_peca_bu: orçamento só muda")
    recusa(db, "DELETE FROM os_peca WHERE numero_os = 8", "trg_os_peca_bd")
    linhas(db, "INSERT INTO os_peca (numero_os, codigo_peca) VALUES (7, 1)")
    recusa(db, "UPDATE os_peca SET codigo_peca = 2 WHERE numero_os = 7", "trg_os_peca_bu: remova o item")


# Estoque de peças.

@regra("trg_os_peca_bi", "trg_os_peca_bu", "trg_os_peca_bd")
def test_estoque_baixa_volta_e_nao_fica_negativo(db):
    assert estoque(db, 4) == 1
    recusa(db, "INSERT INTO os_peca (numero_os, codigo_peca, quantidade) VALUES (7, 4, 2)",
           "trg_os_peca_bi: estoque insuficiente")
    linhas(db, "INSERT INTO os_peca (numero_os, codigo_peca, quantidade) VALUES (7, 4, 1)")
    assert estoque(db, 4) == 0
    recusa(db, "UPDATE os_peca SET quantidade = 2 WHERE numero_os = 7", "trg_os_peca_bu: estoque insuficiente")
    linhas(db, "DELETE FROM os_peca WHERE numero_os = 7")
    assert estoque(db, 4) == 1
    linhas(db, "INSERT INTO os_peca (numero_os, codigo_peca, quantidade) VALUES (7, 1, 3)")
    linhas(db, "UPDATE os_peca SET quantidade = 1 WHERE numero_os = 7")
    assert estoque(db, 1) == 17


@regra("trg_os_au")
def test_os_cancelada_devolve_as_pecas(db):
    assert estoque(db, 5) == 2
    status(db, 2, "CANCELADA")
    assert estoque(db, 5) == 3
    assert linhas(db, "SELECT reservado FROM vw_estoque_peca WHERE codigo = 5") == [(D("0"),)]


# Transições de status e autorização do cliente.

@regra("trg_os_bu")
def test_transicoes_validas_e_invalidas(db):
    for numero, de_para in [(7, "AUTORIZADA"), (7, "EM_EXECUCAO"), (2, "EM_EXECUCAO"), (6, "CONCLUIDA"),
                            (6, "CANCELADA"), (1, "ABERTA"), (5, "AGUARDANDO_AUTORIZACAO")]:
        recusa(db, "UPDATE ordem_servico SET status = %s WHERE numero = %s",
               "trg_os_bu: transição de status inválida", de_para, numero)
    status(db, 7, "CANCELADA")


@regra("trg_os_bu")
def test_orcamento_vazio_nao_vai_ao_cliente(db):
    linhas(db, "INSERT INTO ordem_servico (numero, id_veiculo, id_equipe, tipo, data_emissao, data_conclusao) "
               "VALUES (9, 7, 1, 'REVISAO', '2025-03-20', '2025-03-21')")
    recusa(db, "UPDATE ordem_servico SET status = 'AGUARDANDO_AUTORIZACAO' WHERE numero = 9",
           "trg_os_bu: a OS precisa de ao menos um serviço")


@regra("trg_os_bu")
def test_autorizacao_registrada_so_pelo_cliente(db):
    recusa(db, "UPDATE ordem_servico SET autorizada_em = NOW() WHERE numero = 2", "trg_os_bu: a autorização só")
    recusa(db, "UPDATE ordem_servico SET autorizada_em = NOW() WHERE numero = 1", "trg_os_bu: a autorização só")
    status(db, 2, "AUTORIZADA")
    momento = um(db, "SELECT autorizada_em FROM ordem_servico WHERE numero = 2")[0]
    assert isinstance(momento, datetime)


@regra("trg_os_servico_bu")
def test_execucao_so_depois_da_autorizacao(db):
    recusa(db, "UPDATE os_servico SET executado_por = 3, executado_em = NOW() WHERE numero_os = 2",
           "trg_os_servico_bu: execução só com a OS EM_EXECUCAO")
    recusa(db, "UPDATE os_servico SET executado_por = 3, executado_em = NOW() WHERE numero_os = 6",
           "trg_os_servico_bu: execução só com a OS EM_EXECUCAO")
    status(db, 6, "EM_EXECUCAO")
    linhas(db, "UPDATE os_servico SET executado_por = 5, executado_em = NOW() WHERE numero_os = 6")


@regra("trg_os_servico_bu")
def test_execucao_registrada_nao_muda(db):
    recusa(db, "UPDATE os_servico SET executado_por = 3 WHERE numero_os = 4 AND codigo_servico = 5",
           "trg_os_servico_bu: execução registrada não muda")


@regra("ck_os_servico_execucao")
def test_executor_e_horario_andam_juntos(db):
    recusa(db, "UPDATE os_servico SET executado_por = 3 WHERE numero_os = 4 AND codigo_servico = 3",
           "ck_os_servico_execucao")


@regra("trg_os_bu")
def test_conclusao_exige_todos_os_servicos_executados(db):
    recusa(db, "UPDATE ordem_servico SET status = 'CONCLUIDA' WHERE numero = 4", "trg_os_bu: há serviços não executados")
    linhas(db, "UPDATE os_servico SET executado_por = 3, executado_em = '2025-03-09 10:00:00' "
               "WHERE numero_os = 4 AND codigo_servico = 3")
    status(db, 4, "CONCLUIDA")


# A mesma equipe avalia e executa.

def test_so_a_equipe_designada_executa(db):
    recusa(db, "UPDATE os_servico SET executado_por = 2, executado_em = NOW() WHERE numero_os = 4 AND codigo_servico = 3",
           "fk_os_servico_executor")
    recusa(db, "UPDATE os_servico SET executado_por = 5, executado_em = NOW() WHERE numero_os = 4 AND codigo_servico = 3",
           "fk_os_servico_executor")


@regra("trg_os_bu")
def test_equipe_nao_troca_depois_da_avaliacao(db):
    recusa(db, "UPDATE ordem_servico SET id_equipe = 3 WHERE numero = 2", "trg_os_bu: veículo, equipe e tipo")
    recusa(db, "UPDATE ordem_servico SET id_equipe = 2 WHERE numero = 7", "fk_os_servico_os")
    linhas(db, "DELETE FROM os_servico WHERE numero_os = 7")
    linhas(db, "UPDATE ordem_servico SET id_equipe = 2 WHERE numero = 7")
    linhas(db, "INSERT INTO os_servico (numero_os, codigo_servico) VALUES (7, 4)")
    assert linhas(db, "SELECT id_equipe FROM os_servico WHERE numero_os = 7") == [(2,)]

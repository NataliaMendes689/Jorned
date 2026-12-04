"""Procedures da Parte 2: cada ação da variável de controle e cada caminho de erro.

O marcador `cobre` usa `procedure:ação`; test_catalogo.py exige as cinco ações de cada procedure.
"""
from decimal import Decimal as D

import pytest

from conftest import SQL, chamar, carregar, linhas, recusa

cobre = pytest.mark.cobre
ALUNO = "sp_gerenciar_aluno"
PRODUTO = "sp_gerenciar_produto"


def alunos(db):
    return linhas(db, "SELECT id_aluno, nome, email, id_curso FROM aluno ORDER BY id_aluno")


def produtos(db):
    return linhas(db, "SELECT id_produto, nome, categoria, valor, estoque FROM produto ORDER BY id_produto")


@cobre(f"{ALUNO}:select")
def test_aluno_select_todos_e_um(universidade):
    todos, total = chamar(universidade, ALUNO, 1, None, None, None, None)
    assert total == 4 and [linha[0] for linha in todos] == [1, 2, 3, 4]
    um, total = chamar(universidade, ALUNO, 1, 3, None, None, None)
    assert (um, total) == ([(3, "Celina Rocha", "celina.rocha@universidade.exemplo", "Ciência da Computação")], 1)


@cobre(f"{ALUNO}:insert")
def test_aluno_insert_normaliza(universidade):
    assert chamar(universidade, ALUNO, 4, None, "  Elisa Fonseca ", "Elisa.Fonseca@Universidade.Exemplo", 1) == ([], 1)
    assert alunos(universidade)[-1] == (5, "Elisa Fonseca", "elisa.fonseca@universidade.exemplo", 1)


@cobre(f"{ALUNO}:update")
def test_aluno_update(universidade):
    assert chamar(universidade, ALUNO, 2, 2, "Bruno Teles", "bruno.teles@universidade.exemplo", 1) == ([], 1)
    assert alunos(universidade)[1] == (2, "Bruno Teles", "bruno.teles@universidade.exemplo", 1)


@cobre(f"{ALUNO}:delete")
def test_aluno_delete(universidade):
    assert chamar(universidade, ALUNO, 3, 4, None, None, None) == ([], 1)
    assert [linha[0] for linha in alunos(universidade)] == [1, 2, 3]


@cobre(f"{ALUNO}:invalida")
@pytest.mark.parametrize("acao", [0, 5, None])
def test_aluno_acao_invalida(universidade, acao):
    recusa(universidade, ALUNO, "sp_gerenciar_aluno: ação inválida", acao, None, None, None, None)


@pytest.mark.parametrize("argumentos, mensagem", [
    ((2, 99, "X", "x@y.z", 1), "aluno não encontrado"),
    ((3, None, None, None, None), "aluno não encontrado"),
    ((4, None, " ", "ok@universidade.exemplo", 1), "nome e e-mail válidos"),
    ((4, None, "Fulano", "sem-arroba", 1), "nome e e-mail válidos"),
    ((4, None, "Fulano", None, 1), "nome e e-mail válidos"),
    ((2, 1, "Aline", "aline@universidade.exemplo", 42), "curso inexistente"),
    ((4, None, "Outra", "bruno.teles@universidade.exemplo", 1), "Duplicate entry"),
])
def test_aluno_erros_nao_alteram_nada(universidade, argumentos, mensagem):
    antes = alunos(universidade)
    recusa(universidade, ALUNO, mensagem, *argumentos)
    assert alunos(universidade) == antes


@cobre(f"{PRODUTO}:select")
def test_produto_select_por_categoria_e_todos(ecommerce):
    casa, total = chamar(ecommerce, PRODUTO, 1, None, None, "Casa", None, None)
    assert total == 2 and [linha[1] for linha in casa] == ["Garrafa térmica", "Luminária de mesa"]
    _, total = chamar(ecommerce, PRODUTO, 1, None, None, None, None, None)
    assert total == 4


@cobre(f"{PRODUTO}:insert")
def test_produto_insert(ecommerce):
    assert chamar(ecommerce, PRODUTO, 4, None, " Mochila urbana", "Acessórios", D("149.00"), 25) == ([], 1)
    assert produtos(ecommerce)[-1] == (5, "Mochila urbana", "Acessórios", D("149.00"), 25)


@cobre(f"{PRODUTO}:update")
def test_produto_update(ecommerce):
    assert chamar(ecommerce, PRODUTO, 2, 2, "Fone sem fio", "Eletrônicos", D("179.00"), 12) == ([], 1)
    assert produtos(ecommerce)[1] == (2, "Fone sem fio", "Eletrônicos", D("179.00"), 12)


@cobre(f"{PRODUTO}:delete")
def test_produto_delete(ecommerce):
    assert chamar(ecommerce, PRODUTO, 3, 4, None, None, None, None) == ([], 1)
    assert [linha[0] for linha in produtos(ecommerce)] == [1, 2, 3]


@cobre(f"{PRODUTO}:invalida")
@pytest.mark.parametrize("acao", [-1, 7, None])
def test_produto_acao_invalida(ecommerce, acao):
    recusa(ecommerce, PRODUTO, "sp_gerenciar_produto: ação inválida", acao, None, None, None, None, None)


@pytest.mark.parametrize("argumentos, mensagem", [
    ((2, 99, "X", "Casa", 1, 1), "produto não encontrado"),
    ((3, 99, None, None, None, None), "produto não encontrado"),
    ((3, 1, None, None, None, None), "produto presente em pedidos"),
    ((4, None, "", "Casa", 1, 1), "são obrigatórios"),
    ((4, None, "Vaso", None, 1, 1), "são obrigatórios"),
    ((4, None, "Vaso", "Casa", 0, 1), "são obrigatórios"),
    ((2, 3, "Garrafa térmica", "Casa", 79.5, -1), "são obrigatórios"),
    ((4, None, "Caderno pautado", "Papelaria", 10, 1), "Duplicate entry"),
])
def test_produto_erros_nao_alteram_nada(ecommerce, argumentos, mensagem):
    antes = produtos(ecommerce)
    recusa(ecommerce, PRODUTO, mensagem, *argumentos)
    assert produtos(ecommerce) == antes


def test_erro_dentro_da_transacao_faz_rollback(ecommerce):
    linhas(ecommerce, "ALTER TABLE produto ADD CONSTRAINT ck_teste_nome CHECK (nome <> 'Proibido')")
    antes = produtos(ecommerce)
    recusa(ecommerce, PRODUTO, "ck_teste_nome", 4, None, "Proibido", "Casa", 10, 1)
    assert produtos(ecommerce) == antes


def test_chamadas_de_exemplo(universidade, ecommerce):
    carregar(SQL, "07_chamadas.sql").close()
    assert [linha[1] for linha in alunos(universidade)] == ["Aline Barros", "Bruno Teles", "Celina Rocha", "Elisa Fonseca"]
    assert [linha[1] for linha in produtos(ecommerce)] == [
        "Caderno pautado", "Fone sem fio", "Garrafa térmica", "Mochila urbana"]

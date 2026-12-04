"""Gate de cobertura: todo índice extra e toda ação de cada procedure precisa de um teste marcado com `cobre`."""
from conftest import linhas

ACOES = ("select", "update", "delete", "insert", "invalida")


def marcados(itens):
    return {nome for item in itens for marca in item.iter_markers("cobre") for nome in marca.args}


def test_todo_indice_e_procedure_tem_teste(company, universidade, ecommerce, request):
    indices = linhas(company, "SELECT DISTINCT index_name FROM information_schema.statistics "
                              "WHERE table_schema = 'company_otimizada' AND index_name LIKE 'idx\\_%'")
    procedures = linhas(company, "SELECT routine_name FROM information_schema.routines WHERE routine_type = "
                                 "'PROCEDURE' AND routine_schema IN ('universidade_segura', 'ecommerce_seguro')")
    exigidos = {nome for (nome,) in indices} | {f"{nome}:{acao}" for (nome,) in procedures for acao in ACOES}
    assert len(indices) == 2
    assert len(procedures) == 2
    assert exigidos - marcados(request.session.items) == set()

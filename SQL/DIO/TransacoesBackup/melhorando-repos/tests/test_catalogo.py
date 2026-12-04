"""Gate de cobertura: toda procedure, gatilho e evento precisa de teste marcado com `cobre`."""
from conftest import linhas


def marcados(itens):
    return {nome for item in itens for marca in item.iter_markers("cobre") for nome in marca.args}


def test_toda_procedure_gatilho_e_evento_tem_teste(loja, request):
    bancos = "('loja_tx', 'fidelidade_tx')"
    rotinas = linhas(loja, f"SELECT routine_name FROM information_schema.routines WHERE routine_schema IN {bancos}")
    gatilhos = linhas(loja, f"SELECT trigger_name FROM information_schema.triggers WHERE trigger_schema IN {bancos}")
    eventos = linhas(loja, f"SELECT event_name FROM information_schema.events WHERE event_schema IN {bancos}")
    exigidos = {nome for (nome,) in rotinas + gatilhos + eventos}
    assert (len(rotinas), len(gatilhos), len(eventos)) == (5, 2, 2)
    assert exigidos - marcados(request.session.items) == set()

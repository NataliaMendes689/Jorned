"""Gate de cobertura: toda view, toda concessão de papel e todo gatilho precisa de teste marcado com `cobre`."""
from conftest import linhas


def marcados(itens):
    return {nome for item in itens for marca in item.iter_markers("cobre") for nome in marca.args}


def test_toda_view_concessao_e_gatilho_tem_teste(company, ecommerce, request):
    views = linhas(company, "SELECT table_name FROM information_schema.views WHERE table_schema = 'company_views'")
    concessoes = linhas(company, "SELECT CONCAT(user, ':', table_name) FROM mysql.tables_priv "
                                 "WHERE db = 'company_views' AND FIND_IN_SET('Select', table_priv)")
    papeis = linhas(company, "SELECT DISTINCT from_user FROM mysql.role_edges WHERE from_user LIKE 'papel\\_%'")
    gatilhos = linhas(ecommerce, "SELECT trigger_name FROM information_schema.triggers "
                                 "WHERE trigger_schema = 'ecommerce_gatilhos'")
    exigidos = {nome for (nome,) in views + concessoes + papeis + gatilhos}
    assert (len(views), len(concessoes), len(papeis), len(gatilhos)) == (7, 8, 2, 3)
    assert exigidos - marcados(request.session.items) == set()

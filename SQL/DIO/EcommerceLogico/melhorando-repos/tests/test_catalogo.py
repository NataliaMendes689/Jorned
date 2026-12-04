"""Gate de cobertura das regras: toda CHECK constraint e todo trigger do banco precisa de um teste marcado."""
from conftest import linhas


def regras_marcadas(itens):
    return {nome for item in itens for marca in item.iter_markers("regra") for nome in marca.args}


def test_toda_regra_do_banco_tem_teste(db, request):
    checks = linhas(db, "SELECT constraint_name FROM information_schema.check_constraints "
                        "WHERE constraint_schema = 'ecommerce_seguro'")
    triggers = linhas(db, "SELECT trigger_name FROM information_schema.triggers "
                          "WHERE trigger_schema = 'ecommerce_seguro'")
    regras = {nome for (nome,) in checks + triggers}
    assert len(checks) == 15
    assert len(triggers) == 25
    assert regras - regras_marcadas(request.session.items) == set()

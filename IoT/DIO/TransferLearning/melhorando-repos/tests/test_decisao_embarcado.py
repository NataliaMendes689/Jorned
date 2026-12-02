import pytest

from jardim_tl import Acao, Candidato, Politica, escolher_modelo, resumir, tabela_markdown


@pytest.mark.parametrize("prob, acao", [
    (0.97, Acao.ARRANCAR),
    (0.90, Acao.ARRANCAR),
    (0.89, Acao.INCERTO),
    (0.50, Acao.INCERTO),
    (0.49, Acao.PRESERVAR),
    (0.0, Acao.PRESERVAR),
])
def test_faixas_da_politica(prob, acao):
    assert Politica(limiar_arrancar=0.9).decidir(prob) is acao


@pytest.mark.parametrize("arrancar, preservar", [(0.4, 0.5), (1.1, 0.5), (0.9, -0.1)])
def test_politica_invalida(arrancar, preservar):
    with pytest.raises(ValueError):
        Politica(arrancar, preservar)


def test_probabilidade_invalida():
    with pytest.raises(ValueError, match="probabilidade"):
        Politica(0.9).decidir(1.5)


def test_resumir_sempre_tem_as_tres_chaves():
    assert resumir([Acao.ARRANCAR, "arrancar", Acao.INCERTO]) == {
        "arrancar": 2, "preservar": 0, "incerto": 1}
    assert resumir([]) == {"arrancar": 0, "preservar": 0, "incerto": 0}


VGG = Candidato("VGG16", 512.3, 180.0, 0.97)
MOBILE = Candidato("MobileNetV3", 5.9, 9.0, 0.95)
MOBILE_GRANDE = Candidato("MobileNetV3-L", 16.0, 20.0, 0.95)


def test_escolhe_maior_acuracia_dentro_do_orcamento():
    assert escolher_modelo([VGG, MOBILE], max_mb=1000, max_ms=500) is VGG
    assert escolher_modelo([VGG, MOBILE], max_mb=50, max_ms=50) is MOBILE


def test_empate_de_acuracia_vai_para_o_menor():
    assert escolher_modelo([MOBILE_GRANDE, MOBILE], max_mb=50, max_ms=50) is MOBILE


def test_nenhum_cabe():
    assert escolher_modelo([VGG], max_mb=10, max_ms=10) is None


def test_tabela_markdown():
    linhas = tabela_markdown([VGG, MOBILE], max_mb=50, max_ms=50).splitlines()
    assert linhas[0].startswith("| Modelo |")
    assert linhas[2] == "| VGG16 | 512.3 | 180.0 | 97.0% | não |"
    assert linhas[3] == "| MobileNetV3 | 5.9 | 9.0 | 95.0% | sim |"

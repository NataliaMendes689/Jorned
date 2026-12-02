import pytest

from jardim_tl import LimiarInatingivel, Ponto, curva, escolher_limiar, matriz_confusao, precisao_revocacao

# Seis imagens: True = dente-de-leão. O tussilago de 0.8 é a armadilha.
PROBS = [0.95, 0.9, 0.8, 0.7, 0.3, 0.1]
ROTULOS = [True, True, False, True, False, False]


def test_precisao_revocacao_no_limiar():
    assert precisao_revocacao(PROBS, ROTULOS, 0.7) == Ponto(0.7, 0.75, 1.0)
    assert precisao_revocacao(PROBS, ROTULOS, 0.9) == Ponto(0.9, 1.0, 2 / 3)


def test_sem_previsao_positiva_precisao_e_um():
    assert precisao_revocacao(PROBS, ROTULOS, 0.99) == Ponto(0.99, 1.0, 0.0)


def test_curva_do_maior_para_o_menor_limiar():
    pontos = curva(PROBS, ROTULOS)
    assert [p.limiar for p in pontos] == sorted(PROBS, reverse=True)
    assert pontos[-1] == Ponto(0.1, 0.5, 1.0)


@pytest.mark.parametrize("probs, rotulos, msg", [
    ([0.5], [True, False], "mesmo tamanho"),
    ([0.5, 0.4], [False, False], "positivo"),
    ([1.2, 0.4], [True, False], r"\[0, 1\]"),
])
def test_entradas_invalidas(probs, rotulos, msg):
    with pytest.raises(ValueError, match=msg):
        curva(probs, rotulos)


def test_matriz_confusao():
    reais = ["d", "d", "m", "m", "m"]
    previstos = ["d", "m", "m", "d", "m"]
    assert matriz_confusao(reais, previstos, ["d", "m"]) == [[1, 1], [1, 2]]


def test_limiar_com_precisao_total_para_antes_da_armadilha():
    assert escolher_limiar(PROBS, ROTULOS, 1.0) == Ponto(0.9, 1.0, 2 / 3)


def test_limiar_com_alvo_menor_aceita_a_armadilha_e_ganha_revocacao():
    assert escolher_limiar(PROBS, ROTULOS, 0.75) == Ponto(0.7, 0.75, 1.0)


def test_empate_de_revocacao_fica_com_o_limiar_mais_alto():
    # 0.6 e 0.5 têm a mesma revocação (1.0); 0.5 só acrescenta um tussilago.
    probs = [0.9, 0.6, 0.5]
    rotulos = [True, True, False]
    assert escolher_limiar(probs, rotulos, 0.6) == Ponto(0.6, 1.0, 1.0)


def test_alvo_inatingivel():
    with pytest.raises(LimiarInatingivel):
        escolher_limiar([0.9, 0.8], [False, True], 1.0)


@pytest.mark.parametrize("alvo", [0.0, 1.01])
def test_alvo_fora_do_intervalo(alvo):
    with pytest.raises(ValueError, match="alvo"):
        escolher_limiar(PROBS, ROTULOS, alvo)

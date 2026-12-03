import math

import pytest

from rostos import DESCONHECIDO
from rostos.colagem import grade
from rostos.geometria import expandir, iou, suprimir_duplicadas
from rostos.identificacao import centroides, identificar, mais_proximo, normalizar, similaridade
from rostos.limiar import escolher_limiar, taxas
from rostos.metricas import matriz_confusao, resumo_conjunto_aberto


def test_expandir_respeita_as_bordas():
    assert expandir((50, 40, 100, 100), 0.2, 400, 400) == (30, 20, 170, 160)
    assert expandir((5, 5, 100, 100), 0.2, 110, 108) == (0, 0, 110, 108)
    with pytest.raises(ValueError):
        expandir((0, 0, 0, 10), 0.2, 100, 100)


def test_iou():
    assert iou((0, 0, 10, 10), (0, 0, 10, 10)) == 1
    assert iou((0, 0, 10, 10), (20, 20, 30, 30)) == 0
    assert iou((0, 0, 10, 10), (5, 0, 15, 10)) == pytest.approx(50 / 150)
    assert iou((0, 0, 0, 0), (0, 0, 0, 0)) == 0


def test_suprimir_duplicadas_mantem_a_mais_confiante_e_rostos_distintos():
    deteccoes = [
        ((0, 0, 100, 100), 0.95),
        ((5, 5, 105, 105), 0.99),     # mesmo rosto, mais confiante
        ((300, 0, 400, 100), 0.92),   # outro rosto
        ((600, 0, 700, 100), 0.50),   # fraca demais
    ]
    assert suprimir_duplicadas(deteccoes) == [((5, 5, 105, 105), 0.99), ((300, 0, 400, 100), 0.92)]


def test_normalizar_e_similaridade():
    assert normalizar([3, 4]) == [0.6, 0.8]
    assert similaridade([1, 0], [0, 1]) == 0
    with pytest.raises(ValueError):
        normalizar([0, 0])
    with pytest.raises(ValueError):
        similaridade([1], [1, 0])


def test_centroides_usam_vetores_normalizados():
    c = centroides({"a": [[2, 0], [0, 5]], "b": [[0, -1]]})
    assert c["a"] == pytest.approx([math.sqrt(0.5), math.sqrt(0.5)])
    assert c["b"] == [0, -1]
    with pytest.raises(ValueError):
        centroides({"vazio": []})


def test_identificar_com_limiar():
    galeria = {"ana": [1.0, 0.0], "bia": [0.0, 1.0]}
    assert mais_proximo([10, 1], galeria)[0] == "ana"
    nome, sim = identificar([10, 1], galeria, 0.9)
    assert nome == "ana" and sim == pytest.approx(10 / math.sqrt(101))
    assert identificar([1, 1], galeria, 0.9)[0] == DESCONHECIDO
    with pytest.raises(ValueError):
        mais_proximo([1, 0], {})


def test_escolher_limiar_controla_falsa_aceitacao():
    conhecidos = [0.9, 0.85, 0.8, 0.6, 0.55]
    desconhecidos = [0.7, 0.5, 0.4, 0.3, 0.2, 0.1, 0.1, 0.1, 0.1, 0.1]
    limiar = escolher_limiar(conhecidos, desconhecidos, 0.0)
    assert limiar == 0.8
    assert taxas(conhecidos, desconhecidos, limiar) == {"falsa_rejeicao": 0.4, "falsa_aceitacao": 0.0}
    assert escolher_limiar(conhecidos, desconhecidos, 0.1) == 0.55


def test_escolher_limiar_sem_conhecido_acima_do_corte():
    assert escolher_limiar([0.2], [0.5], 0.0) == pytest.approx(0.5 + 1e-6)


@pytest.mark.parametrize("conhecidos,desconhecidos,fa", [([], [0.1], 0.05), ([0.9], [], 0.05), ([0.9], [0.1], 1.0)])
def test_escolher_limiar_valida_entrada(conhecidos, desconhecidos, fa):
    with pytest.raises(ValueError):
        escolher_limiar(conhecidos, desconhecidos, fa)


def test_matriz_confusao():
    rotulos = ["a", "b", DESCONHECIDO]
    assert matriz_confusao(["a", "a", "b", DESCONHECIDO], ["a", "b", "b", "a"], rotulos) == [
        [1, 1, 0], [0, 1, 0], [1, 0, 0]
    ]
    with pytest.raises(ValueError):
        matriz_confusao(["a"], [], rotulos)


def test_resumo_conjunto_aberto():
    verdadeiros = ["a", "a", "b", "b", DESCONHECIDO, DESCONHECIDO]
    preditos = ["a", DESCONHECIDO, "a", "b", DESCONHECIDO, "b"]
    assert resumo_conjunto_aberto(verdadeiros, preditos) == {
        "acerto_conhecidos": 0.5, "confusao": 0.25, "falsa_rejeicao": 0.25,
        "falsa_aceitacao": 0.5, "conhecidos": 4, "desconhecidos": 2,
    }
    with pytest.raises(ValueError):
        resumo_conjunto_aberto(["a"], ["a"])


def test_grade():
    posicoes, tamanho = grade(5, 3, 100, 10)
    assert posicoes[0] == (10, 10) and posicoes[3] == (10, 120) and posicoes[4] == (120, 120)
    assert tamanho == (340, 230)
    assert grade(2, 4, 50)[1] == (100, 50)
    with pytest.raises(ValueError):
        grade(0, 3, 100)

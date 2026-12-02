import pytest

from sensor_yolo import Deteccao, Evento, SensorPresenca

GATO = [Deteccao("gato", 0.9)]
NADA = []


def rodar(sensor, quadros):
    return [e for q in quadros for e in sensor.atualizar(q)]


def test_entra_apos_quadros_seguidos():
    s = SensorPresenca(("gato", "cachorro"), quadros_para_entrar=3)
    assert rodar(s, [GATO, GATO]) == []
    assert s.atualizar(GATO) == [Evento(3, "gato", "entrou")]
    assert s.presentes() == {"gato"}


def test_oscilacao_nao_gera_evento():
    s = SensorPresenca(("gato",), quadros_para_entrar=3)
    assert rodar(s, [GATO, NADA, GATO, GATO, NADA, GATO] * 3) == []


def test_sai_apos_ausencia_prolongada_e_tolera_falhas_curtas():
    s = SensorPresenca(("gato",), quadros_para_entrar=1, quadros_para_sair=3)
    rodar(s, [GATO])
    assert rodar(s, [NADA, NADA, GATO, NADA, NADA]) == []
    assert s.atualizar(NADA) == [Evento(7, "gato", "saiu")]
    assert s.presentes() == set()


def test_ignora_baixa_confianca_e_classes_desconhecidas():
    s = SensorPresenca(("gato",), confianca_minima=0.5, quadros_para_entrar=1)
    assert s.atualizar([Deteccao("gato", 0.49), Deteccao("pessoa", 0.99)]) == []
    assert s.atualizar([Deteccao("gato", 0.5)]) == [Evento(2, "gato", "entrou")]


def test_classes_independentes_no_mesmo_quadro():
    s = SensorPresenca(("gato", "cachorro"), quadros_para_entrar=1)
    ambos = [Deteccao("gato", 0.8), Deteccao("cachorro", 0.8)]
    assert s.atualizar(ambos) == [Evento(1, "gato", "entrou"), Evento(1, "cachorro", "entrou")]


@pytest.mark.parametrize("kwargs", [
    {"classes": ()},
    {"classes": ("gato",), "confianca_minima": 0},
    {"classes": ("gato",), "confianca_minima": 1.1},
    {"classes": ("gato",), "quadros_para_entrar": 0},
    {"classes": ("gato",), "quadros_para_sair": 0},
])
def test_configuracao_invalida(kwargs):
    with pytest.raises(ValueError):
        SensorPresenca(**kwargs)

import pytest

from sensor_yolo import auditar, selecionar_balanceado, validar_linha


def test_selecao_balanceada_respeita_limite_e_e_deterministica():
    dados = {i: {0} for i in range(100)} | {100 + i: {1} for i in range(10)} | {200: set()}
    escolhidas, contagem = selecionar_balanceado(dados, limite=10)
    assert contagem == {0: 10, 1: 10}
    assert len(escolhidas) == 20
    assert 200 not in escolhidas
    assert selecionar_balanceado(dados, 10)[0] == escolhidas
    assert selecionar_balanceado(dados, 10, semente=7)[0] != escolhidas


def test_imagem_com_as_duas_classes_conta_para_ambas():
    escolhidas, contagem = selecionar_balanceado({1: {0, 1}}, limite=1)
    assert escolhidas == [1] and contagem == {0: 1, 1: 1}
    # Imagem mista entra enquanto acrescentar alguma classe abaixo do limite,
    # então a classe já completa pode passar um pouco do limite.
    _, contagem = selecionar_balanceado({1: {0, 1}, 2: {0}, 3: {1}}, limite=1)
    assert all(v >= 1 for v in contagem.values()) and max(contagem.values()) <= 2


def test_limite_invalido():
    with pytest.raises(ValueError):
        selecionar_balanceado({}, 0)


@pytest.mark.parametrize("linha,erro", [
    ("0 0.5 0.5 0.2 0.2", None),
    ("0 0.5 0.5 0.2", "esperava 5 campos, encontrou 4"),
    ("x 0.5 0.5 0.2 0.2", "campo não numérico"),
    ("2 0.5 0.5 0.2 0.2", "classe 2 fora de 0..1"),
    ("1 1.2 0.5 0.2 0.2", "coordenada fora de [0, 1]"),
    ("1 0.5 0.5 0 0.2", "caixa com largura ou altura zero"),
])
def test_validar_linha(linha, erro):
    assert validar_linha(linha, 2) == erro


def test_auditar_pasta(tmp_path):
    img, lbl = tmp_path / "images", tmp_path / "labels"
    img.mkdir(), lbl.mkdir()
    for nome in ["a.jpg", "b.png", "sem_rotulo.jpg", "notas.md"]:
        (img / nome).write_bytes(b"")
    (lbl / "a.txt").write_text("0 0.5 0.5 0.2 0.2\n\n1 0.1 0.1 0.1 0.1\n")
    (lbl / "b.txt").write_text("1 0.5 0.5 0.2 0.2\n5 0.5 0.5 0.2 0.2\n")
    (lbl / "orfao.txt").write_text("0 0.5 0.5 0.2 0.2\n")

    r = auditar(img, lbl, 2)
    assert r["imagens"] == 3
    assert r["instancias"] == {0: 1, 1: 2}
    assert r["erros"] == {
        "sem_rotulo": ["imagem sem rótulo"],
        "orfao": ["rótulo sem imagem"],
        "b": ["linha 2: classe 5 fora de 0..1"],
    }

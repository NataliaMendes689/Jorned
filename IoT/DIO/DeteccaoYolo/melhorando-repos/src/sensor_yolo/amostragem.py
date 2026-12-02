"""Seleção balanceada e determinística de imagens por classe."""
import random


def selecionar_balanceado(classes_por_imagem, limite, semente=42):
    """Escolhe imagens até cada classe ter ao menos `limite` instâncias de imagem.

    `classes_por_imagem` mapeia id da imagem -> conjunto de classes presentes.
    Uma imagem só entra se acrescentar alguma classe que ainda não atingiu o limite,
    o que evita que a classe mais frequente domine o dataset. A mesma semente
    sempre produz a mesma seleção.
    """
    if limite <= 0:
        raise ValueError("limite deve ser positivo")
    ids = sorted(classes_por_imagem)
    random.Random(semente).shuffle(ids)
    contagem = {}
    escolhidas = []
    for image_id in ids:
        presentes = classes_por_imagem[image_id]
        if not presentes or all(contagem.get(c, 0) >= limite for c in presentes):
            continue
        escolhidas.append(image_id)
        for c in presentes:
            contagem[c] = contagem.get(c, 0) + 1
    return escolhidas, contagem

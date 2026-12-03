"""Caixas de rosto: a MTCNN devolve (x, y, largura, altura); aqui tudo vira (x0, y0, x1, y1)."""


def expandir(caixa, margem, largura, altura):
    """Aumenta a caixa em `margem` (fração) de cada lado, sem sair da imagem."""
    x, y, w, h = caixa
    if w <= 0 or h <= 0:
        raise ValueError(f"Caixa sem área: {caixa}")
    dx, dy = round(w * margem), round(h * margem)
    return (max(0, x - dx), max(0, y - dy), min(largura, x + w + dx), min(altura, y + h + dy))


def iou(a, b):
    """Interseção sobre união de duas caixas (x0, y0, x1, y1)."""
    ix = max(0, min(a[2], b[2]) - max(a[0], b[0]))
    iy = max(0, min(a[3], b[3]) - max(a[1], b[1]))
    inter = ix * iy
    uniao = (a[2] - a[0]) * (a[3] - a[1]) + (b[2] - b[0]) * (b[3] - b[1]) - inter
    return inter / uniao if uniao else 0.0


def suprimir_duplicadas(deteccoes, limiar_iou=0.4, confianca_minima=0.9):
    """
    Remove detecções fracas e, entre caixas que se sobrepõem mais que `limiar_iou`,
    mantém só a de maior confiança (NMS). `deteccoes` é uma lista de (caixa, confianca).
    """
    candidatas = sorted((d for d in deteccoes if d[1] >= confianca_minima), key=lambda d: -d[1])
    mantidas = []
    for caixa, confianca in candidatas:
        if all(iou(caixa, outra) <= limiar_iou for outra, _ in mantidas):
            mantidas.append((caixa, confianca))
    return mantidas

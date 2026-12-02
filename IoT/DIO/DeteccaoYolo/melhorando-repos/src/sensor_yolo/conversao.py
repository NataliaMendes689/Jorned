"""Conversão de caixas entre o formato COCO e o formato YOLO."""
from dataclasses import dataclass


@dataclass(frozen=True)
class CaixaYolo:
    classe: int
    cx: float
    cy: float
    largura: float
    altura: float

    def linha(self) -> str:
        return f"{self.classe} {self.cx:.6f} {self.cy:.6f} {self.largura:.6f} {self.altura:.6f}"


def coco_para_yolo(bbox, largura_img, altura_img, classe, area_minima=1e-4):
    """Converte [x, y, w, h] em pixels (canto superior esquerdo) para YOLO normalizado.

    A caixa é recortada aos limites da imagem. Devolve None quando ela é degenerada
    ou menor que `area_minima` (fração da imagem), porque esses rótulos só adicionam ruído.
    """
    if largura_img <= 0 or altura_img <= 0:
        raise ValueError("dimensões da imagem devem ser positivas")
    if classe < 0:
        raise ValueError("classe deve ser não negativa")
    x, y, w, h = bbox
    x1, y1 = max(0.0, x), max(0.0, y)
    x2, y2 = min(float(largura_img), x + w), min(float(altura_img), y + h)
    w, h = x2 - x1, y2 - y1
    if w <= 0 or h <= 0:
        return None
    nw, nh = w / largura_img, h / altura_img
    if nw * nh < area_minima:
        return None
    return CaixaYolo(classe, (x1 + w / 2) / largura_img, (y1 + h / 2) / altura_img, nw, nh)


def yolo_para_pixels(caixa: CaixaYolo, largura_img, altura_img):
    """Volta para (x1, y1, x2, y2) em pixels, útil para desenhar e para testes de ida e volta."""
    meia_w = caixa.largura * largura_img / 2
    meia_h = caixa.altura * altura_img / 2
    cx, cy = caixa.cx * largura_img, caixa.cy * altura_img
    return (cx - meia_w, cy - meia_h, cx + meia_w, cy + meia_h)

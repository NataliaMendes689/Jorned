import pytest

from sensor_yolo import CaixaYolo, coco_para_yolo, yolo_para_pixels


def test_converte_caixa_central():
    c = coco_para_yolo([100, 50, 200, 100], 400, 200, 1)
    assert c == CaixaYolo(1, 0.5, 0.5, 0.5, 0.5)
    assert c.linha() == "1 0.500000 0.500000 0.500000 0.500000"


def test_recorta_caixa_que_sai_da_imagem():
    c = coco_para_yolo([-50, -50, 150, 150], 200, 200, 0)
    assert yolo_para_pixels(c, 200, 200) == pytest.approx((0, 0, 100, 100))


@pytest.mark.parametrize("bbox", [[10, 10, 0, 5], [10, 10, 5, -1], [500, 10, 20, 20]])
def test_descarta_caixa_degenerada_ou_fora(bbox):
    assert coco_para_yolo(bbox, 400, 200, 0) is None


def test_descarta_caixa_minuscula():
    assert coco_para_yolo([0, 0, 1, 1], 640, 480, 0) is None
    assert coco_para_yolo([0, 0, 1, 1], 640, 480, 0, area_minima=0) is not None


@pytest.mark.parametrize("w,h,classe", [(0, 10, 0), (10, -1, 0), (10, 10, -1)])
def test_rejeita_parametros_invalidos(w, h, classe):
    with pytest.raises(ValueError):
        coco_para_yolo([0, 0, 1, 1], w, h, classe)


def test_ida_e_volta_preserva_pixels():
    c = coco_para_yolo([37.5, 12.25, 101.0, 77.5], 640, 427, 0)
    assert yolo_para_pixels(c, 640, 427) == pytest.approx((37.5, 12.25, 138.5, 89.75), abs=1e-6)

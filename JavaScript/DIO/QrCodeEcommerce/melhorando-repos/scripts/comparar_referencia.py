"""Verificação independente: compara cada matriz de gerar-casos.js com a da biblioteca Python `qrcode`,
usando a mesma versão, nível de correção e máscara. Qualquer módulo diferente reprova."""
import json
import sys

import qrcode
from qrcode.constants import ERROR_CORRECT_H, ERROR_CORRECT_L, ERROR_CORRECT_M, ERROR_CORRECT_Q
from qrcode.util import MODE_8BIT_BYTE, QRData

NIVEIS = {"L": ERROR_CORRECT_L, "M": ERROR_CORRECT_M, "Q": ERROR_CORRECT_Q, "H": ERROR_CORRECT_H}


def referencia(caso: dict) -> list[str]:
    qr = qrcode.QRCode(version=caso["version"], error_correction=NIVEIS[caso["ecLevel"]],
                       border=0, mask_pattern=caso["mask"])
    qr.add_data(QRData(caso["text"].encode("utf8"), mode=MODE_8BIT_BYTE))
    qr.make(fit=False)
    return ["".join("1" if m else "0" for m in linha) for linha in qr.modules]


def main(caminho: str) -> int:
    casos = json.load(open(caminho, encoding="utf8"))
    falhas = [c for c in casos if referencia(c) != c["modules"]]
    for c in falhas:
        print(f"DIFERE: versão {c['version']}, nível {c['ecLevel']}, máscara {c['mask']}")
    print(f"{len(casos) - len(falhas)}/{len(casos)} matrizes idênticas à biblioteca de referência")
    return 1 if falhas else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1]))

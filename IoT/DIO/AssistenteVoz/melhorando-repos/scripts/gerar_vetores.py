"""Grava firmware/test/vetores.h a partir do simulador Python (rode após mudar o protocolo)."""
from pathlib import Path

from casa.vetores import cabecalho_c

DESTINO = Path(__file__).resolve().parents[1] / "firmware" / "test" / "vetores.h"

if __name__ == "__main__":
    DESTINO.write_text(cabecalho_c(), encoding="ascii", newline="\n")
    print(f"{DESTINO} atualizado")

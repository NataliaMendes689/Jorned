"""Configuração compartilhada: pessoas reconhecidas, tamanho do recorte e pastas geradas."""
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
DADOS = RAIZ / "dados"
MODELOS = RAIZ / "modelos"
RESULTADOS = Path(__file__).resolve().parent / "resultados"

# As sete pessoas com mais fotos no LFW; cada uma é limitada a MAX_FOTOS para equilibrar as classes.
PESSOAS = [
    "Colin_Powell", "Donald_Rumsfeld", "George_W_Bush", "Gerhard_Schroeder",
    "Tony_Blair", "Ariel_Sharon", "Hugo_Chavez",
]
MAX_FOTOS = 120
TAMANHO = 160
SEMENTE = 42


def nome_legivel(pasta: str) -> str:
    return pasta.replace("_", " ")

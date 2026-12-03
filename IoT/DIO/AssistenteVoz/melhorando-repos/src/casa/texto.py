"""Normalização do texto transcrito antes da classificação e da extração de parâmetros."""
import re
import unicodedata

NUMEROS = {"zero": 0, "um": 1, "uma": 1, "dois": 2, "duas": 2, "tres": 3, "quatro": 4, "cinco": 5}
"""Números por extenso que aparecem em comandos curtos (o ASR costuma escrevê-los assim)."""

_NAO_ALFANUMERICO = re.compile(r"[^a-z0-9 ]+")


def normalizar(frase: str) -> str:
    """Minúsculas, sem acentos nem pontuação, espaços simples e números por extenso como dígitos."""
    sem_acento = "".join(c for c in unicodedata.normalize("NFD", frase.lower()) if unicodedata.category(c) != "Mn")
    palavras = _NAO_ALFANUMERICO.sub(" ", sem_acento).split()
    return " ".join(str(NUMEROS[p]) if p in NUMEROS else p for p in palavras)


def primeiro_numero(frase_normalizada: str) -> int | None:
    """Primeiro número inteiro da frase já normalizada, se houver."""
    achado = re.search(r"\b\d+\b", frase_normalizada)
    return int(achado.group()) if achado else None

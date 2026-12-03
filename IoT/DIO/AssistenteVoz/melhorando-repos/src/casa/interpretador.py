"""Da frase transcrita ao comando: intenção pela rede neural, parâmetros por regras e rejeição por limiar."""
from dataclasses import dataclass

from . import COMODOS, TODOS
from .dados import FORA
from .rede import Rede
from .texto import normalizar, primeiro_numero

VELOCIDADE_PADRAO = 2
VELOCIDADE_MAXIMA = 3


class NaoEntendi(Exception):
    """A confiança da rede ficou abaixo do limiar: a frase provavelmente não é um comando da casa."""

    def __init__(self, confianca: float):
        super().__init__(f"confiança {confianca:.2f} abaixo do limiar")
        self.confianca = confianca


class ParametroInvalido(Exception):
    """A intenção foi entendida, mas falta um parâmetro ou ele está fora da faixa; a mensagem é falada."""


@dataclass(frozen=True)
class Comando:
    intencao: str
    alvo: str | None
    valor: int
    confianca: float


def _comodo(palavras: list[str]) -> str | None:
    if {"todos", "todas", "tudo"} & set(palavras):
        return TODOS
    return next((p for p in palavras if p in COMODOS), None)


class Interpretador:
    """Aplica a rede e, acima do limiar, monta o comando com seus parâmetros."""

    def __init__(self, rede: Rede, limiar: float):
        self.rede = rede
        self.limiar = limiar

    def classificar(self, frase: str) -> tuple[str | None, float]:
        """Intenção aceita (ou None se rejeitada) e a confiança da rede.

        Um número numa frase de ventilador sempre indica velocidade: a rede aprende "para" como
        verbo de parar, mas em "ajusta o ventilador para 2" ele é preposição.
        """
        probs = self.rede.probabilidades([frase])[0]
        melhor = int(probs.argmax())
        confianca = float(probs[melhor])
        intencao = self.rede.classes[melhor]
        if intencao == FORA or confianca < self.limiar:
            return None, confianca
        if intencao.endswith("_VENTILADOR") and primeiro_numero(normalizar(frase)) is not None:
            intencao = "VELOCIDADE_VENTILADOR"
        return intencao, confianca

    def interpretar(self, frase: str) -> Comando:
        intencao, confianca = self.classificar(frase)
        if intencao is None:
            raise NaoEntendi(confianca)
        palavras = normalizar(frase).split()

        if intencao in ("LIGAR_LUZ", "DESLIGAR_LUZ"):
            alvo = _comodo(palavras)
            if alvo is None:
                raise ParametroInvalido(f"Em qual cômodo? Tenho luz em: {', '.join(COMODOS)}.")
            return Comando(intencao, alvo, int(intencao == "LIGAR_LUZ"), confianca)
        if intencao == "VELOCIDADE_VENTILADOR":
            velocidade = primeiro_numero(" ".join(palavras))
            if velocidade is None or velocidade > VELOCIDADE_MAXIMA:
                raise ParametroInvalido(f"A velocidade do ventilador vai de 0 a {VELOCIDADE_MAXIMA}.")
            return Comando(intencao, None, velocidade, confianca)
        valor = {"LIGAR_VENTILADOR": VELOCIDADE_PADRAO, "ABRIR_PORTAO": 1, "LIGAR_ALARME": 1}.get(intencao, 0)
        return Comando(intencao, None, valor, confianca)

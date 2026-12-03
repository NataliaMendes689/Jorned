"""Orquestração: frase -> comando -> quadro serial -> resposta da placa -> frase falada.

`SimuladorPlaca` é a referência executável do firmware: responde a cada linha exatamente como
casa_protocolo.c a partir do estado inicial, e é dela que saem os vetores de teste do C.
"""
from collections.abc import Callable

from . import ARTIGO, COMODOS, TODOS
from .interpretador import Comando, Interpretador, NaoEntendi, ParametroInvalido
from .protocolo import ErroProtocolo, codificar, decodificar, desempacotar, empacotar, quadro_de

Transporte = Callable[[str], str]
"""Envia uma linha emoldurada e devolve a linha de resposta da placa."""

PORTAO_FALADO = {"F": "fechado", "A": "aberto", "M": "em movimento"}


class SimuladorPlaca:
    """Estado da casa sem hardware; o portão do simulador abre e fecha na hora."""

    def __init__(self):
        self.luzes = dict.fromkeys(COMODOS, 0)
        self.portao = "F"
        self.ventilador = 0
        self.alarme = 0

    def status(self) -> str:
        luzes = "".join(str(self.luzes[c]) for c in COMODOS)
        return f"ST,{luzes},{self.portao},{self.ventilador},{self.alarme}"

    def __call__(self, linha: str) -> str:
        try:
            q = decodificar(linha)
        except ErroProtocolo as erro:
            return empacotar(f"ERR,{erro.codigo}")
        if q.dispositivo == "STATUS":
            return empacotar(self.status())
        if q.dispositivo == "LUZ":
            for comodo in COMODOS if q.alvo == TODOS.upper() else (q.alvo.lower(),):
                self.luzes[comodo] = q.valor
        elif q.dispositivo == "PORTAO":
            self.portao = "A" if q.valor else "F"
        elif q.dispositivo == "VENT":
            self.ventilador = q.valor
        else:
            self.alarme = q.valor
        return empacotar(f"OK,{q.dispositivo},{q.alvo},{q.valor}")


def _da(comodo: str) -> str:
    return f"d{ARTIGO[comodo]} {comodo}"


def confirmar(comando: Comando) -> str:
    """Frase de confirmação de um comando aceito pela placa."""
    intencao, alvo, valor = comando.intencao, comando.alvo, comando.valor
    if intencao in ("LIGAR_LUZ", "DESLIGAR_LUZ"):
        estado = "acesa" if valor else "apagada"
        return f"Todas as luzes {estado}s." if alvo == TODOS else f"Luz {_da(alvo)} {estado}."
    if intencao in ("ABRIR_PORTAO", "FECHAR_PORTAO"):
        return "Abrindo o portão." if valor else "Fechando o portão."
    if intencao.endswith("_VENTILADOR"):
        return f"Ventilador na velocidade {valor}." if valor else "Ventilador desligado."
    return "Alarme disparado." if valor else "Alarme desligado."


def falar_status(campos: list[str]) -> str:
    """Resumo falado de uma resposta $ST."""
    _, luzes, portao, ventilador, alarme = campos
    acesas = [c for c, bit in zip(COMODOS, luzes) if bit == "1"]
    partes = [f"Luzes acesas: {', '.join(acesas)}." if acesas else "Todas as luzes apagadas.",
              f"Portão {PORTAO_FALADO.get(portao, 'em estado desconhecido')}.",
              f"Ventilador na velocidade {ventilador}." if ventilador != "0" else "Ventilador desligado.",
              "Alarme disparado." if alarme == "1" else "Alarme desligado."]
    return " ".join(partes)


class Assistente:
    """Liga o interpretador à placa; toda falha vira uma frase que pode ser falada."""

    def __init__(self, interpretador: Interpretador, transporte: Transporte):
        self.interpretador = interpretador
        self.transporte = transporte

    def responder(self, frase: str) -> str:
        try:
            comando = self.interpretador.interpretar(frase)
        except NaoEntendi:
            return "Não entendi. Pode repetir?"
        except ParametroInvalido as erro:
            return str(erro)
        try:
            campos = desempacotar(self.transporte(codificar(quadro_de(comando))))
        except (ErroProtocolo, OSError):
            return "Não consegui falar com a placa."
        if campos[0] == "ERR":
            return f"A placa recusou o comando ({campos[1]})."
        if campos[0] == "ST":
            return falar_status(campos)
        return confirmar(comando)

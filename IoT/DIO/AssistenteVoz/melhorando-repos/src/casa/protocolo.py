"""Protocolo de linha entre o computador e o Arduino, idêntico ao de firmware/.../casa_protocolo.c.

Quadro de comando:  $DISPOSITIVO,ALVO,VALOR*CC\\n   (ex.: $LUZ,SALA,1*A4)
Respostas da placa: $OK,DISPOSITIVO,ALVO,VALOR*CC | $ERR,CODIGO*CC | $ST,LUZES,PORTAO,VENT,ALARME*CC
CC é o CRC-8 (polinômio 0x07, valor inicial 0) do texto entre '$' e '*', em dois dígitos hexadecimais.
"""
from dataclasses import dataclass

from . import COMODOS, TODOS
from .interpretador import Comando

SEM_ALVO = "-"

TAMANHO_MAXIMO = 32
"""Bytes por linha, sem a quebra; o firmware descarta o que passar disso."""

FAIXAS = {"LUZ": (0, 1), "PORTAO": (0, 1), "VENT": (0, 3), "ALARME": (0, 1), "STATUS": (0, 0)}
"""Valores aceitos por dispositivo."""

ALVOS_LUZ = tuple(c.upper() for c in COMODOS) + (TODOS.upper(),)

_DISPOSITIVO_DA_INTENCAO = {
    "LIGAR_LUZ": "LUZ", "DESLIGAR_LUZ": "LUZ", "ABRIR_PORTAO": "PORTAO", "FECHAR_PORTAO": "PORTAO",
    "LIGAR_VENTILADOR": "VENT", "DESLIGAR_VENTILADOR": "VENT", "VELOCIDADE_VENTILADOR": "VENT",
    "LIGAR_ALARME": "ALARME", "DESLIGAR_ALARME": "ALARME", "STATUS": "STATUS",
}


class ErroProtocolo(Exception):
    """Linha recusada; `codigo` é o mesmo que o firmware devolve em $ERR."""

    def __init__(self, codigo: str):
        super().__init__(codigo)
        self.codigo = codigo


@dataclass(frozen=True)
class Quadro:
    dispositivo: str
    alvo: str
    valor: int


def crc8(dados: bytes) -> int:
    crc = 0
    for byte in dados:
        crc ^= byte
        for _ in range(8):
            crc = ((crc << 1) ^ 0x07) & 0xFF if crc & 0x80 else (crc << 1) & 0xFF
    return crc


def empacotar(conteudo: str) -> str:
    """Envolve o conteúdo com '$', '*', CRC e quebra de linha."""
    return f"${conteudo}*{crc8(conteudo.encode('ascii')):02X}\n"


def desempacotar(linha: str) -> list[str]:
    """Confere moldura e CRC e devolve os campos separados por vírgula."""
    linha = linha.rstrip("\r\n")
    if not 4 <= len(linha) <= TAMANHO_MAXIMO or not linha.isascii() or linha[0] != "$" or linha[-3] != "*":
        raise ErroProtocolo("FORMATO")
    conteudo, crc = linha[1:-3], linha[-2:]
    if crc != f"{crc8(conteudo.encode('ascii')):02X}":
        raise ErroProtocolo("CRC")
    return conteudo.split(",")


def validar(quadro: Quadro) -> Quadro:
    if quadro.dispositivo not in FAIXAS:
        raise ErroProtocolo("DISPOSITIVO")
    alvos = ALVOS_LUZ if quadro.dispositivo == "LUZ" else (SEM_ALVO,)
    if quadro.alvo not in alvos:
        raise ErroProtocolo("ALVO")
    minimo, maximo = FAIXAS[quadro.dispositivo]
    if not minimo <= quadro.valor <= maximo:
        raise ErroProtocolo("VALOR")
    return quadro


def codificar(quadro: Quadro) -> str:
    validar(quadro)
    return empacotar(f"{quadro.dispositivo},{quadro.alvo},{quadro.valor}")


def decodificar(linha: str) -> Quadro:
    campos = desempacotar(linha)
    if len(campos) != 3 or not campos[2].isdigit():
        raise ErroProtocolo("FORMATO")
    return validar(Quadro(campos[0], campos[1], int(campos[2])))


def quadro_de(comando: Comando) -> Quadro:
    alvo = comando.alvo.upper() if comando.alvo else SEM_ALVO
    return Quadro(_DISPOSITIVO_DA_INTENCAO[comando.intencao], alvo, comando.valor)

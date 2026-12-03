"""Assistente de automação residencial pela linha de comando.

Modos de entrada:
  --texto "acenda a luz da sala"   uma frase digitada (sem microfone)
  --audio arquivo.wav              um WAV 16 kHz mono transcrito pelo Vosk (requer --modelo-vosk)
  (nenhum)                         lê frases do teclado em loop, até uma linha vazia
Saída: --porta COM3 envia ao Arduino; sem ela, a placa é simulada.
"""
import argparse
import json
import sys
from pathlib import Path

from casa.assistente import Assistente, SimuladorPlaca
from casa.interpretador import Interpretador
from casa.rede import Rede

RAIZ = Path(__file__).resolve().parents[1]


def transporte_serial(porta: str):
    import serial  # pyserial, só necessário com hardware

    conexao = serial.Serial(porta, 9600, timeout=2)

    def enviar(linha: str) -> str:
        conexao.write(linha.encode("ascii"))
        return conexao.readline().decode("ascii", errors="replace")

    return enviar


def transcrever(caminho: Path, modelo_vosk: Path) -> str:
    import wave

    from vosk import KaldiRecognizer, Model, SetLogLevel

    SetLogLevel(-1)
    with wave.open(str(caminho)) as audio:
        reconhecedor = KaldiRecognizer(Model(str(modelo_vosk)), audio.getframerate())
        while bloco := audio.readframes(4000):
            reconhecedor.AcceptWaveform(bloco)
        return json.loads(reconhecedor.FinalResult())["text"]


def main() -> None:
    args = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    args.add_argument("--texto")
    args.add_argument("--audio", type=Path)
    args.add_argument("--modelo-vosk", type=Path)
    args.add_argument("--porta")
    opcoes = args.parse_args()

    rede = Rede.carregar(RAIZ / "modelos" / "intencoes.npz")
    limiar = json.loads((RAIZ / "modelos" / "limiar.json").read_text(encoding="utf-8"))["limiar"]
    transporte = transporte_serial(opcoes.porta) if opcoes.porta else SimuladorPlaca()
    assistente = Assistente(Interpretador(rede, limiar), transporte)

    if opcoes.audio:
        if not opcoes.modelo_vosk:
            sys.exit("--audio precisa de --modelo-vosk")
        frases = [transcrever(opcoes.audio, opcoes.modelo_vosk)]
        print(f"Ouvi: {frases[0]}")
    elif opcoes.texto:
        frases = [opcoes.texto]
    else:
        frases = iter(lambda: input("Você: ").strip(), "")
    for frase in frases:
        print(f"Assistente: {assistente.responder(frase)}")


if __name__ == "__main__":
    main()

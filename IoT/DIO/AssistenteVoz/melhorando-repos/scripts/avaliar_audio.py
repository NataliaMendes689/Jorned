"""Avaliação ponta a ponta com áudio: voz sintetizada -> Vosk offline -> interpretador.

Windows: usa a voz SAPI "Microsoft Maria Desktop" (pt-BR) para gravar cada frase em WAV 16 kHz
mono; depois transcreve com o modelo Vosk pt e interpreta. Grava resultados/audio.json.
Uso: python scripts/avaliar_audio.py --modelo-vosk CAMINHO [--pasta-wav PASTA]
"""
import argparse
import json
import subprocess
import tempfile
import wave
from pathlib import Path

from vosk import KaldiRecognizer, Model, SetLogLevel

from casa.avaliacao import FORA_AUDIO, FRASES_AUDIO, comando_confere
from casa.interpretador import Interpretador, NaoEntendi, ParametroInvalido
from casa.rede import Rede

RAIZ = Path(__file__).resolve().parents[1]


def sintetizar(frases: list[str], pasta: Path) -> list[Path]:
    caminhos = [pasta / f"{i:02d}.wav" for i in range(len(frases))]
    ps = ["Add-Type -AssemblyName System.Speech",
          "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer",
          "$s.SelectVoice('Microsoft Maria Desktop')",
          "$f = New-Object System.Speech.AudioFormat.SpeechAudioFormatInfo(16000, "
          "[System.Speech.AudioFormat.AudioBitsPerSample]::Sixteen, [System.Speech.AudioFormat.AudioChannel]::Mono)"]
    for caminho, frase in zip(caminhos, frases):
        ps.append(f"$s.SetOutputToWaveFile('{caminho}', $f); $s.Speak('{frase}')")
    ps.append("$s.Dispose()")
    subprocess.run(["powershell", "-NoProfile", "-Command", "; ".join(ps)], check=True)
    return caminhos


def transcrever(modelo: Model, caminho: Path) -> str:
    with wave.open(str(caminho)) as audio:
        reconhecedor = KaldiRecognizer(modelo, audio.getframerate())
        while bloco := audio.readframes(4000):
            reconhecedor.AcceptWaveform(bloco)
        return json.loads(reconhecedor.FinalResult())["text"]


def interpretar(interpretador: Interpretador, texto: str):
    try:
        return interpretador.interpretar(texto), "ok"
    except NaoEntendi:
        return None, "rejeitada"
    except ParametroInvalido:
        return None, "parametro"


def main() -> None:
    args = argparse.ArgumentParser(description=__doc__)
    args.add_argument("--modelo-vosk", required=True, type=Path)
    args.add_argument("--pasta-wav", type=Path)
    opcoes = args.parse_args()

    SetLogLevel(-1)
    rede = Rede.carregar(RAIZ / "modelos" / "intencoes.npz")
    limiar = json.loads((RAIZ / "modelos" / "limiar.json").read_text(encoding="utf-8"))["limiar"]
    interpretador = Interpretador(rede, limiar)
    modelo = Model(str(opcoes.modelo_vosk))
    pasta = opcoes.pasta_wav or Path(tempfile.mkdtemp(prefix="assistente-voz-"))
    pasta.mkdir(parents=True, exist_ok=True)

    frases = [f for f, *_ in FRASES_AUDIO] + list(FORA_AUDIO)
    caminhos = sintetizar(frases, pasta)
    comandos, recusas = [], []
    for caminho, (frase, intencao, alvo, valor) in zip(caminhos, FRASES_AUDIO):
        texto = transcrever(modelo, caminho)
        comando, situacao = interpretar(interpretador, texto)
        comandos.append({"falado": frase, "transcrito": texto, "situacao": situacao,
                         "correto": comando_confere(comando, intencao, alvo, valor),
                         "comando": None if comando is None else [comando.intencao, comando.alvo, comando.valor]})
    for caminho, frase in zip(caminhos[len(FRASES_AUDIO):], FORA_AUDIO):
        texto = transcrever(modelo, caminho)
        comando, situacao = interpretar(interpretador, texto)
        recusas.append({"falado": frase, "transcrito": texto, "recusada": comando is None})

    resumo = {"comandos_corretos": f"{sum(c['correto'] for c in comandos)}/{len(comandos)}",
              "fora_do_escopo_recusadas": f"{sum(r['recusada'] for r in recusas)}/{len(recusas)}",
              "voz": "Microsoft Maria Desktop (SAPI)", "asr": opcoes.modelo_vosk.name}
    saida = {"resumo": resumo, "comandos": comandos, "fora_do_escopo": recusas}
    (RAIZ / "resultados" / "audio.json").write_text(json.dumps(saida, indent=2, ensure_ascii=False) + "\n",
                                                    encoding="utf-8")
    print(json.dumps(resumo, indent=2, ensure_ascii=False))
    for c in comandos:
        if not c["correto"]:
            print("  falhou:", c)


if __name__ == "__main__":
    main()

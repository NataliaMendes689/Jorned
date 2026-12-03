"""Assistente virtual de automação residencial por comando de voz (primeira entrega).

Fluxo: microfone -> reconhecimento de fala (SpeechRecognition, motor neural do Google em pt-BR)
-> interpretação por palavras-chave -> um caractere pela serial para o Arduino
(firmware/AssistenteCasa) -> resposta falada com pyttsx3.

Sem microfone ou sem placa: use --texto para digitar os comandos e --simular para só imprimir
o que seria enviado à serial.
"""
import argparse
import unicodedata

# Caractere enviado ao Arduino para cada ação (ver firmware/AssistenteCasa/AssistenteCasa.ino).
ACOES = {
    "L": "luz ligada",
    "l": "luz desligada",
    "A": "portão abrindo",
    "F": "portão fechando",
    "V": "ventilador ligado",
    "v": "ventilador desligado",
    "S": "alarme disparado",
    "s": "alarme desligado",
}

LIGAR = ("ligar", "liga", "ligue", "acender", "acenda", "acende", "disparar", "dispare", "ativar", "ative")
DESLIGAR = ("desligar", "desliga", "desligue", "apagar", "apague", "apaga", "desativar", "desative", "parar", "pare")


def normalizar(frase):
    """Minúsculas e sem acentos, para comparar palavras-chave."""
    sem_acento = unicodedata.normalize("NFD", frase.lower())
    return "".join(c for c in sem_acento if unicodedata.category(c) != "Mn")


def interpretar(frase):
    """Devolve o caractere do comando ou None quando a frase não é entendida."""
    texto = normalizar(frase)
    palavras = texto.split()
    desligar = any(p in palavras for p in DESLIGAR)
    ligar = any(p in palavras for p in LIGAR)
    if "luz" in palavras or "lampada" in palavras:
        return "l" if desligar else "L" if ligar else None
    if "portao" in palavras:
        if "abrir" in palavras or "abra" in palavras or "abre" in palavras:
            return "A"
        if "fechar" in palavras or "feche" in palavras or "fecha" in palavras:
            return "F"
        return None
    if "ventilador" in palavras:
        return "v" if desligar else "V" if ligar else None
    if "alarme" in palavras or "sirene" in palavras:
        return "s" if desligar else "S" if ligar else None
    return None


def ouvir(reconhecedor, microfone):
    """Escuta uma frase no microfone e transcreve em português."""
    import speech_recognition as sr

    with microfone as fonte:
        reconhecedor.adjust_for_ambient_noise(fonte, duration=0.5)
        print("Ouvindo...")
        audio = reconhecedor.listen(fonte, phrase_time_limit=5)
    try:
        return reconhecedor.recognize_google(audio, language="pt-BR")
    except sr.UnknownValueError:
        return ""


def criar_voz():
    try:
        import pyttsx3

        motor = pyttsx3.init()
        return lambda texto: (motor.say(texto), motor.runAndWait())
    except Exception:  # sem sintetizador disponível: só imprime
        return lambda texto: None


def main():
    parser = argparse.ArgumentParser(description="Assistente de automação residencial por voz")
    parser.add_argument("--porta", default="COM3", help="porta serial do Arduino (ex.: COM3 ou /dev/ttyACM0)")
    parser.add_argument("--texto", action="store_true", help="digitar os comandos em vez de falar")
    parser.add_argument("--simular", action="store_true", help="não abrir a serial, só mostrar o comando")
    args = parser.parse_args()

    serial_arduino = None
    if not args.simular:
        import serial

        serial_arduino = serial.Serial(args.porta, 9600, timeout=1)

    falar = criar_voz()
    if not args.texto:
        import speech_recognition as sr

        reconhecedor, microfone = sr.Recognizer(), sr.Microphone()

    print("Assistente pronta. Diga, por exemplo: 'acenda a luz' ou 'abra o portão'. Diga 'sair' para encerrar.")
    while True:
        frase = input("> ") if args.texto else ouvir(reconhecedor, microfone)
        if not frase:
            continue
        print(f"Você disse: {frase}")
        if normalizar(frase).strip() in ("sair", "encerrar", "tchau"):
            falar("Até logo")
            break
        comando = interpretar(frase)
        if comando is None:
            print("Não entendi o comando.")
            falar("Não entendi")
            continue
        if serial_arduino:
            serial_arduino.write(comando.encode("ascii"))
        print(f"Enviado '{comando}': {ACOES[comando]}")
        falar(ACOES[comando])


if __name__ == "__main__":
    main()

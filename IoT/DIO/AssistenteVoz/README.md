# Automação Residencial por Comando de Voz em Python — DIO

![Assistente de voz](../../../docs/capas/53-assistente-voz.png)

Resolução do desafio **Automação por comando de voz em Python** da DIO: um assistente virtual para automação residencial que usa redes neurais para interpretar comandos de voz e um Arduino para acionar lâmpadas, motores e sirenes.

> O enunciado completo da DIO vem num `.docx` que não estava disponível. A solução segue a descrição pública do desafio: assistente virtual, interpretação de voz por redes neurais, Arduino, motores, lâmpadas e sirenes.

## Desafio proposto

- [x] **Assistente virtual em Python** que ouve um comando, executa e responde falando.
- [x] **Rede neural na interpretação de voz.** A primeira entrega usa o reconhecimento de fala neural do Google. A evolução transcreve offline com o Vosk e classifica a intenção com uma rede neural própria.
- [x] **Arduino acionando os dispositivos da casa:**
  - lâmpada por relé
  - portão com servo motor
  - ventilador com motor DC por PWM
  - sirene com buzzer de dois tons
- [x] **Comunicação serial** entre o computador e a placa.

## Estrutura

- [`DesafioAssistenteVoz/`](DesafioAssistenteVoz/): **primeira entrega, fiel ao enunciado.**
  - [`assistente.py`](DesafioAssistenteVoz/assistente.py):
    - Escuta o microfone com `SpeechRecognition` e transcreve com `recognize_google` em pt-BR.
    - Interpreta a frase por palavras-chave e envia um caractere pela serial (`L`/`l` luz, `A`/`F` portão, `V`/`v` ventilador, `S`/`s` sirene).
    - Responde em voz com `pyttsx3`.
    - Opções: `--texto` para digitar em vez de falar e `--simular` para rodar sem a placa.
  - [`firmware/AssistenteCasa/AssistenteCasa.ino`](DesafioAssistenteVoz/firmware/AssistenteCasa/AssistenteCasa.ino): lê o caractere e aciona as saídas.
- [`melhorando-repos/`](melhorando-repos/): **interpretação neural offline e protocolo confiável.**
  - **Rede neural própria:** uma MLP em NumPy classifica 10 intenções e tem uma classe para frases fora do escopo. Os parâmetros (cômodo, velocidade) saem por regras. Comandos com cômodo: "acenda a luz do quarto", "ventilador na velocidade três".
  - **Transcrição offline** com o Vosk. Na avaliação ponta a ponta com voz sintetizada, **20 de 20 comandos** foram executados certos e **5 de 5** frases fora do escopo foram recusadas.
  - **Protocolo serial com CRC-8** (`$LUZ,SALA,1*A4`), implementado igual em Python e em C. O firmware responde com OK, ERR ou o status da casa.
  - **Firmware em biblioteca C99** testada no computador:
    - curso do servo sem bloquear o loop
    - desligamento automático da sirene
    - tolerância ao estouro do `millis()`
    - 40 vetores de teste gerados pelo simulador Python
  - 62 testes pytest com 100% de cobertura de linhas e branches, mais 9 testes C com sanitizers.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Circuito

| Dispositivo | Primeira entrega | `melhorando-repos` |
|---|---|---|
| Lâmpadas (módulo relé) | 1 lâmpada no pino 8 | sala, quarto, cozinha e garagem nos pinos 2, 3, 4 e 8 |
| Portão (servo SG90) | pino 9, 0° ou 90° na hora | pino 9, 1° a cada 20 ms; inverte no meio do curso |
| Ventilador (motor DC + transistor NPN + diodo de roda livre) | pino 5, PWM fixo | pino 5, velocidades 0 a 3 |
| Sirene (buzzer) | pino 7, dois tons | pino 7, dois tons, desliga sozinha após 60 s |

O motor e o servo precisam de fonte própria com GND comum ao Arduino. A porta USB não aguenta a corrente de partida.

## Execução

```powershell
# Primeira entrega (microfone + placa em COM3, ou --texto --simular sem hardware)
cd DesafioAssistenteVoz
python -m pip install -r requirements.txt
python assistente.py --texto --simular

# Evolução
cd ..\melhorando-repos
python -m pip install -e .[voz,dev]
python -m pytest                                 # 62 testes, 100% de cobertura
python scripts/assistente.py --texto "acenda a luz da sala"
python scripts/treinar_modelo.py                 # retreina e recalibra o limiar
python scripts/avaliar_audio.py --modelo-vosk C:\caminho\vosk-model-small-pt-0.3
cd firmware; make test coverage                  # testes C (gcc)
```

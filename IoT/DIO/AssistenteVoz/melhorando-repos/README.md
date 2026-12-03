# Assistente de Voz — `melhorando-repos`

A [primeira entrega](../DesafioAssistenteVoz/) tem três fragilidades:

- **Depende da internet** para transcrever.
- **Entende só as palavras-chave previstas.** "Levante o portão" e "qual o estado da casa" ficam sem resposta.
- **Manda um caractere solto pela serial.** Um byte corrompido aciona outro dispositivo, e o computador nunca sabe se a placa obedeceu.

Esta versão ataca as três.

```mermaid
flowchart LR
    Voz --> Vosk["Vosk offline<br/>pt-BR"]
    Vosk --> Texto["normalizar<br/>acentos, números"]
    Texto --> Rede["MLP NumPy<br/>11 classes"]
    Rede -->|"FORA ou < limiar"| Repetir["Não entendi"]
    Rede --> Parametros["cômodo, velocidade"]
    Parametros --> Quadro["$LUZ,SALA,1*A4"]
    Quadro -->|serial| Placa["casa_protocolo.c"]
    Placa -->|"$OK / $ERR / $ST"| Fala["resposta falada"]
```

## Interpretação neural (`src/casa/`)

- **Entrada da rede:**
  - Cada frase vira um vetor de 1024 posições por *hashing*.
  - Os n-gramas usados são palavras, pares de palavras e trigramas de caracteres.
  - Os trigramas deixam a rede tolerante a erros de transcrição ("acende" e "acenda" compartilham quase tudo).
- **Rede:** MLP com uma camada oculta ReLU de 32 neurônios e saída softmax.
  - Treino com Adam, regularização L2 e parada antecipada pela perda de validação.
  - Tudo em NumPy, sem framework, e determinístico pela semente.
  - O treino leva cerca de 2 s.
- **Dados sintéticos:** combinações de verbos, objetos, cômodos, prefixos ("assistente", "por favor") e sufixos.
- **Formulações inéditas:** cada intenção reserva formulações com verbos que nunca aparecem no treino ("levante" é de treino, "libera" é inédito). Elas medem a generalização de verdade.
- **Rejeição em duas camadas:**
  1. Uma classe `FORA` aprende com frases que não são comandos ("que horas são").
  2. Um limiar de confiança é calibrado em outras 20 frases para falsa aceitação de no máximo 5%.
  3. O teste usa um terceiro grupo de 20 frases, sem sobreposição.
- **Regra sobre a rede:** se a rede escolhe qualquer intenção de ventilador e a frase tem número, vira ajuste de velocidade.
  - Sem isso, "ajusta o ventilador **para** 2" virava *desligar*.
  - A rede aprendeu "para" como o verbo parar, e aqui ele é preposição.

### Resultados ([`resultados/metricas.json`](resultados/metricas.json))

| | Regras da primeira entrega | Rede neural |
|---|:-:|:-:|
| Teste (126 frases) | 46% certas, 54% sem resposta | **100%** certas |
| Formulações inéditas (202 frases) | 21% certas, 79% sem resposta | **83%** certas, 9% recusadas, 8% erradas |
| Frases fora do escopo aceitas | 0 de 20 | **0 de 20** |

As regras nunca executam o comando errado, porque recusam tudo o que não conhecem. A rede entende muito mais, mas pode errar a **polaridade** com um verbo nunca visto. Dez dos 16 erros nas inéditas são "clareia a iluminação" lido como *apagar*. Um verbo novo não traz sinal de ligar ou desligar, e o resto da frase é igual nos dois casos.

### Avaliação com áudio ([`resultados/audio.json`](resultados/audio.json))

[`scripts/avaliar_audio.py`](scripts/avaliar_audio.py) faz o caminho completo:

1. Sintetiza 25 frases com a voz pt-BR do Windows (SAPI "Maria").
2. Transcreve cada uma com o modelo Vosk `small-pt`.
3. Interpreta a transcrição e compara intenção, cômodo e valor.

**Resultado:**

- 20 de 20 comandos foram executados corretamente.
- As 5 frases fora do escopo foram recusadas.

Numa rodada anterior, o Vosk ouviu "silêncio a sirene" e o assistente pediu para repetir. É a falha segura que o limiar garante.

## Protocolo serial

```
computador -> placa   $LUZ,SALA,1*A4
placa -> computador   $OK,LUZ,SALA,1*4F    |  $ERR,CRC*..  |  $ST,1010,F,2,0*..
```

- **Formato:** cada linha tem `$`, campos separados por vírgula, `*` e o CRC-8 (polinômio 0x07) do conteúdo em hexadecimal.
- **Recusas:** a placa recusa linha sem moldura, CRC errado, dispositivo, cômodo ou valor inválido e linha com mais de 32 bytes. O código do erro volta ao computador e vira frase falada.
- **Status:** a resposta traz as luzes acesas por cômodo, o portão (fechado, aberto ou em movimento), a velocidade do ventilador e o alarme.

## Firmware (`firmware/`)

[`casa_protocolo.c`](firmware/AssistenteCasa/src/casa_protocolo.c) concentra todas as decisões da placa e não usa nenhuma API do Arduino. O [sketch](firmware/AssistenteCasa/AssistenteCasa.ino) só lê bytes e escreve nos pinos.

- **Portão:** o servo anda 1° a cada 20 ms sem `delay()`. Um "feche" no meio do curso inverte o sentido dali mesmo.
- **Sirene:** alterna 880 e 660 Hz e desliga sozinha após 60 s. Religar não reinicia o prazo.
- **Tempo:** todas as contas usam diferença sem sinal, então o estouro do `millis()` (49 dias) não trava o portão.

### Paridade Python ↔ C

[`casa/assistente.py`](src/casa/assistente.py) traz o `SimuladorPlaca`, que é a referência executável do firmware:

1. [`scripts/gerar_vetores.py`](scripts/gerar_vetores.py) grava 40 pares de entrada e resposta em [`firmware/test/vetores.h`](firmware/test/vetores.h). São comandos válidos, todos os códigos de erro, CRC minúsculo, `\r\n`, UTF-8 e valor `0001`.
2. O teste C exige do firmware a mesma resposta, byte a byte.
3. Um teste pytest falha se o cabeçalho estiver desatualizado. Assim, mudar o protocolo de um lado só quebra o build.

## Testes

| | Ferramenta | Cobertura |
|---|---|---|
| `src/casa/` | 62 testes pytest | 100% de linhas e branches |
| `firmware/` | 9 testes C, 73 verificações, ASan + UBSan, `-Wconversion -Werror` | 100% de linhas (gcov) |
| Sketches | `arduino/compile-sketches` para o Uno | — |

Os testes não precisam de microfone, Vosk nem placa: a rede treinada vai em [`modelos/`](modelos/) (128 KB).

```powershell
python -m pip install -e .[dev]
python -m pytest
cd firmware; make test coverage
```

## Lição registrada

O primeiro treino deu 100% no teste com vazamento: a mesma frase aparecia no treino e no teste.

- **Causa:** `exemplos()` usava um único gerador aleatório para embaralhar a divisão e para sortear prefixos e sufixos.
- **Por que vazava:** cada conjunto sorteia um número diferente de prefixos, então o embaralhamento da segunda intenção em diante saía diferente em cada conjunto.
- **Como apareceu:** o teste `test_conjuntos_nao_se_sobrepoem` pegou o problema.
- **Correção:** a divisão agora tem um gerador próprio.

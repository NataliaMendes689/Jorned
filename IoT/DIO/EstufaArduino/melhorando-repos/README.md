# Estufa controlada com lógica testável — `melhorando-repos`

Evolução da [primeira entrega](../DesafioEstufa/). As regras do desafio continuam as mesmas, mas a decisão sai do `loop()` e vai para uma biblioteca em C99 sem dependência do Arduino. Assim ela é testada num computador comum e compilada para a placa sem mudanças.

```mermaid
flowchart LR
    Sensor["TMP36 em A0"] --> Sketch["EstufaControlada.ino<br/>lê pinos e aplica saídas"]
    Sketch --> Lib["src/estufa_controle.c<br/>média móvel, histerese, falha segura"]
    Lib --> Sketch
    Sketch --> Saidas["Ventilador (9), LED (12), buzina (7)"]
    Tests["test/test_estufa_controle.c<br/>gcc + sanitizers"] --> Lib
```

## Evoluções aplicadas

| Primeira entrega (`DesafioEstufa/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Regras dentro do `loop()` | Função pura `estufa_atualizar()` que recebe a leitura do ADC e devolve as saídas |
| Uma leitura por vez | Média móvel de 5 amostras, então um ruído isolado não dispara o alarme |
| Ventilador liga e desliga sem parar perto de 30 °C | Histerese: liga a partir de 30 °C e só desliga abaixo de 28 °C; alarme acima de 50 °C, que só limpa em 48 °C ou menos |
| Fio solto ou em curto vira temperatura absurda | Leitura fora da faixa do TMP36 entra em **falha segura**: ventilador ligado, LED aceso e bipe duplo diferente do alarme |
| Buzina contínua e `delay(500)` travando o programa | Buzina intermitente calculada com `millis()`, sem bloquear a leitura e segura no estouro do contador |
| Saída de texto livre | Log em CSV no Monitor Serial (`tempo_ms,temperatura_c,modo,...`) |
| Limites fixos no código | `EstufaLimites` configurável, com validação que rejeita valores inconsistentes |
| Sem testes | 21 testes com 136 verificações, compilados com `-Wall -Wextra -Werror -Wconversion` e AddressSanitizer + UndefinedBehaviorSanitizer, com 100% de cobertura de linhas e branches |
| — | CI compila os dois sketches para o Arduino Uno com a action oficial do Arduino |

## Como testar

```powershell
# com gcc instalado
make test
make coverage

# ou com Docker
docker run --rm -v "${PWD}:/w" -w /w gcc:14 make test coverage
```

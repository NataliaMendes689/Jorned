# Estufa de Hortaliças com Arduino — DIO Circuitos Eletrônicos IoT

Resolução do desafio de projeto **Projeto de Circuitos Eletrônicos** da DIO: um circuito para o simulador TinkerCad que controla uma estufa de hortaliças com Arduino Uno.

## Requisitos do desafio

1. Fazer a leitura da temperatura.
2. Acionar o motor do ventilador quando a temperatura for **igual ou maior que 30 °C**.
3. Acionar um **LED vermelho e uma buzina** quando a temperatura **ultrapassar 50 °C**, avisando uma situação de emergência.
4. Programar tudo em linguagem C na placa Arduino.

## Estrutura

- [`DesafioEstufa/DesafioEstufa.ino`](DesafioEstufa/DesafioEstufa.ino): **primeira entrega, fiel ao enunciado.** Lê o TMP36, liga o ventilador a partir de 30 °C e liga o LED e a buzina acima de 50 °C, com a temperatura impressa no Monitor Serial a cada meio segundo.

## Ligações no TinkerCad

| Componente | Pino do Arduino | Observação |
|---|---|---|
| Sensor de temperatura TMP36 | A0 (sinal), 5V, GND | Mesmo arranjo da figura do enunciado |
| Buzina (piezo) | 7 e GND | Acionada com `tone()` a 1 kHz |
| LED vermelho | 12, com resistor de 220 Ω até o GND | |
| Motor CC do ventilador | 9, por um transistor NPN | Base do transistor com resistor de 1 kΩ, motor entre 5V e o coletor, emissor no GND e diodo 1N4007 em paralelo com o motor |

O motor não vai direto no pino porque consome mais corrente do que um pino do Arduino fornece. O transistor faz o chaveamento, e o diodo protege o circuito do pico de tensão quando o motor desliga.

## Conversão do TMP36

O TMP36 entrega 10 mV por °C com 500 mV de deslocamento. Com referência de 5 V e ADC de 10 bits:

```text
tensão = leitura × 5,0 / 1023
temperatura = (tensão − 0,5) × 100
```

## Como simular

1. Crie um circuito no [TinkerCad](https://www.tinkercad.com/) com os componentes da tabela.
2. Em **Código**, escolha o modo texto e cole o conteúdo de `DesafioEstufa.ino`.
3. Inicie a simulação, clique no TMP36 e arraste o controle de temperatura: o ventilador gira a partir de 30 °C, e o LED e a buzina disparam acima de 50 °C.

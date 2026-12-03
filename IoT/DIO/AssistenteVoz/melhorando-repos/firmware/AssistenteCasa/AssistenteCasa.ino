// Voice assistant board: lights on pins 2, 3, 4 and 8 (relay module), gate servo on pin 9,
// fan driver (NPN + flyback diode) PWM on pin 5 and buzzer on pin 7.
// Every decision lives in src/casa_protocolo.c; this file only moves bytes and pins.
#include <Servo.h>
#include "src/casa_protocolo.h"

const uint8_t PINOS_LUZ[CASA_NUM_COMODOS] = {2, 3, 4, 8};
const uint8_t PINO_VENTILADOR = 5;
const uint8_t PINO_BUZINA = 7;
const uint8_t PINO_SERVO = 9;

CasaEstado estado;
Servo servoPortao;
char linha[CASA_TAM_LINHA + 1];
size_t comprimento = 0;
bool estourou = false;
char resposta[CASA_TAM_RESPOSTA];
unsigned int tomAtual = 0;
int anguloAtual = -1;

void setup() {
  for (uint8_t i = 0; i < CASA_NUM_COMODOS; i++) {
    pinMode(PINOS_LUZ[i], OUTPUT);
  }
  pinMode(PINO_VENTILADOR, OUTPUT);
  pinMode(PINO_BUZINA, OUTPUT);
  servoPortao.attach(PINO_SERVO);
  casa_iniciar(&estado);
  Serial.begin(9600);
}

void lerSerial(unsigned long agora) {
  while (Serial.available() > 0) {
    char c = (char)Serial.read();
    if (c == '\r') {
      continue;
    }
    if (c != '\n') {
      if (comprimento < CASA_TAM_LINHA) {
        linha[comprimento++] = c;
      } else {
        estourou = true;
      }
      continue;
    }
    // An overflowed line is answered as an empty one, which the library rejects with ERR,FORMATO.
    size_t n = casa_processar(&estado, linha, estourou ? 0 : comprimento, agora, resposta, sizeof resposta);
    Serial.write((const uint8_t *)resposta, n);
    comprimento = 0;
    estourou = false;
  }
}

void aplicarSaidas(unsigned long agora) {
  for (uint8_t i = 0; i < CASA_NUM_COMODOS; i++) {
    digitalWrite(PINOS_LUZ[i], estado.luzes[i] ? HIGH : LOW);
  }
  analogWrite(PINO_VENTILADOR, casa_pwm_ventilador(estado.ventilador));
  if (estado.angulo != anguloAtual) {
    anguloAtual = estado.angulo;
    servoPortao.write(anguloAtual);
  }
  unsigned int tom = casa_sirene_hz(&estado, agora);
  if (tom != tomAtual) {
    tomAtual = tom;
    if (tom) {
      tone(PINO_BUZINA, tom);
    } else {
      noTone(PINO_BUZINA);
    }
  }
}

void loop() {
  unsigned long agora = millis();
  lerSerial(agora);
  casa_avancar(&estado, agora);
  aplicarSaidas(agora);
}

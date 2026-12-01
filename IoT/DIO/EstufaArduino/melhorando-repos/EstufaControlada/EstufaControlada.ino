// Greenhouse controller: TMP36 on A0, fan driver (NPN + flyback diode) on pin 9,
// red LED on pin 12 and buzzer on pin 7. All decisions live in src/estufa_controle.c.
#include "src/estufa_controle.h"

const int PINO_SENSOR = A0;
const int PINO_BUZINA = 7;
const int PINO_MOTOR = 9;
const int PINO_LED = 12;
const float REFERENCIA_VOLTS = 5.0;
const unsigned long INTERVALO_LEITURA_MS = 250;
const unsigned int FREQUENCIA_BUZINA_HZ = 1000;

EstufaControle controle;
EstufaSaidas saidas;
unsigned long ultimaLeitura = 0;
bool buzinaLigada = false;

void setup() {
  pinMode(PINO_MOTOR, OUTPUT);
  pinMode(PINO_LED, OUTPUT);
  pinMode(PINO_BUZINA, OUTPUT);
  Serial.begin(9600);
  estufa_iniciar(&controle, estufa_limites_padrao());
  saidas = estufa_atualizar(&controle, analogRead(PINO_SENSOR), REFERENCIA_VOLTS);
  Serial.println(F("tempo_ms,temperatura_c,modo,ventilador,led,buzina"));
}

void aplicarBuzina(unsigned long agora) {
  bool soar = saidas.buzina && estufa_buzina_soando(saidas.modo, agora);
  if (soar && !buzinaLigada) {
    tone(PINO_BUZINA, FREQUENCIA_BUZINA_HZ);
  } else if (!soar && buzinaLigada) {
    noTone(PINO_BUZINA);
  }
  buzinaLigada = soar;
}

void loop() {
  unsigned long agora = millis();

  if (agora - ultimaLeitura >= INTERVALO_LEITURA_MS) {
    ultimaLeitura = agora;
    saidas = estufa_atualizar(&controle, analogRead(PINO_SENSOR), REFERENCIA_VOLTS);
    digitalWrite(PINO_MOTOR, saidas.ventilador ? HIGH : LOW);
    digitalWrite(PINO_LED, saidas.led ? HIGH : LOW);

    Serial.print(agora);
    Serial.print(',');
    Serial.print(saidas.temperatura_c, 1);
    Serial.print(',');
    Serial.print(estufa_modo_nome(saidas.modo));
    Serial.print(',');
    Serial.print(saidas.ventilador);
    Serial.print(',');
    Serial.print(saidas.led);
    Serial.print(',');
    Serial.println(saidas.buzina);
  }

  aplicarBuzina(agora);
}

// Atuadores da casa comandados por um caractere recebido pela serial (9600 baud):
// L/l = lâmpada (relé), A/F = portão (servo), V/v = ventilador (motor CC via transistor),
// S/s = sirene (buzzer). Cada comando responde uma linha de confirmação.
#include <Servo.h>

const int PINO_RELE_LUZ = 8;
const int PINO_SERVO_PORTAO = 9;
const int PINO_MOTOR_VENTILADOR = 5;
const int PINO_SIRENE = 7;

const int PORTAO_FECHADO = 0;
const int PORTAO_ABERTO = 90;

Servo portao;
bool sireneLigada = false;

void setup() {
  Serial.begin(9600);
  pinMode(PINO_RELE_LUZ, OUTPUT);
  pinMode(PINO_MOTOR_VENTILADOR, OUTPUT);
  pinMode(PINO_SIRENE, OUTPUT);
  portao.attach(PINO_SERVO_PORTAO);
  portao.write(PORTAO_FECHADO);
  Serial.println("Casa pronta");
}

void loop() {
  if (Serial.available() > 0) {
    char comando = Serial.read();
    switch (comando) {
      case 'L': digitalWrite(PINO_RELE_LUZ, HIGH); Serial.println("Luz ligada"); break;
      case 'l': digitalWrite(PINO_RELE_LUZ, LOW); Serial.println("Luz desligada"); break;
      case 'A': portao.write(PORTAO_ABERTO); Serial.println("Portao aberto"); break;
      case 'F': portao.write(PORTAO_FECHADO); Serial.println("Portao fechado"); break;
      case 'V': analogWrite(PINO_MOTOR_VENTILADOR, 200); Serial.println("Ventilador ligado"); break;
      case 'v': analogWrite(PINO_MOTOR_VENTILADOR, 0); Serial.println("Ventilador desligado"); break;
      case 'S': sireneLigada = true; Serial.println("Sirene ligada"); break;
      case 's': sireneLigada = false; noTone(PINO_SIRENE); Serial.println("Sirene desligada"); break;
      default: break;
    }
  }

  // Sirene de dois tons enquanto estiver ligada.
  if (sireneLigada) {
    tone(PINO_SIRENE, (millis() / 400) % 2 == 0 ? 880 : 660);
  }
}

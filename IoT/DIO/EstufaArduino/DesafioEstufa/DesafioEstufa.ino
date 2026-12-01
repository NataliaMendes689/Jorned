// Estufa de hortalicas: TMP36 no A0, ventilador (via transistor) no pino 9,
// LED vermelho no pino 12 e buzina no pino 7.

const int PINO_SENSOR = A0;
const int PINO_BUZINA = 7;
const int PINO_MOTOR = 9;
const int PINO_LED = 12;

const float TEMPERATURA_VENTILADOR = 30.0;
const float TEMPERATURA_EMERGENCIA = 50.0;

void setup() {
  pinMode(PINO_MOTOR, OUTPUT);
  pinMode(PINO_LED, OUTPUT);
  pinMode(PINO_BUZINA, OUTPUT);
  Serial.begin(9600);
}

float lerTemperatura() {
  int leitura = analogRead(PINO_SENSOR);
  float tensao = leitura * 5.0 / 1023.0;
  return (tensao - 0.5) * 100.0;
}

void loop() {
  float temperatura = lerTemperatura();

  if (temperatura >= TEMPERATURA_VENTILADOR) {
    digitalWrite(PINO_MOTOR, HIGH);
  } else {
    digitalWrite(PINO_MOTOR, LOW);
  }

  if (temperatura > TEMPERATURA_EMERGENCIA) {
    digitalWrite(PINO_LED, HIGH);
    tone(PINO_BUZINA, 1000);
  } else {
    digitalWrite(PINO_LED, LOW);
    noTone(PINO_BUZINA);
  }

  Serial.print("Temperatura: ");
  Serial.print(temperatura);
  Serial.println(" C");

  delay(500);
}

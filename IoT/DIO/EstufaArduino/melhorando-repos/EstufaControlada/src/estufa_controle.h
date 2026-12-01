#ifndef ESTUFA_CONTROLE_H
#define ESTUFA_CONTROLE_H

/*
 * Greenhouse control logic, free of any Arduino dependency so it compiles and is
 * unit-tested on a regular PC. The sketch only reads pins, calls estufa_atualizar()
 * and writes the resulting outputs.
 */

#include <stdbool.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

#define ESTUFA_JANELA_MEDIA 5

typedef struct {
    float ventilador_liga_c;     /* fan turns on at or above this temperature */
    float ventilador_desliga_c;  /* fan turns off below this (hysteresis) */
    float emergencia_liga_c;     /* alarm turns on strictly above this temperature */
    float emergencia_desliga_c;  /* alarm turns off at or below this (hysteresis) */
} EstufaLimites;

typedef enum {
    ESTUFA_NORMAL = 0,
    ESTUFA_VENTILANDO,
    ESTUFA_EMERGENCIA,
    ESTUFA_FALHA_SENSOR
} EstufaModo;

typedef struct {
    bool ventilador;
    bool led;
    bool buzina;
    EstufaModo modo;
    float temperatura_c; /* filtered temperature used for the decision */
} EstufaSaidas;

typedef struct {
    EstufaLimites limites;
    float amostras[ESTUFA_JANELA_MEDIA];
    uint8_t quantidade;
    uint8_t proxima;
    bool ventilador;
    bool emergencia;
} EstufaControle;

/* Limits from the challenge: fan at >= 30 C, emergency above 50 C, 2 C hysteresis. */
EstufaLimites estufa_limites_padrao(void);

/* Returns false (and leaves the controller untouched) when the limits are inconsistent. */
bool estufa_iniciar(EstufaControle *controle, EstufaLimites limites);

/* Converts a 10-bit ADC reading of a TMP36 to Celsius: 10 mV/C with a 500 mV offset. */
float tmp36_para_celsius(int leitura_adc, float referencia_volts);

/* True when the raw reading cannot come from a working TMP36 (open or shorted wire). */
bool tmp36_leitura_invalida(int leitura_adc);

/* Feeds one raw ADC reading and returns the outputs to apply. */
EstufaSaidas estufa_atualizar(EstufaControle *controle, int leitura_adc, float referencia_volts);

/* Buzzer cadence: 500 ms on / 500 ms off in emergency, two short beeps per second on sensor fault. */
bool estufa_buzina_soando(EstufaModo modo, uint32_t agora_ms);

const char *estufa_modo_nome(EstufaModo modo);

#ifdef __cplusplus
}
#endif

#endif

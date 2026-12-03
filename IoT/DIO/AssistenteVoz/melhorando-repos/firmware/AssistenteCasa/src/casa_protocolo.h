/*
 * Home automation board logic, free of Arduino APIs so it runs in host unit tests.
 *
 * Line protocol (same as src/casa/protocolo.py):
 *   command  $DEVICE,TARGET,VALUE*CC     e.g. $LUZ,SALA,1*CC
 *   replies  $OK,DEVICE,TARGET,VALUE*CC | $ERR,CODE*CC | $ST,LIGHTS,GATE,FAN,ALARM*CC
 * CC is CRC-8 (poly 0x07, init 0) over the text between '$' and '*', as two uppercase hex digits.
 * Error codes are checked in this order: FORMATO, CRC, DISPOSITIVO, ALVO, VALOR.
 */
#ifndef CASA_PROTOCOLO_H
#define CASA_PROTOCOLO_H

#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

#define CASA_NUM_COMODOS 4
#define CASA_TAM_LINHA 32          /* bytes per line without the newline */
#define CASA_TAM_RESPOSTA 40       /* enough for the longest reply plus "\n\0" */
#define CASA_PORTAO_ABERTO_GRAUS 90
#define CASA_PORTAO_PASSO_MS 20    /* servo moves one degree per step: about 1.8 s end to end */
#define CASA_ALARME_MAXIMO_MS 60000UL
#define CASA_SIRENE_MEIO_CICLO_MS 400

extern const char *const CASA_COMODOS[CASA_NUM_COMODOS];

typedef enum { PORTAO_FECHADO, PORTAO_ABRINDO, PORTAO_ABERTO, PORTAO_FECHANDO } CasaPortao;

typedef struct {
    uint8_t luzes[CASA_NUM_COMODOS];
    CasaPortao portao;
    uint8_t angulo;              /* servo angle, 0 = closed */
    uint32_t ultimo_passo_ms;
    uint8_t ventilador;          /* level 0..3 */
    uint8_t alarme;
    uint32_t alarme_desde_ms;
} CasaEstado;

uint8_t casa_crc8(const char *dados, size_t tamanho);

void casa_iniciar(CasaEstado *estado);

/*
 * Handles one received line (without the newline) and writes the framed reply, newline
 * included, into `resposta`. Returns the reply length, or 0 when `tamanho` is too small.
 */
size_t casa_processar(CasaEstado *estado, const char *linha, size_t comprimento, uint32_t agora_ms,
                      char *resposta, size_t tamanho);

/* Advances the gate travel and turns the alarm off after CASA_ALARME_MAXIMO_MS. Wrap-safe. */
void casa_avancar(CasaEstado *estado, uint32_t agora_ms);

/* PWM duty for a fan level; level 1 starts above the motor stall point. */
uint8_t casa_pwm_ventilador(uint8_t nivel);

/* Siren tone in Hz at this instant, alternating two pitches, or 0 when silent. */
unsigned int casa_sirene_hz(const CasaEstado *estado, uint32_t agora_ms);

#ifdef __cplusplus
}
#endif

#endif

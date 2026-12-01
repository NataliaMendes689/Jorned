#include "estufa_controle.h"

#include <stddef.h>

#define TMP36_MIN_VALIDA 20   /* about -40 C, the sensor's lower limit */
#define TMP36_MAX_VALIDA 1003 /* above 4.9 V: the sensor cannot output this */

EstufaLimites estufa_limites_padrao(void) {
    EstufaLimites limites = {30.0f, 28.0f, 50.0f, 48.0f};
    return limites;
}

bool estufa_iniciar(EstufaControle *controle, EstufaLimites limites) {
    if (controle == NULL ||
        limites.ventilador_desliga_c >= limites.ventilador_liga_c ||
        limites.emergencia_desliga_c >= limites.emergencia_liga_c ||
        limites.emergencia_liga_c <= limites.ventilador_liga_c) {
        return false;
    }
    controle->limites = limites;
    controle->quantidade = 0;
    controle->proxima = 0;
    controle->ventilador = false;
    controle->emergencia = false;
    for (size_t i = 0; i < ESTUFA_JANELA_MEDIA; i++) {
        controle->amostras[i] = 0.0f;
    }
    return true;
}

float tmp36_para_celsius(int leitura_adc, float referencia_volts) {
    float volts = (float)leitura_adc * referencia_volts / 1023.0f;
    return (volts - 0.5f) * 100.0f;
}

bool tmp36_leitura_invalida(int leitura_adc) {
    return leitura_adc < TMP36_MIN_VALIDA || leitura_adc > TMP36_MAX_VALIDA;
}

static float media(const EstufaControle *controle) {
    float soma = 0.0f;
    for (uint8_t i = 0; i < controle->quantidade; i++) {
        soma += controle->amostras[i];
    }
    return soma / (float)controle->quantidade;
}

EstufaSaidas estufa_atualizar(EstufaControle *controle, int leitura_adc, float referencia_volts) {
    EstufaSaidas saidas = {false, false, false, ESTUFA_NORMAL, 0.0f};

    if (tmp36_leitura_invalida(leitura_adc)) {
        /* Fail safe: without a trustworthy reading, keep air moving and warn the operator. */
        saidas.ventilador = true;
        saidas.led = true;
        saidas.buzina = true;
        saidas.modo = ESTUFA_FALHA_SENSOR;
        return saidas;
    }

    controle->amostras[controle->proxima] = tmp36_para_celsius(leitura_adc, referencia_volts);
    controle->proxima = (uint8_t)((controle->proxima + 1) % ESTUFA_JANELA_MEDIA);
    if (controle->quantidade < ESTUFA_JANELA_MEDIA) {
        controle->quantidade++;
    }

    float temperatura = media(controle);
    const EstufaLimites *l = &controle->limites;

    if (temperatura >= l->ventilador_liga_c) {
        controle->ventilador = true;
    } else if (temperatura < l->ventilador_desliga_c) {
        controle->ventilador = false;
    }

    if (temperatura > l->emergencia_liga_c) {
        controle->emergencia = true;
    } else if (temperatura <= l->emergencia_desliga_c) {
        controle->emergencia = false;
    }

    saidas.temperatura_c = temperatura;
    saidas.ventilador = controle->ventilador || controle->emergencia;
    saidas.led = controle->emergencia;
    saidas.buzina = controle->emergencia;
    saidas.modo = controle->emergencia ? ESTUFA_EMERGENCIA
                : controle->ventilador ? ESTUFA_VENTILANDO
                                       : ESTUFA_NORMAL;
    return saidas;
}

bool estufa_buzina_soando(EstufaModo modo, uint32_t agora_ms) {
    uint32_t fase = agora_ms % 1000u;
    switch (modo) {
    case ESTUFA_EMERGENCIA:
        return fase < 500u;
    case ESTUFA_FALHA_SENSOR:
        return fase < 100u || (fase >= 200u && fase < 300u);
    default:
        return false;
    }
}

const char *estufa_modo_nome(EstufaModo modo) {
    switch (modo) {
    case ESTUFA_NORMAL:
        return "NORMAL";
    case ESTUFA_VENTILANDO:
        return "VENTILANDO";
    case ESTUFA_EMERGENCIA:
        return "EMERGENCIA";
    case ESTUFA_FALHA_SENSOR:
        return "FALHA_SENSOR";
    }
    return "DESCONHECIDO";
}

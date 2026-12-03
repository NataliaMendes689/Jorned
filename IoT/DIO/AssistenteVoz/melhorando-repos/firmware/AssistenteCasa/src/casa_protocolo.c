#include "casa_protocolo.h"

#include <string.h>

const char *const CASA_COMODOS[CASA_NUM_COMODOS] = {"SALA", "QUARTO", "COZINHA", "GARAGEM"};

static const char HEX[] = "0123456789ABCDEF";
static const uint8_t PWM_NIVEIS[] = {0, 140, 190, 255};

typedef enum { DISP_LUZ, DISP_PORTAO, DISP_VENT, DISP_ALARME, DISP_STATUS, DISP_INVALIDO } Dispositivo;

static const struct {
    const char *nome;
    uint8_t maximo;
} DISPOSITIVOS[] = {{"LUZ", 1}, {"PORTAO", 1}, {"VENT", 3}, {"ALARME", 1}, {"STATUS", 0}};

uint8_t casa_crc8(const char *dados, size_t tamanho) {
    uint8_t crc = 0;
    for (size_t i = 0; i < tamanho; i++) {
        crc = (uint8_t)(crc ^ (uint8_t)dados[i]);
        for (int bit = 0; bit < 8; bit++) {
            crc = (crc & 0x80u) ? (uint8_t)(((unsigned)crc << 1) ^ 0x07u) : (uint8_t)((unsigned)crc << 1);
        }
    }
    return crc;
}

void casa_iniciar(CasaEstado *estado) {
    memset(estado, 0, sizeof *estado);
    estado->portao = PORTAO_FECHADO;
}

/* Writes "$<conteudo>*CC\n" and returns its length, or 0 if it does not fit. */
static size_t empacotar(const char *conteudo, char *saida, size_t tamanho) {
    size_t n = strlen(conteudo);
    if (n + 6 > tamanho) {
        return 0;
    }
    uint8_t crc = casa_crc8(conteudo, n);
    saida[0] = '$';
    memcpy(saida + 1, conteudo, n);
    saida[n + 1] = '*';
    saida[n + 2] = HEX[crc >> 4];
    saida[n + 3] = HEX[crc & 0x0Fu];
    saida[n + 4] = '\n';
    saida[n + 5] = '\0';
    return n + 5;
}

static size_t erro(const char *codigo, char *saida, size_t tamanho) {
    char conteudo[16] = "ERR,";
    strncat(conteudo, codigo, sizeof conteudo - 5);
    return empacotar(conteudo, saida, tamanho);
}

static int campo_igual(const char *campo, size_t n, const char *texto) {
    return strlen(texto) == n && memcmp(campo, texto, n) == 0;
}

static Dispositivo achar_dispositivo(const char *campo, size_t n) {
    for (int d = 0; d < DISP_INVALIDO; d++) {
        if (campo_igual(campo, n, DISPOSITIVOS[d].nome)) {
            return (Dispositivo)d;
        }
    }
    return DISP_INVALIDO;
}

/* Index of the room, CASA_NUM_COMODOS for TODOS, or -1 when unknown. */
static int achar_alvo_luz(const char *campo, size_t n) {
    for (int i = 0; i < CASA_NUM_COMODOS; i++) {
        if (campo_igual(campo, n, CASA_COMODOS[i])) {
            return i;
        }
    }
    return campo_igual(campo, n, "TODOS") ? CASA_NUM_COMODOS : -1;
}

static char letra_portao(CasaPortao portao) {
    switch (portao) {
        case PORTAO_FECHADO: return 'F';
        case PORTAO_ABERTO: return 'A';
        default: return 'M';
    }
}

static void comandar_portao(CasaEstado *e, uint8_t abrir, uint32_t agora_ms) {
    uint8_t destino = abrir ? CASA_PORTAO_ABERTO_GRAUS : 0;
    if (e->angulo == destino) {
        e->portao = abrir ? PORTAO_ABERTO : PORTAO_FECHADO;
        return;
    }
    e->portao = abrir ? PORTAO_ABRINDO : PORTAO_FECHANDO;
    e->ultimo_passo_ms = agora_ms;
}

size_t casa_processar(CasaEstado *e, const char *linha, size_t comprimento, uint32_t agora_ms,
                      char *resposta, size_t tamanho) {
    while (comprimento > 0 && (linha[comprimento - 1] == '\r' || linha[comprimento - 1] == '\n')) {
        comprimento--;
    }
    if (comprimento < 4 || comprimento > CASA_TAM_LINHA || linha[0] != '$' || linha[comprimento - 3] != '*') {
        return erro("FORMATO", resposta, tamanho);
    }
    for (size_t i = 0; i < comprimento; i++) {
        if ((unsigned char)linha[i] > 127u) {
            return erro("FORMATO", resposta, tamanho);
        }
    }
    const char *conteudo = linha + 1;
    size_t n = comprimento - 4;
    uint8_t crc = casa_crc8(conteudo, n);
    if (linha[comprimento - 2] != HEX[crc >> 4] || linha[comprimento - 1] != HEX[crc & 0x0Fu]) {
        return erro("CRC", resposta, tamanho);
    }

    const char *campos[3] = {NULL, NULL, NULL};
    size_t tamanhos[3] = {0, 0, 0};
    size_t total = 0, inicio = 0;
    for (size_t i = 0; i <= n; i++) {
        if (i == n || conteudo[i] == ',') {
            if (total == 3) {
                return erro("FORMATO", resposta, tamanho);
            }
            campos[total] = conteudo + inicio;
            tamanhos[total] = i - inicio;
            total++;
            inicio = i + 1;
        }
    }
    if (total != 3 || tamanhos[2] == 0) {
        return erro("FORMATO", resposta, tamanho);
    }
    unsigned valor = 0;
    for (size_t i = 0; i < tamanhos[2]; i++) {
        char c = campos[2][i];
        if (c < '0' || c > '9') {
            return erro("FORMATO", resposta, tamanho);
        }
        if (valor < 1000u) {
            valor = valor * 10u + (unsigned)(c - '0');
        }
    }

    Dispositivo d = achar_dispositivo(campos[0], tamanhos[0]);
    if (d == DISP_INVALIDO) {
        return erro("DISPOSITIVO", resposta, tamanho);
    }
    int alvo = d == DISP_LUZ ? achar_alvo_luz(campos[1], tamanhos[1]) : (campo_igual(campos[1], tamanhos[1], "-") ? 0 : -1);
    if (alvo < 0) {
        return erro("ALVO", resposta, tamanho);
    }
    if (valor > DISPOSITIVOS[d].maximo) {
        return erro("VALOR", resposta, tamanho);
    }

    char saida[CASA_TAM_RESPOSTA];
    uint8_t v = (uint8_t)valor;
    switch (d) {
        case DISP_STATUS: {
            char luzes[CASA_NUM_COMODOS + 1];
            for (int i = 0; i < CASA_NUM_COMODOS; i++) {
                luzes[i] = e->luzes[i] ? '1' : '0';
            }
            luzes[CASA_NUM_COMODOS] = '\0';
            char st[24] = "ST,";
            size_t p = strlen(st);
            memcpy(st + p, luzes, CASA_NUM_COMODOS);
            p += CASA_NUM_COMODOS;
            st[p++] = ',';
            st[p++] = letra_portao(e->portao);
            st[p++] = ',';
            st[p++] = (char)('0' + e->ventilador);
            st[p++] = ',';
            st[p++] = (char)('0' + e->alarme);
            st[p] = '\0';
            return empacotar(st, resposta, tamanho);
        }
        case DISP_LUZ:
            for (int i = 0; i < CASA_NUM_COMODOS; i++) {
                if (alvo == CASA_NUM_COMODOS || alvo == i) {
                    e->luzes[i] = v;
                }
            }
            break;
        case DISP_PORTAO:
            comandar_portao(e, v, agora_ms);
            break;
        case DISP_VENT:
            e->ventilador = v;
            break;
        default: /* DISP_ALARME */
            if (v && !e->alarme) {
                e->alarme_desde_ms = agora_ms;
            }
            e->alarme = v;
            break;
    }
    /* Echo the validated fields with the value normalized ("0001" -> "1"), like the Python side. */
    size_t p = 0;
    memcpy(saida, "OK,", 3);
    p += 3;
    memcpy(saida + p, campos[0], tamanhos[0]);
    p += tamanhos[0];
    saida[p++] = ',';
    memcpy(saida + p, campos[1], tamanhos[1]);
    p += tamanhos[1];
    saida[p++] = ',';
    saida[p++] = (char)('0' + v);
    saida[p] = '\0';
    return empacotar(saida, resposta, tamanho);
}

void casa_avancar(CasaEstado *e, uint32_t agora_ms) {
    while ((e->portao == PORTAO_ABRINDO || e->portao == PORTAO_FECHANDO) &&
           (uint32_t)(agora_ms - e->ultimo_passo_ms) >= CASA_PORTAO_PASSO_MS) {
        e->ultimo_passo_ms += CASA_PORTAO_PASSO_MS;
        if (e->portao == PORTAO_ABRINDO) {
            e->angulo++;
            if (e->angulo >= CASA_PORTAO_ABERTO_GRAUS) {
                e->portao = PORTAO_ABERTO;
            }
        } else {
            e->angulo--;
            if (e->angulo == 0) {
                e->portao = PORTAO_FECHADO;
            }
        }
    }
    if (e->alarme && (uint32_t)(agora_ms - e->alarme_desde_ms) >= CASA_ALARME_MAXIMO_MS) {
        e->alarme = 0;
    }
}

uint8_t casa_pwm_ventilador(uint8_t nivel) {
    return nivel < sizeof PWM_NIVEIS ? PWM_NIVEIS[nivel] : PWM_NIVEIS[sizeof PWM_NIVEIS - 1];
}

unsigned int casa_sirene_hz(const CasaEstado *e, uint32_t agora_ms) {
    if (!e->alarme) {
        return 0;
    }
    return (((uint32_t)(agora_ms - e->alarme_desde_ms) / CASA_SIRENE_MEIO_CICLO_MS) % 2u) ? 660u : 880u;
}

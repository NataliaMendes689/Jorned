/* Unit tests for the board logic. Run with: make test (from melhorando-repos/firmware). */
#include "../AssistenteCasa/src/casa_protocolo.h"
#include "vetores.h"

#include <stdio.h>
#include <string.h>

static int falhas = 0;
static int verificacoes = 0;
static int testes = 0;

#define VERIFICA(cond) do { verificacoes++; if (!(cond)) { falhas++; \
    printf("  FALHOU %s:%d: %s\n", __FILE__, __LINE__, #cond); } } while (0)
#define TESTE(nome) static void nome(void)
#define RODA(nome) do { testes++; printf("- %s\n", #nome); nome(); } while (0)

static char resposta[CASA_TAM_RESPOSTA];

static size_t envia(CasaEstado *e, const char *linha, uint32_t agora_ms) {
    return casa_processar(e, linha, strlen(linha), agora_ms, resposta, sizeof resposta);
}

static CasaEstado novo(void) {
    CasaEstado e;
    casa_iniciar(&e);
    return e;
}

TESTE(crc8_confere_valor_de_referencia) {
    /* CRC-8/SMBUS check value for "123456789". */
    VERIFICA(casa_crc8("123456789", 9) == 0xF4);
    VERIFICA(casa_crc8("", 0) == 0x00);
}

TESTE(responde_igual_ao_simulador_python) {
    size_t total = sizeof VETORES / sizeof VETORES[0];
    VERIFICA(total > 30);
    for (size_t i = 0; i < total; i++) {
        CasaEstado e = novo();
        size_t n = envia(&e, VETORES[i].entrada, 0);
        int igual = n == strlen(VETORES[i].resposta) && strcmp(resposta, VETORES[i].resposta) == 0;
        if (!igual) {
            printf("  vetor %zu: entrada [%s] esperado [%s] obtido [%s]\n", i, VETORES[i].entrada,
                   VETORES[i].resposta, resposta);
        }
        VERIFICA(igual);
    }
}

TESTE(luz_de_todos_os_comodos_e_status) {
    CasaEstado e = novo();
    char linha[CASA_TAM_RESPOSTA];
    /* Build frames with the library itself: the content is what matters here. */
    const char *conteudos[] = {"LUZ,TODOS,1", "LUZ,QUARTO,0", "VENT,-,3", "ALARME,-,1"};
    for (size_t i = 0; i < 4; i++) {
        uint8_t crc = casa_crc8(conteudos[i], strlen(conteudos[i]));
        snprintf(linha, sizeof linha, "$%s*%02X", conteudos[i], crc);
        VERIFICA(envia(&e, linha, 0) > 0);
        VERIFICA(strncmp(resposta, "$OK,", 4) == 0);
    }
    VERIFICA(e.luzes[0] == 1 && e.luzes[1] == 0 && e.luzes[2] == 1 && e.luzes[3] == 1);
    uint8_t crc = casa_crc8("STATUS,-,0", 10);
    snprintf(linha, sizeof linha, "$STATUS,-,0*%02X", crc);
    envia(&e, linha, 0);
    VERIFICA(strncmp(resposta, "$ST,1011,F,3,1*", 15) == 0);
}

static void comanda_portao(CasaEstado *e, int abrir, uint32_t agora_ms) {
    char linha[24];
    const char *conteudo = abrir ? "PORTAO,-,1" : "PORTAO,-,0";
    snprintf(linha, sizeof linha, "$%s*%02X", conteudo, casa_crc8(conteudo, strlen(conteudo)));
    envia(e, linha, agora_ms);
}

TESTE(portao_percorre_o_curso_e_inverte_no_meio) {
    CasaEstado e = novo();
    comanda_portao(&e, 1, 1000);
    VERIFICA(e.portao == PORTAO_ABRINDO);
    casa_avancar(&e, 1000 + 45 * CASA_PORTAO_PASSO_MS);
    VERIFICA(e.angulo == 45 && e.portao == PORTAO_ABRINDO);
    char linha[24];
    snprintf(linha, sizeof linha, "$STATUS,-,0*%02X", casa_crc8("STATUS,-,0", 10));
    envia(&e, linha, 0);
    VERIFICA(strncmp(resposta, "$ST,0000,M,", 11) == 0);

    comanda_portao(&e, 0, 1000 + 45 * CASA_PORTAO_PASSO_MS);
    VERIFICA(e.portao == PORTAO_FECHANDO);
    casa_avancar(&e, 1000 + 200 * CASA_PORTAO_PASSO_MS);
    VERIFICA(e.angulo == 0 && e.portao == PORTAO_FECHADO);

    comanda_portao(&e, 1, 5000);
    casa_avancar(&e, 5000 + 500 * CASA_PORTAO_PASSO_MS);
    VERIFICA(e.angulo == CASA_PORTAO_ABERTO_GRAUS && e.portao == PORTAO_ABERTO);
    envia(&e, linha, 0);
    VERIFICA(strncmp(resposta, "$ST,0000,A,", 11) == 0);
}

TESTE(portao_ja_no_destino_nao_se_move) {
    CasaEstado e = novo();
    comanda_portao(&e, 0, 0);
    VERIFICA(e.portao == PORTAO_FECHADO && e.angulo == 0);
    e.angulo = CASA_PORTAO_ABERTO_GRAUS;
    comanda_portao(&e, 1, 0);
    VERIFICA(e.portao == PORTAO_ABERTO);
}

TESTE(portao_sobrevive_ao_estouro_do_millis) {
    CasaEstado e = novo();
    uint32_t perto_do_fim = 0xFFFFFFFFu - 5u * CASA_PORTAO_PASSO_MS;
    comanda_portao(&e, 1, perto_do_fim);
    casa_avancar(&e, perto_do_fim + 10u * CASA_PORTAO_PASSO_MS);
    VERIFICA(e.angulo == 10);
}

TESTE(alarme_alterna_tons_e_desliga_sozinho) {
    CasaEstado e = novo();
    VERIFICA(casa_sirene_hz(&e, 0) == 0);
    const char *ligar = "ALARME,-,1";
    char linha[24];
    snprintf(linha, sizeof linha, "$%s*%02X", ligar, casa_crc8(ligar, strlen(ligar)));
    envia(&e, linha, 2000);
    VERIFICA(casa_sirene_hz(&e, 2000) == 880);
    VERIFICA(casa_sirene_hz(&e, 2000 + CASA_SIRENE_MEIO_CICLO_MS) == 660);
    envia(&e, linha, 30000); /* re-arming does not restart the timeout */
    casa_avancar(&e, 2000 + CASA_ALARME_MAXIMO_MS - 1);
    VERIFICA(e.alarme == 1);
    casa_avancar(&e, 2000 + CASA_ALARME_MAXIMO_MS);
    VERIFICA(e.alarme == 0 && casa_sirene_hz(&e, 70000) == 0);
}

TESTE(pwm_do_ventilador_por_nivel) {
    VERIFICA(casa_pwm_ventilador(0) == 0);
    VERIFICA(casa_pwm_ventilador(1) > 100);
    VERIFICA(casa_pwm_ventilador(2) > casa_pwm_ventilador(1));
    VERIFICA(casa_pwm_ventilador(3) == 255);
    VERIFICA(casa_pwm_ventilador(9) == 255);
}

TESTE(resposta_que_nao_cabe_no_buffer_devolve_zero) {
    CasaEstado e = novo();
    char pequeno[8];
    VERIFICA(casa_processar(&e, "", 0, 0, pequeno, sizeof pequeno) == 0);
}

int main(void) {
    RODA(crc8_confere_valor_de_referencia);
    RODA(responde_igual_ao_simulador_python);
    RODA(luz_de_todos_os_comodos_e_status);
    RODA(portao_percorre_o_curso_e_inverte_no_meio);
    RODA(portao_ja_no_destino_nao_se_move);
    RODA(portao_sobrevive_ao_estouro_do_millis);
    RODA(alarme_alterna_tons_e_desliga_sozinho);
    RODA(pwm_do_ventilador_por_nivel);
    RODA(resposta_que_nao_cabe_no_buffer_devolve_zero);
    printf("%d testes, %d verificacoes, %d falhas\n", testes, verificacoes, falhas);
    return falhas ? 1 : 0;
}

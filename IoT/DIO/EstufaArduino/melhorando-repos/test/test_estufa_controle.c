/* Unit tests for the greenhouse logic. Run with: make test */
#include "../EstufaControlada/src/estufa_controle.h"

#include <math.h>
#include <stdio.h>
#include <string.h>

static int falhas = 0;
static int verificacoes = 0;
static int testes = 0;

#define VERIFICA(cond) do { verificacoes++; if (!(cond)) { falhas++; \
    printf("  FALHOU %s:%d: %s\n", __FILE__, __LINE__, #cond); } } while (0)
#define PERTO(a, b) VERIFICA(fabsf((a) - (b)) < 0.05f)
/* One 10-bit step at 5 V is about 0.49 C, so values that went through the ADC get that tolerance. */
#define PERTO_ADC(a, b) VERIFICA(fabsf((a) - (b)) < 0.49f)
#define TESTE(nome) static void nome(void)
#define RODA(nome) do { testes++; printf("- %s\n", #nome); nome(); } while (0)

/* ADC reading that the TMP36 produces at a given temperature with a 5 V reference. */
static int adc_para(float celsius) {
    return (int)lroundf((celsius / 100.0f + 0.5f) * 1023.0f / 5.0f);
}

static EstufaControle novo(void) {
    EstufaControle c;
    estufa_iniciar(&c, estufa_limites_padrao());
    return c;
}

/* Feeds the same temperature enough times to fill the moving-average window. */
static EstufaSaidas estabiliza(EstufaControle *c, float celsius) {
    EstufaSaidas s = {0};
    for (int i = 0; i < ESTUFA_JANELA_MEDIA; i++) {
        s = estufa_atualizar(c, adc_para(celsius), 5.0f);
    }
    return s;
}

TESTE(converte_pontos_conhecidos_do_tmp36) {
    PERTO(tmp36_para_celsius(102, 5.0f), -0.1f);   /* 0.4985 V */
    PERTO(tmp36_para_celsius(153, 5.0f), 24.8f);   /* 0.748 V */
    PERTO(tmp36_para_celsius(307, 5.0f), 100.0f);  /* 1.5005 V */
}

TESTE(converte_com_referencia_de_3v3) {
    PERTO(tmp36_para_celsius(155, 3.3f), 0.0f);
}

TESTE(limites_padrao_seguem_o_enunciado) {
    EstufaLimites l = estufa_limites_padrao();
    PERTO(l.ventilador_liga_c, 30.0f);
    PERTO(l.emergencia_liga_c, 50.0f);
    VERIFICA(l.ventilador_desliga_c < l.ventilador_liga_c);
    VERIFICA(l.emergencia_desliga_c < l.emergencia_liga_c);
}

TESTE(rejeita_limites_inconsistentes) {
    EstufaControle c;
    EstufaLimites histerese_invertida = {30.0f, 31.0f, 50.0f, 48.0f};
    EstufaLimites emergencia_abaixo = {30.0f, 28.0f, 25.0f, 20.0f};
    EstufaLimites alarme_invertido = {30.0f, 28.0f, 50.0f, 50.0f};
    VERIFICA(!estufa_iniciar(&c, histerese_invertida));
    VERIFICA(!estufa_iniciar(&c, emergencia_abaixo));
    VERIFICA(!estufa_iniciar(&c, alarme_invertido));
    VERIFICA(!estufa_iniciar(NULL, estufa_limites_padrao()));
}

TESTE(abaixo_de_30_tudo_desligado) {
    EstufaControle c = novo();
    EstufaSaidas s = estabiliza(&c, 25.0f);
    VERIFICA(!s.ventilador && !s.led && !s.buzina);
    VERIFICA(s.modo == ESTUFA_NORMAL);
}

TESTE(a_partir_de_30_liga_o_ventilador) {
    EstufaControle c = novo();
    EstufaSaidas s = estabiliza(&c, 30.2f);
    VERIFICA(s.ventilador);
    VERIFICA(!s.led && !s.buzina);
    VERIFICA(s.modo == ESTUFA_VENTILANDO);
}

TESTE(exatamente_50_ainda_nao_e_emergencia) {
    EstufaControle c = novo();
    EstufaSaidas s = estabiliza(&c, 49.9f);
    VERIFICA(s.ventilador);
    VERIFICA(!s.led && !s.buzina);
}

TESTE(acima_de_50_liga_led_buzina_e_mantem_ventilador) {
    EstufaControle c = novo();
    EstufaSaidas s = estabiliza(&c, 51.0f);
    VERIFICA(s.led && s.buzina && s.ventilador);
    VERIFICA(s.modo == ESTUFA_EMERGENCIA);
}

TESTE(histerese_evita_liga_desliga_do_ventilador_perto_de_30) {
    EstufaControle c = novo();
    VERIFICA(estabiliza(&c, 30.5f).ventilador);
    VERIFICA(estabiliza(&c, 29.0f).ventilador);   /* still inside the 28-30 band */
    VERIFICA(!estabiliza(&c, 27.5f).ventilador);  /* below 28: turns off */
    VERIFICA(!estabiliza(&c, 29.0f).ventilador);  /* rising again: stays off until 30 */
}

TESTE(histerese_do_alarme_perto_de_50) {
    EstufaControle c = novo();
    VERIFICA(estabiliza(&c, 51.0f).buzina);
    VERIFICA(estabiliza(&c, 49.0f).buzina);   /* still above 48 */
    VERIFICA(!estabiliza(&c, 47.5f).buzina);  /* at or below 48: clears */
    VERIFICA(estabiliza(&c, 47.5f).ventilador);
}

TESTE(media_movel_ignora_um_pico_isolado) {
    EstufaControle c = novo();
    estabiliza(&c, 25.0f);
    EstufaSaidas s = estufa_atualizar(&c, adc_para(60.0f), 5.0f);
    PERTO_ADC(s.temperatura_c, (25.0f * 4 + 60.0f) / 5.0f); /* 32 C: the spike is diluted */
    VERIFICA(!s.buzina && !s.led);
}

TESTE(media_usa_so_as_amostras_ja_lidas_no_inicio) {
    EstufaControle c = novo();
    EstufaSaidas s = estufa_atualizar(&c, adc_para(40.0f), 5.0f);
    PERTO_ADC(s.temperatura_c, 40.0f);
    VERIFICA(s.ventilador);
}

TESTE(fio_solto_ou_em_curto_entra_em_falha_segura) {
    EstufaControle c = novo();
    EstufaSaidas aberto = estufa_atualizar(&c, 0, 5.0f);
    EstufaSaidas curto = estufa_atualizar(&c, 1023, 5.0f);
    VERIFICA(aberto.modo == ESTUFA_FALHA_SENSOR && curto.modo == ESTUFA_FALHA_SENSOR);
    VERIFICA(aberto.ventilador && aberto.led && aberto.buzina);
    VERIFICA(c.quantidade == 0); /* invalid readings never enter the average */
}

TESTE(limites_de_leitura_valida) {
    VERIFICA(tmp36_leitura_invalida(19));
    VERIFICA(!tmp36_leitura_invalida(20));
    VERIFICA(!tmp36_leitura_invalida(1003));
    VERIFICA(tmp36_leitura_invalida(1004));
}

TESTE(recupera_da_falha_quando_o_sensor_volta) {
    EstufaControle c = novo();
    estufa_atualizar(&c, 0, 5.0f);
    EstufaSaidas s = estabiliza(&c, 22.0f);
    VERIFICA(s.modo == ESTUFA_NORMAL && !s.buzina);
}

TESTE(buzina_intermitente_na_emergencia) {
    VERIFICA(estufa_buzina_soando(ESTUFA_EMERGENCIA, 0));
    VERIFICA(estufa_buzina_soando(ESTUFA_EMERGENCIA, 499));
    VERIFICA(!estufa_buzina_soando(ESTUFA_EMERGENCIA, 500));
    VERIFICA(estufa_buzina_soando(ESTUFA_EMERGENCIA, 1250));
}

TESTE(buzina_com_dois_bipes_na_falha_de_sensor) {
    VERIFICA(estufa_buzina_soando(ESTUFA_FALHA_SENSOR, 50));
    VERIFICA(!estufa_buzina_soando(ESTUFA_FALHA_SENSOR, 150));
    VERIFICA(estufa_buzina_soando(ESTUFA_FALHA_SENSOR, 250));
    VERIFICA(!estufa_buzina_soando(ESTUFA_FALHA_SENSOR, 600));
}

TESTE(buzina_muda_fora_dos_modos_de_alerta) {
    for (uint32_t t = 0; t < 1000; t += 100) {
        VERIFICA(!estufa_buzina_soando(ESTUFA_NORMAL, t));
        VERIFICA(!estufa_buzina_soando(ESTUFA_VENTILANDO, t));
    }
}

TESTE(buzina_sobrevive_ao_estouro_do_millis) {
    VERIFICA(estufa_buzina_soando(ESTUFA_EMERGENCIA, 4294967000u) ==
             (4294967000u % 1000u < 500u));
}

TESTE(nomes_dos_modos_para_o_log) {
    VERIFICA(strcmp(estufa_modo_nome(ESTUFA_NORMAL), "NORMAL") == 0);
    VERIFICA(strcmp(estufa_modo_nome(ESTUFA_VENTILANDO), "VENTILANDO") == 0);
    VERIFICA(strcmp(estufa_modo_nome(ESTUFA_EMERGENCIA), "EMERGENCIA") == 0);
    VERIFICA(strcmp(estufa_modo_nome(ESTUFA_FALHA_SENSOR), "FALHA_SENSOR") == 0);
    VERIFICA(strcmp(estufa_modo_nome((EstufaModo)99), "DESCONHECIDO") == 0);
}

TESTE(rampa_completa_de_20_a_60_e_volta) {
    EstufaControle c = novo();
    bool ventilou = false, alarmou = false;
    for (float t = 20.0f; t <= 60.0f; t += 0.5f) {
        EstufaSaidas s = estufa_atualizar(&c, adc_para(t), 5.0f);
        if (s.ventilador) ventilou = true;
        if (s.buzina) { alarmou = true; VERIFICA(s.temperatura_c > 50.0f); }
        if (s.ventilador && !s.buzina) VERIFICA(s.temperatura_c >= 30.0f - 0.01f);
    }
    for (float t = 60.0f; t >= 20.0f; t -= 0.5f) {
        estufa_atualizar(&c, adc_para(t), 5.0f);
    }
    EstufaSaidas fim = estabiliza(&c, 20.0f);
    VERIFICA(ventilou && alarmou);
    VERIFICA(fim.modo == ESTUFA_NORMAL);
}

int main(void) {
    RODA(converte_pontos_conhecidos_do_tmp36);
    RODA(converte_com_referencia_de_3v3);
    RODA(limites_padrao_seguem_o_enunciado);
    RODA(rejeita_limites_inconsistentes);
    RODA(abaixo_de_30_tudo_desligado);
    RODA(a_partir_de_30_liga_o_ventilador);
    RODA(exatamente_50_ainda_nao_e_emergencia);
    RODA(acima_de_50_liga_led_buzina_e_mantem_ventilador);
    RODA(histerese_evita_liga_desliga_do_ventilador_perto_de_30);
    RODA(histerese_do_alarme_perto_de_50);
    RODA(media_movel_ignora_um_pico_isolado);
    RODA(media_usa_so_as_amostras_ja_lidas_no_inicio);
    RODA(fio_solto_ou_em_curto_entra_em_falha_segura);
    RODA(limites_de_leitura_valida);
    RODA(recupera_da_falha_quando_o_sensor_volta);
    RODA(buzina_intermitente_na_emergencia);
    RODA(buzina_com_dois_bipes_na_falha_de_sensor);
    RODA(buzina_muda_fora_dos_modos_de_alerta);
    RODA(buzina_sobrevive_ao_estouro_do_millis);
    RODA(nomes_dos_modos_para_o_log);
    RODA(rampa_completa_de_20_a_60_e_volta);
    printf("\n%d testes, %d verificacoes, %d falhas\n", testes, verificacoes, falhas);
    return falhas == 0 ? 0 : 1;
}

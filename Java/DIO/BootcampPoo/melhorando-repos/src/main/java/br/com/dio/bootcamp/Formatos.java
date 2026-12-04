package br.com.dio.bootcamp;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Formatação de datas no padrão brasileiro usada nas mensagens do domínio.
 */
final class Formatos {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Formatos() {
    }

    static String data(LocalDate data) {
        return DATA.format(data);
    }
}

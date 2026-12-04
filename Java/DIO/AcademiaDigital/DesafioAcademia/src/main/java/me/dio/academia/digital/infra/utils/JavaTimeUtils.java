package me.dio.academia.digital.infra.utils;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatos de data no padrão brasileiro usados nos filtros da API. */
public class JavaTimeUtils {

  private JavaTimeUtils() {}

  private static final Locale LOCALE_BR = Locale.of("pt", "BR");

  public static final DateTimeFormatter LOCAL_DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss", LOCALE_BR);
  public static final DateTimeFormatter LOCAL_DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy", LOCALE_BR);
}

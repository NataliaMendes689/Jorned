package br.com.dio.academia;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Relógio injetável: regras de idade e datas de registro não chamam {@code now()} direto. */
@Configuration
class RelogioConfig {

    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}

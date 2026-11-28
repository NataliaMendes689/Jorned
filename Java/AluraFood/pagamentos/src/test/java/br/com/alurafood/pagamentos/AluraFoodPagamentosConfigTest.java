package br.com.alurafood.pagamentos;

import br.com.alurafood.pagamentos.controller.PagamentoController;
import br.com.alurafood.pagamentos.model.Status;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.netflix.eureka.EnableEurekaClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class AluraFoodPagamentosConfigTest {

    @Test
    void configuraEurekaFeignCircuitBreakerEResilience4j() throws IOException, NoSuchMethodException {
        assertThat(PagamentosApplication.class.isAnnotationPresent(EnableEurekaClient.class)).isTrue();
        assertThat(PagamentosApplication.class.isAnnotationPresent(EnableFeignClients.class)).isTrue();
        assertThat(Status.valueOf("CONFIRMADO_SEM_INTEGRACAO")).isNotNull();

        Method confirmar = PagamentoController.class.getMethod("confirmarPagamento", Long.class);
        CircuitBreaker cb = confirmar.getAnnotation(CircuitBreaker.class);
        assertThat(cb).isNotNull();
        assertThat(cb.name()).isEqualTo("atualizaPedido");
        assertThat(cb.fallbackMethod()).isEqualTo("pagamentoAutorizadoComIntegracaoPendente");

        Properties props = new Properties();
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("application.properties")) {
            assertThat(is).isNotNull();
            props.load(is);
        }

        assertThat(props.getProperty("spring.application.name")).isEqualTo("pagamentos-ms");
        assertThat(props.getProperty("eureka.client.serviceUrl.defaultZone")).isEqualTo("http://localhost:8081/eureka");
        assertThat(props.getProperty("eureka.instance.instance-id")).contains("${spring.application.name}");
        assertThat(props.getProperty("resilience4j.circuitbreaker.instances.atualizaPedido.slidingWindowSize"))
                .isEqualTo("3");
    }
}

package br.com.alurafood.pedidos;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.netflix.eureka.EnableEurekaClient;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class EurekaSelfRegistrationTest {

    @Test
    void aplicacaoHabilitaEurekaClientEAutoRegistro() throws IOException {
        assertThat(PedidosApplication.class.isAnnotationPresent(EnableEurekaClient.class)).isTrue();

        Properties props = new Properties();
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("application.properties")) {
            assertThat(is).isNotNull();
            props.load(is);
        }

        assertThat(props.getProperty("spring.application.name")).isEqualTo("pedidos-ms");
        assertThat(props.getProperty("eureka.client.serviceUrl.defaultZone")).isEqualTo("http://localhost:8081/eureka");
        assertThat(props.getProperty("eureka.instance.instance-id")).contains("${spring.application.name}");
    }
}

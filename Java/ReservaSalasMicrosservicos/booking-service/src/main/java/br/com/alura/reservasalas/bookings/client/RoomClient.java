package br.com.alura.reservasalas.bookings.client;

import br.com.alura.reservasalas.bookings.dto.SalaResumoDto;
import br.com.alura.reservasalas.bookings.exception.RecursoNaoEncontradoException;
import br.com.alura.reservasalas.bookings.exception.ServicoIndisponivelException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;

@Component
public class RoomClient {

    private final RestClient restClient;

    public RoomClient(@Value("${app.room-service.url:http://localhost:8082}") String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) Duration.ofSeconds(2).toMillis());
        requestFactory.setReadTimeout((int) Duration.ofSeconds(3).toMillis());

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public SalaResumoDto buscarSala(Long salaId, String bearerToken) {
        try {
            SalaResumoDto sala = restClient.get()
                    .uri("/api/v1/salas/{id}", salaId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
                    .retrieve()
                    .body(SalaResumoDto.class);
            if (sala == null) {
                throw new RecursoNaoEncontradoException("Sala nao encontrada: " + salaId);
            }
            return sala;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new RecursoNaoEncontradoException("Sala nao encontrada: " + salaId);
        } catch (RestClientException ex) {
            throw new ServicoIndisponivelException("Falha ao consultar room-service", ex);
        }
    }
}

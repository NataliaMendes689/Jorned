package br.com.alura.codechella;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@Service
public class TraducaoService {

    private final WebClient webClient;
    private final String apiKey;

    public TraducaoService(
            WebClient.Builder webClientBuilder,
            @Value("${deepl.api.url:https://api-free.deepl.com/v2/translate}") String apiUrl,
            @Value("${deepl.api.key:}") String apiKey) {
        this.webClient = webClientBuilder.baseUrl(apiUrl).build();
        this.apiKey = apiKey;
    }

    public Mono<String> obterTraducao(String texto, String idioma) {
        if (apiKey == null || apiKey.isBlank()) {
            return Mono.error(new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Chave da API DeepL não configurada."));
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("text", texto);
        form.add("target_lang", idioma.toUpperCase());

        return webClient.post()
                .header("Authorization", "DeepL-Auth-Key " + apiKey)
                .body(BodyInserters.fromFormData(form))
                .retrieve()
                .bodyToMono(Traducao.class)
                .map(Traducao::getTexto);
    }
}

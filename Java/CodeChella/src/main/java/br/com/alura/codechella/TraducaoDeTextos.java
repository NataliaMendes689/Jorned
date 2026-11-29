package br.com.alura.codechella;

import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

public class TraducaoDeTextos {

    private static final String DEFAULT_DEEPL_URL = "https://api-free.deepl.com/v2/translate";

    public static Mono<String> obterTraducao(String texto, String idioma) {
        String apiUrl = System.getProperty("deepl.api.url",
                System.getenv().getOrDefault("DEEPL_API_URL", DEFAULT_DEEPL_URL));
        String apiKey = System.getenv("DEEPL_APIKEY");

        WebClient webClient = WebClient.builder()
                .baseUrl(apiUrl)
                .build();

        MultiValueMap<String, String> req = new LinkedMultiValueMap<>();
        req.add("text", texto);
        req.add("target_lang", idioma.toUpperCase());

        return webClient.post()
                .header("Authorization", "DeepL-Auth-Key " + (apiKey != null ? apiKey : ""))
                .body(BodyInserters.fromFormData(req))
                .retrieve()
                .bodyToMono(Traducao.class)
                .map(Traducao::getTexto);
    }
}

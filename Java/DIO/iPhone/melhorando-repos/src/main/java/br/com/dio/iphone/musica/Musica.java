package br.com.dio.iphone.musica;

import br.com.dio.iphone.OperacaoInvalidaException;
import java.time.Duration;

/** Faixa da biblioteca; título e artista não podem ficar vazios e a duração é positiva. */
public record Musica(String titulo, String artista, Duration duracao) {

    public Musica {
        if (titulo == null || titulo.isBlank() || artista == null || artista.isBlank()) {
            throw new OperacaoInvalidaException("Música precisa de título e artista");
        }
        if (duracao == null || duracao.isNegative() || duracao.isZero()) {
            throw new OperacaoInvalidaException("Duração da música deve ser positiva");
        }
    }
}

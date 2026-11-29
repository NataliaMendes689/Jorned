package br.com.jorned.poo.screenmatch;

import java.util.Objects;

public record Movie(
        String title,
        int releaseYear,
        String genre,
        int durationMinutes,
        double averageRating
) implements CatalogItem {

    public Movie {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Titulo obrigatorio");
        }
        Objects.requireNonNull(genre, "Genero obrigatorio");
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("Duracao deve ser positiva");
        }
        if (averageRating < 0.0 || averageRating > 10.0) {
            throw new IllegalArgumentException("Nota deve estar entre 0 e 10");
        }
    }

    @Override
    public int totalDurationMinutes() {
        return durationMinutes;
    }
}

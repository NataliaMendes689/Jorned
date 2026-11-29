package br.com.jorned.poo.screenmatch;

import java.util.Objects;

public record Series(
        String title,
        int releaseYear,
        String genre,
        int seasons,
        int episodesPerSeason,
        int minutesPerEpisode,
        double averageRating
) implements CatalogItem {

    public Series {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Titulo obrigatorio");
        }
        Objects.requireNonNull(genre, "Genero obrigatorio");
        if (seasons <= 0 || episodesPerSeason <= 0 || minutesPerEpisode <= 0) {
            throw new IllegalArgumentException("Temporadas, episodios e duracao devem ser positivos");
        }
        if (averageRating < 0.0 || averageRating > 10.0) {
            throw new IllegalArgumentException("Nota deve estar entre 0 e 10");
        }
    }

    @Override
    public int totalDurationMinutes() {
        return seasons * episodesPerSeason * minutesPerEpisode;
    }
}

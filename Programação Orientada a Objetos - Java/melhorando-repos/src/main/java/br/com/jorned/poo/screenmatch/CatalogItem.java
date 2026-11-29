package br.com.jorned.poo.screenmatch;

public sealed interface CatalogItem permits Movie, Series {
    String title();

    int releaseYear();

    String genre();

    double averageRating();

    int totalDurationMinutes();
}

package br.com.jorned.poo.screenmatch;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public final class CatalogAnalytics {

    private CatalogAnalytics() {
    }

    public static int totalMarathonMinutes(Collection<? extends CatalogItem> items) {
        Objects.requireNonNull(items, "Lista de itens obrigatoria");
        return items.stream()
                .mapToInt(CatalogItem::totalDurationMinutes)
                .sum();
    }

    public static double averageRating(Collection<? extends CatalogItem> items) {
        Objects.requireNonNull(items, "Lista de itens obrigatoria");
        return items.stream()
                .mapToDouble(CatalogItem::averageRating)
                .average()
                .orElse(0.0);
    }

    public static List<CatalogItem> filterByGenreAndMinYear(
            Collection<? extends CatalogItem> items,
            String genre,
            int minYear
    ) {
        Objects.requireNonNull(items, "Lista de itens obrigatoria");
        Objects.requireNonNull(genre, "Genero obrigatorio");
        return items.stream()
                .filter(item -> item.genre().equalsIgnoreCase(genre) && item.releaseYear() >= minYear)
                .map(CatalogItem.class::cast)
                .toList();
    }

    public static List<CatalogItem> topRated(Collection<? extends CatalogItem> items, int limit) {
        Objects.requireNonNull(items, "Lista de itens obrigatoria");
        if (limit < 0) {
            throw new IllegalArgumentException("Limite nao pode ser negativo");
        }
        return items.stream()
                .sorted(Comparator.comparingDouble(CatalogItem::averageRating).reversed()
                        .thenComparing(CatalogItem::title))
                .limit(limit)
                .map(CatalogItem.class::cast)
                .toList();
    }
}

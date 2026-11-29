package br.com.jorned.poo.screenmatch;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScreenMatchTest {

    @Test
    void deveCalcularMaratonaMediaEFiltrarCatalogoComStreams() {
        Movie poderosoChefao = new Movie("O Poderoso Chefao", 1972, "Drama", 175, 9.2);
        Movie matrix = new Movie("Matrix", 1999, "Ficcao", 136, 8.7);
        Series lost = new Series("Lost", 2004, "Ficcao", 6, 20, 45, 8.3);

        List<CatalogItem> catalogo = List.of(poderosoChefao, matrix, lost);

        assertEquals(175 + 136 + (6 * 20 * 45), CatalogAnalytics.totalMarathonMinutes(catalogo));
        assertEquals(8.73, CatalogAnalytics.averageRating(catalogo), 0.01);

        List<CatalogItem> ficcaoRecente = CatalogAnalytics.filterByGenreAndMinYear(catalogo, "ficcao", 2000);
        assertEquals(List.of(lost), ficcaoRecente);

        List<CatalogItem> top2 = CatalogAnalytics.topRated(catalogo, 2);
        assertEquals(List.of(poderosoChefao, matrix), top2);
    }
}

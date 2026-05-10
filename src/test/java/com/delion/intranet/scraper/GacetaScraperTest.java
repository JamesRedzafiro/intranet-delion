package com.delion.intranet.scraper;

import org.junit.jupiter.api.Test;

public class GacetaScraperTest {

    @Test
    void debeExtraerResultados() {

        GacetaScraper scraper = new GacetaScraper();

        String html = scraper.ejecutarBusqueda();

        System.out.println(
    html.substring(0, Math.min(3000, html.length()))
);
    }
}
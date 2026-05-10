package com.delion.intranet.scraper;

import java.util.List;

import com.delion.intranet.dto.MarcaDTO;

public class GacetaScraper {

    public List<MarcaDTO> ejecutarBusqueda() {

        try (var playwright = com.microsoft.playwright.Playwright.create()) {

            var browser = playwright.chromium().launch(
                    new com.microsoft.playwright.BrowserType.LaunchOptions()
                            .setHeadless(false)
            );

            var page = browser.newPage();

            GacetaPage gacetaPage = new GacetaPage(page);
            GacetaExtractor extractor = new GacetaExtractor();

            // 1. abrir página
            gacetaPage.abrir();

            // 2. filtros
            gacetaPage.escribirFechas("01/04/2024", "05/04/2024");
            gacetaPage.seleccionarAreaSignosDistintivos();

            // 3. buscar
            gacetaPage.buscar();

            // 4. extraer HTML
            String html = gacetaPage.obtenerHtmlResultados();

            // 5. cerrar navegador
            browser.close();

            // 6. convertir a objetos
            return extractor.extraerResultados(page);
        }
    }
}
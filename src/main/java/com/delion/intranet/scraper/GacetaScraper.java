package com.delion.intranet.scraper;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

public class GacetaScraper {

    public String ejecutarBusqueda() {

        try (Playwright playwright = Playwright.create()) {

            Browser browser = playwright.chromium().launch(
                    new BrowserType.LaunchOptions()
                            .setHeadless(false)
            );

            Page page = browser.newPage();

            GacetaPage gaceta = new GacetaPage(page);

            gaceta.abrir();

            gaceta.escribirFechas(
                    "01/04/2024",
                    "05/04/2024"
            );

            gaceta.seleccionarAreaSignosDistintivos();

            gaceta.buscar();

            return gaceta.obtenerHtmlResultados();
        }
    }
}
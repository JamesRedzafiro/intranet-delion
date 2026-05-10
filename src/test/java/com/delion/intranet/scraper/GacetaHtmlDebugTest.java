package com.delion.intranet.scraper;

import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.WaitUntilState;

public class GacetaHtmlDebugTest {

    @Test
    void debeInspeccionarTablas() {

        try (Playwright playwright = Playwright.create()) {

            Browser browser = playwright.chromium().launch(
                    new BrowserType.LaunchOptions()
                            .setHeadless(false)
            );

            Page page = browser.newPage();

            page.navigate(
                    "https://pi.indecopi.gob.pe/gaceta/index.seam",
                    new Page.NavigateOptions()
                            .setWaitUntil(WaitUntilState.DOMCONTENTLOADED)
            );

            System.out.println("Página cargada");

            page.waitForSelector("#FormListado");

            // Setear fechas
            page.evaluate("""
                () => {
                    document.getElementById('FormListado:calendar1InputDate').value = '01/05/2026';
                    document.getElementById('FormListado:calendar2InputDate').value = '02/05/2026';
                }
            """);

            System.out.println("Fechas escritas");

            // Buscar
            page.getByText("Buscar").click();

            System.out.println("Botón buscar presionado");

            // Esperar AJAX
            page.waitForTimeout(5000);

            // Obtener TODAS las tablas
            Locator tablas = page.locator("table");

            int totalTablas = tablas.count();

            System.out.println("=================================");
            System.out.println("TOTAL TABLAS: " + totalTablas);
            System.out.println("=================================");

            // Inspeccionar tabla por tabla
            for (int i = 0; i < totalTablas; i++) {

                Locator tabla = tablas.nth(i);

                String id = tabla.getAttribute("id");

                if (id == null) {
                    id = "(sin id)";
                }

                String texto = tabla.innerText().trim();

                // Limitar tamaño para no destruir consola
                if (texto.length() > 1000) {
                    texto = texto.substring(0, 1000);
                }

                System.out.println();
                System.out.println("=================================");
                System.out.println("TABLA #" + i);
                System.out.println("ID: " + id);
                System.out.println("=================================");
                System.out.println(texto);
            }

            page.waitForTimeout(10000);

            browser.close();
        }
    }
}
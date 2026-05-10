package com.delion.intranet.scraper;

import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.WaitUntilState;

public class GacetaPlaywrightTest {

    @Test
    void debeBuscarYLeerTabla() {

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

            // Esperar formulario
            page.waitForSelector("#FormListado");

            // Escribir fechas vía JS
            page.evaluate("""
                () => {
                    document.getElementById('FormListado:calendar1InputDate').value = '01/05/2026';
                    document.getElementById('FormListado:calendar2InputDate').value = '02/05/2026';
                }
            """);

            System.out.println("Fechas escritas");

            // Click en buscar
            page.getByText("Buscar").click();

            System.out.println("Botón buscar presionado");
            
            System.out.println(page.content());

            // Esperar AJAX / render de resultados
            page.waitForTimeout(5000);

            // Buscar filas del tbody
            Locator filas = page.locator("tbody tr");

            int totalFilas = filas.count();

            System.out.println("Total filas encontradas: " + totalFilas);

            // Leer filas
            for (int i = 0; i < totalFilas; i++) {

                Locator fila = filas.nth(i);

                String textoFila = fila.innerText().trim();

                if (!textoFila.isBlank()) {

                    System.out.println("---------------");
                    System.out.println("Fila " + (i + 1));
                    System.out.println(textoFila);
                }
            }

            // Espera visual
            page.waitForTimeout(5000);

            browser.close();
        }
    }
}
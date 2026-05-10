package com.delion.intranet.scraper;

import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.WaitUntilState;

public class GacetaFilasTest {

    @Test
    void debeEncontrarTablaConResultados() {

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

            page.waitForSelector("#FormListado");

            // Fechas
            page.evaluate("""
                () => {

                    const inicio = document.getElementById('FormListado:calendar1InputDate');
                    const fin = document.getElementById('FormListado:calendar2InputDate');

                    inicio.removeAttribute('readonly');
                    fin.removeAttribute('readonly');

                    inicio.value = '01/05/2026';
                    fin.value = '02/05/2026';

                    inicio.dispatchEvent(new Event('change', { bubbles: true }));
                    fin.dispatchEvent(new Event('change', { bubbles: true }));
                }
            """);

            page.waitForTimeout(2000);

            // Buscar
            page.getByText("Buscar").click();

            page.waitForTimeout(8000);

            // Buscar TODAS las tablas
            Locator tablas = page.locator("table");

            int total = tablas.count();

            System.out.println("TOTAL TABLAS: " + total);

            for (int i = 0; i < total; i++) {

                Locator tabla = tablas.nth(i);

                String id = tabla.getAttribute("id");

                if (id == null) {
                    id = "(sin id)";
                }

                int filas = tabla.locator("tr").count();

                System.out.println();
                System.out.println("===========================");
                System.out.println("TABLA #" + i);
                System.out.println("ID: " + id);
                System.out.println("FILAS: " + filas);

                // Mostrar solo tablas grandes
                if (filas > 5) {

                    String texto = tabla.innerText();

                    if (texto.length() > 1500) {
                        texto = texto.substring(0, 1500);
                    }

                    System.out.println("---------------------------");
                    System.out.println(texto);
                }
            }

            page.waitForTimeout(10000);

            browser.close();
        }
    }
}
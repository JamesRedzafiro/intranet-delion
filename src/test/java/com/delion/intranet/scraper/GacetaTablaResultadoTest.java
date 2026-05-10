package com.delion.intranet.scraper;

import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.WaitUntilState;

public class GacetaTablaResultadoTest {

    // DEBUG/MANUAL: falla si no hay conectividad o el sitio no responde.
    // Se deshabilita para que el build/CI no falle.
    @org.junit.jupiter.api.Disabled("Requiere conectividad al sitio objetivo")
    @Test
    void debeInspeccionarTablaResultados() {
        // Test manual/debug: requiere conectividad a Internet y acceso al sitio objetivo.
        // Si el sitio no responde, el test fallará. Para CI, marcarlo como @Disabled o moverlo a un main.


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

            // Fechas
            page.evaluate("""
                () => {

                    const fechaInicio = document.getElementById('FormListado:calendar1InputDate');
                    const fechaFin = document.getElementById('FormListado:calendar2InputDate');

                    fechaInicio.removeAttribute('readonly');
                    fechaFin.removeAttribute('readonly');

                    fechaInicio.value = '04/05/2026';
                    fechaFin.value = '05/05/2026';

                    fechaInicio.dispatchEvent(new Event('input', { bubbles: true }));
                    fechaInicio.dispatchEvent(new Event('change', { bubbles: true }));
                    fechaInicio.dispatchEvent(new Event('blur', { bubbles: true }));

                    fechaFin.dispatchEvent(new Event('input', { bubbles: true }));
                    fechaFin.dispatchEvent(new Event('change', { bubbles: true }));
                    fechaFin.dispatchEvent(new Event('blur', { bubbles: true }));
                }
            """);

            System.out.println("Fechas escritas");

            // Buscar
            // fechas

            page.waitForTimeout(2000);

            // Click buscar
            page.locator("#FormListado\\:btnAceptar").click();

            page.onResponse(response -> {

                System.out.println("RESPONSE:");
                System.out.println(response.url());
            });

            System.out.println("Búsqueda ejecutada");

            // Esperar a que desaparezca el modal "Procesando..."
            page.waitForSelector(
                "#modCargando",
                new Page.WaitForSelectorOptions().setState(com.microsoft.playwright.options.WaitForSelectorState.HIDDEN)
            );

            // Esperar a que exista la tabla de resultados
            page.waitForTimeout(10000);

            System.out.println(page.content());

            // Esperar un poco extra porque JSF es lento y caótico
            page.waitForTimeout(5000);

            // inspeccionar HTML
            Locator tabla = page.locator("#FormListado3\\:formDSD\\:LISTADSDDIN");

            String html = tabla.innerHTML();

            System.out.println("=================================");
            System.out.println("HTML TABLA RESULTADOS");
            System.out.println("=================================");

            // Cortar en bloques de 3000 chars
            int bloque = 3000;

            for (int i = 0; i < html.length(); i += bloque) {

                int fin = Math.min(i + bloque, html.length());

                System.out.println();
                System.out.println("========= BLOQUE =========");
                System.out.println(html.substring(i, fin));
            }

            page.waitForTimeout(10000);

            browser.close();
        }
    }
}
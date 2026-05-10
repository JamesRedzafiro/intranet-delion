package com.delion.intranet.scraper;

import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.WaitUntilState;

//NO TOCAR
//INGRESO DE DATOS PARA BUSQUEDA CORRECTOS

public class GacetaAreaTest {

    @Test
    void debeRealizarBusquedaYExtraerResultados() {

        try (Playwright playwright = Playwright.create()) {

            Browser browser = playwright.chromium().launch(
                    new BrowserType.LaunchOptions()
                            .setHeadless(false)
            );

            Page page = browser.newPage();

            System.out.println("Cargando página...");
            page.navigate(
                    "https://pi.indecopi.gob.pe/gaceta/index.seam",
                    new Page.NavigateOptions()
                            .setWaitUntil(WaitUntilState.DOMCONTENTLOADED)
                            .setTimeout(60000)
            );

            page.waitForSelector("input[id$='btnAceptar']");
            page.waitForTimeout(3000); 

            // 1. Fechas REALES DEL PASADO
            System.out.println("Escribiendo fechas...");
            Locator fechaInicio = page.locator("input[id$='calendar1InputDate']");
            fechaInicio.evaluate("el => el.removeAttribute('readonly')");
            fechaInicio.click();
            fechaInicio.fill("01/04/2024");
            page.keyboard().press("Tab");

            Locator fechaFin = page.locator("input[id$='calendar2InputDate']");
            fechaFin.evaluate("el => el.removeAttribute('readonly')");
            fechaFin.click();
            fechaFin.fill("05/04/2024");
            page.keyboard().press("Tab");

            // 2. Interacción de tecleo humano (Evita el Error 500 y no requiere hacer clic en popups)
            System.out.println("Escribiendo el área letra por letra...");
            Locator comboArea = page.locator("input[id$='cboAreGacetacomboboxField']");
            
            // ¡ESTA ES LA LÍNEA QUE FALTABA! Quitamos el candado readonly al combo
            comboArea.evaluate("el => el.removeAttribute('readonly')");
            
            comboArea.click();
            comboArea.clear(); // Ahora sí podrá limpiar el texto "SELECCIONE.."
            
            // pressSequentially simula a un usuario escribiendo a 50ms por tecla
            comboArea.pressSequentially("SIGNOS DISTINTIVOS", new Locator.PressSequentiallyOptions().setDelay(50));
            
            page.waitForTimeout(1500); // Esperamos a que la página asimile el texto
            page.keyboard().press("Enter"); // Confirmamos como lo haría un usuario
            page.waitForTimeout(1000);

            // 3. Clic en Buscar
            System.out.println("Iniciando búsqueda...");
            page.locator("input[id$='btnAceptar']").click();

            // 4. Modal de carga
            System.out.println("Esperando que el modal de carga termine...");
            page.waitForSelector(
                    "#modCargando",
                    new Page.WaitForSelectorOptions().setState(com.microsoft.playwright.options.WaitForSelectorState.HIDDEN)
            );

            page.waitForTimeout(3000); 

            System.out.println("Extrayendo el contenedor maestro de resultados...");
            Locator panelResultados = page.locator("#panResultado");
            panelResultados.waitFor(new Locator.WaitForOptions().setState(com.microsoft.playwright.options.WaitForSelectorState.VISIBLE));

            String htmlResultados = panelResultados.innerHTML();

            System.out.println("=================================");
            System.out.println("¡BÚSQUEDA EXITOSA!");
            System.out.println("Longitud del HTML extraído: " + htmlResultados.length() + " caracteres.");
            System.out.println("=================================");

            if (htmlResultados.length() > 1500) {
                System.out.println(htmlResultados.substring(0, 1500));
                System.out.println("\n... [HTML TRUNCADO] ...\n");
            } else {
                System.out.println(htmlResultados);
            }

            page.waitForTimeout(5000);
            browser.close();
        }
    }
}
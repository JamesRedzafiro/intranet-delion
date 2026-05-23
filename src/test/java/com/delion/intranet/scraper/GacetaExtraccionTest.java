package com.delion.intranet.scraper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

/**
 * Test solo: ejecuta búsqueda y hace extracción directa desde la tabla.
 */
public class GacetaExtraccionTest {

    private static void guardarHtmlCompleto(String htmlCompleto) {
        try {
            Files.createDirectories(HTML_OFFLINE_PATH.getParent());
            Files.writeString(
                    HTML_OFFLINE_PATH,
                    htmlCompleto,
                    StandardCharsets.UTF_8
            );
        } catch (IOException e) {
            throw new RuntimeException("No se pudo guardar el HTML offline en: " + HTML_OFFLINE_PATH, e);
        }
    }


    private static final Path HTML_OFFLINE_PATH = Path.of("src/main/resources/static/gaceta_offline.html");

    @Test
    void debeExtraerDatosPlanosDesdeHtmlEstructuradosPorCeldas() {
        try (Playwright playwright = Playwright.create()) {
            var browser = playwright.chromium().launch(
                    new com.microsoft.playwright.BrowserType.LaunchOptions()
                            .setHeadless(false)
            );

            Page page = browser.newPage();
            GacetaPage pageHelper = new GacetaPage(page);

            pageHelper.abrir();
            pageHelper.escribirFechas("11/05/2026", "12/05/2026");
            pageHelper.seleccionarAreaSignosDistintivos();
            pageHelper.buscar();

            // Documento completo (por ahora solo para validar que existe contenido)
            String htmlCompleto = page.content();
            Assertions.assertNotNull(htmlCompleto, "El HTML no debe ser null");
            Assertions.assertFalse(htmlCompleto.isBlank(), "El HTML no debe estar vacío");

            // Guardar el HTML para usarlo offline luego
            guardarHtmlCompleto(htmlCompleto);

            // Extracción directa desde la tabla (por ahora para mantener el test funcionando)
            List<String> filasDescripcion = extraerFilasComoStrings(page);


            Assertions.assertNotNull(filasDescripcion, "La lista de filas no debe ser null");
            Assertions.assertFalse(filasDescripcion.isEmpty(), "No se extrajo ninguna fila");

            long conSeparador = filasDescripcion.stream()
                    .filter(s -> s != null && !s.isBlank())
                    .filter(s -> s.contains(" | "))
                    .count();

            Assertions.assertTrue(
                    conSeparador >= Math.min(3, filasDescripcion.size()),
                    "La extracción no parece estructurada por celdas: no aparece suficiente separador ' | '"
            );

            browser.close();
        }
    }

    private List<String> extraerFilasComoStrings(Page page) {
        Locator tablaResultados = page.locator("#FormListado3\\:formDSD\\:LISTADSDDIN");
        if (tablaResultados.count() == 0) {
            tablaResultados = page.locator("#FormListado3\\:formDSD");
        }

        Locator filas = tablaResultados.locator("tbody tr");
        if (filas.count() == 0) {
            filas = tablaResultados.locator("tr");
        }

        List<String> resultados = new ArrayList<>();
        int count = filas.count();

        for (int i = 0; i < count; i++) {
            Locator fila = filas.nth(i);

            Locator celdasTd = fila.locator("td");
            Locator celdasTh = fila.locator("th");
            boolean tieneTd = celdasTd.count() > 0;
            Locator celdas = tieneTd ? celdasTd : celdasTh;

            int numCeldas = celdas.count();
            if (numCeldas == 0) {
                continue;
            }

            List<String> valores = new ArrayList<>(numCeldas);
            for (int c = 0; c < numCeldas; c++) {
                String v = celdas.nth(c).innerText();
                v = v == null ? "" : v.trim();
                valores.add(v);
            }

            boolean filaTieneContenido = valores.stream().anyMatch(s -> s != null && !s.isBlank());
            if (!filaTieneContenido) {
                continue;
            }

            resultados.add(String.join(" | ", valores));
        }

        return resultados;
    }
}


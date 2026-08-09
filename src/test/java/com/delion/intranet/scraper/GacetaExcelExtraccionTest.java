package com.delion.intranet.scraper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import org.junit.jupiter.api.Assertions;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

public class GacetaExcelExtraccionTest {

    private static final Path EXCEL_DIR = Path.of("src/main/resources/static/descargas/excel");

    @Test
    void debeDescargarExcelStaticEnDescargasExcel() {
        try (Playwright playwright = Playwright.create()) {
            var browser = playwright.chromium().launch(
                    new com.microsoft.playwright.BrowserType.LaunchOptions().setHeadless(false));

            Page page = browser.newPage();
            GacetaPage gacetaPage = new GacetaPage(page);

            // 1. Calcular dinámicamente las fechas de "ayer" y "hoy"
            LocalDate hoy = LocalDate.now();
            LocalDate ayer = hoy.minusDays(1);
            
            // Formato que acepta la página web (dd/MM/yyyy)
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            String strAyer = ayer.format(formatter);
            String strHoy = hoy.format(formatter);

            // 2. Interacción con la página a través del POM
            gacetaPage.abrir();
            
            // Pasamos las fechas dinámicas al formulario
            gacetaPage.escribirFechas(strAyer, strHoy);
            
            gacetaPage.seleccionarAreaSignosDistintivos();
            gacetaPage.buscar();

            // 3. Descargar el archivo pasándole las fechas para armar el nombre
            Path archivoDescargado = gacetaPage.descargarExcel(EXCEL_DIR, strAyer, strHoy);

            // Aserciones
            assertTrue(Files.exists(archivoDescargado),
                    "No se encontró el Excel descargado en: " + archivoDescargado.toAbsolutePath());

            System.out.println("Descarga exitosa validada en: " + archivoDescargado.toString());
            // Si lo corres hoy y ayer fue 3 de agosto, imprimirá algo como: 
            // Descarga exitosa validada en: src\main\resources\static\descargas\excel\Gaceta_03-08-2026_al_04-08-2026.xls

            browser.close();
        } catch (Exception e) {
            Assertions.fail("Fallo al descargar Excel para la gaceta: " + e.getMessage());
        }
    }
}
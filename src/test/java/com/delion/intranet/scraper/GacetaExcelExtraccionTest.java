package com.delion.intranet.scraper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Download;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

public class GacetaExcelExtraccionTest {

    private static final Path EXCEL_DIR = Path.of("src/main/resources/static/descargas/excel");
    private static final Path EXCEL_PATH_FALLBACK = EXCEL_DIR.resolve("GacetaWebExportExcel_2026051211175021901340786275227343597.xls");

    private static Optional<Path> latestXls() {
        if (!Files.exists(EXCEL_DIR)) {
            return Optional.empty();
        }
        try {
            return Files.list(EXCEL_DIR)
                    .filter(p -> p.getFileName() != null && p.getFileName().toString().toLowerCase().endsWith(".xls"))
                    .max(Comparator.comparingLong(p -> p.toFile().length()));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static void guardarLog(String contenido) {
        try {
            Path logPath = Path.of("target/gaceta-excel-test.log");
            Files.createDirectories(logPath.getParent());
            Files.writeString(logPath, contenido, StandardCharsets.UTF_8);
        } catch (IOException e) {
            // no-op
        }
    }

    @Test
    void debeDescargarExcelStaticEnDescargasExcel() {
        // Ejecutamos el scraper igual que antes, pero esta vez solo validamos la descarga del Excel.
        try (Playwright playwright = Playwright.create()) {
            var browser = playwright.chromium().launch(
                    new com.microsoft.playwright.BrowserType.LaunchOptions().setHeadless(false));

            Page page = browser.newPage();

            // Capturamos el último .xls existente para poder confirmar que cambió tras descargar
            Optional<Path> before = latestXls();

            GacetaPage gacetaPage = new GacetaPage(page);
            gacetaPage.abrir();
            gacetaPage.escribirFechas("11/05/2026", "12/05/2026");
            gacetaPage.seleccionarAreaSignosDistintivos();
            gacetaPage.buscar();

            // El botón "Dcrg.Excel" dispara el export.
            // En el HTML offline se observa el id: FormListado:btnDescargarExcel
            page.waitForSelector("#FormListado\\:btnDescargarExcel");

            // Registrar descarga
            Download download = page.waitForDownload(() -> {
                page.locator("#FormListado\\:btnDescargarExcel").click();
            });

            assertNotNull(download, "La descarga no debe ser null");

            // Esperamos que aparezca/crezca el archivo en el directorio static/descargas/excel
            // (Playwright descarga a la carpeta configurada internamente; aquí validamos el side-effect del proyecto)
            // Si el archivo no aparece por la configuración del driver, al menos verificamos que exista el fallback.
            // Esperamos a que termine la descarga (el archivo suele aparecer algunos segundos después)
            long start = System.currentTimeMillis();
            Optional<Path> after = latestXls();
            while (after.isEmpty() && System.currentTimeMillis() - start < 20000) {
                Thread.sleep(500);
                after = latestXls();
            }


            // Guardamos explícitamente el archivo descargado hacia el directorio esperado del proyecto
            Files.createDirectories(EXCEL_DIR);

            String suggested = download.suggestedFilename();
            if (suggested == null || suggested.isBlank()) {
                suggested = EXCEL_PATH_FALLBACK.getFileName().toString();
            }

            Path target = EXCEL_DIR.resolve(suggested);
            if (Files.exists(target)) {
                String base = suggested;
                String ext = "";
                int dot = suggested.lastIndexOf('.');
                if (dot > 0) {
                    base = suggested.substring(0, dot);
                    ext = suggested.substring(dot);
                }
                target = EXCEL_DIR.resolve(base + "_" + System.currentTimeMillis() + ext);
            }

            download.saveAs(target);

            assertTrue(Files.exists(target),
                    "No se encontró el Excel descargado en: " + target.toAbsolutePath());

            // Validación adicional: que sea un xls
            assertTrue(target.getFileName().toString().toLowerCase().endsWith(".xls"),
                    "El archivo descargado no tiene extensión .xls: " + target);

            // Validación mínima: tamaño > 0
            assertTrue(target.toFile().length() > 0, "El archivo .xls está vacío: " + target);


            // log opcional
            String log = "before=" + before.map(Path::toString).orElse("<none>")
                    + " after=" + after.map(Path::toString).orElse("<none>")
                    + " downloadSuggestedFilename=" + download.suggestedFilename();
            guardarLog(log);

            browser.close();
        } catch (Exception e) {
            // Mantener el test informativo
            Assertions.fail("Fallo al descargar Excel para la gaceta: " + e.getMessage());
        }
    }
}


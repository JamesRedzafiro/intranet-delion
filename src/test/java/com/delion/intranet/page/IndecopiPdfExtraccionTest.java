package com.delion.intranet.page;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

public class IndecopiPdfExtraccionTest {

    private final Path DIRECTORIO_DESCARGAS = Paths.get("ai-service/data/resoluciones_pdf/2026");

    @Test
    void debeDescargarPdfsParaDataset() throws Exception {
        com.microsoft.playwright.Playwright playwright = com.microsoft.playwright.Playwright.create();
        com.microsoft.playwright.Browser browser = playwright.chromium().launch(new com.microsoft.playwright.BrowserType.LaunchOptions().setHeadless(true));
        com.microsoft.playwright.Page page = browser.newPage();

        IndecopiPropiedadIntelectualPage p = new IndecopiPropiedadIntelectualPage(page);
        p.abrirBuscadorYActivarFormulario();

        // 1. Probar 2024
        p.buscarPorPalabraYAnio("marca denominativa", "2024");
        Object total2024 = page.evaluate("() => {" +
            "let all = Array.from(document.querySelectorAll('span, td, div')).filter(e => e.innerText && e.innerText.includes('Total de Resoluciones encontradas'));" +
            "return all.length > 0 ? all[0].innerText.trim() : 'NO ENCONTRADO';" +
        "}");
        System.out.println(">>> TOTAL INDECOPI 2024: " + total2024);

        // 2. Probar 2025
        p.buscarPorPalabraYAnio("marca denominativa", "2025");
        Object total2025 = page.evaluate("() => {" +
            "let all = Array.from(document.querySelectorAll('span, td, div')).filter(e => e.innerText && e.innerText.includes('Total de Resoluciones encontradas'));" +
            "return all.length > 0 ? all[0].innerText.trim() : 'NO ENCONTRADO';" +
        "}");
        System.out.println(">>> TOTAL INDECOPI 2025: " + total2025);

        // 3. Probar 2026
        p.buscarPorPalabraYAnio("marca denominativa", "2026");
        Object total2026 = page.evaluate("() => {" +
            "let all = Array.from(document.querySelectorAll('span, td, div')).filter(e => e.innerText && e.innerText.includes('Total de Resoluciones encontradas'));" +
            "return all.length > 0 ? all[0].innerText.trim() : 'NO ENCONTRADO';" +
        "}");
        System.out.println(">>> TOTAL INDECOPI 2026: " + total2026);

        browser.close();
        playwright.close();
    }
}
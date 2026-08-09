package com.delion.intranet.page;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

public class IndecopiPdfExtraccionTest {

    private Playwright playwright;
    private Browser browser;
    private Page page;
    
    // Definimos una carpeta temporal en "target" para no ensuciar tu repositorio principal
    private final Path DIRECTORIO_DESCARGAS = Paths.get("target/descargas_indecopi_test");

    @BeforeEach
    void setUp() throws Exception {
        // Inicializamos Playwright en modo visible (headless=false) para que veas la magia
        playwright = Playwright.create();
        browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(false));
        page = browser.newPage();
        
        // Nos aseguramos de que el directorio exista antes de descargar
        Files.createDirectories(DIRECTORIO_DESCARGAS);
    }

    @AfterEach
    void tearDown() {
        // Buenas prácticas de QA: siempre cerrar los recursos 
        if (browser != null) browser.close();
        if (playwright != null) playwright.close();
    }

    @Test
    void debeDescargarPdfsParaDataset() throws Exception {
        IndecopiPropiedadIntelectualPage indecopiPage = new IndecopiPropiedadIntelectualPage(page);

        // 1. Navegar, activar la pestaña y buscar
        indecopiPage.abrirBuscadorYActivarFormulario();
        indecopiPage.buscarPorPalabra("riesgo de confusión");

        // 2. Extraer mediante un bucle (Paginación)
        int paginasAExtraer = 4; // Cambia este número según cuántos PDFs quieras (4 pags = ~100 PDFs)
        int paginaActual = 1;

        do {
            System.out.println("--- Extrayendo PDFs de la página " + paginaActual + " ---");
            indecopiPage.descargarResoluciones(DIRECTORIO_DESCARGAS.toString());
            paginaActual++;
            
            // Si ya llegamos al límite, rompemos el bucle antes de hacer clic en Siguiente
            if (paginaActual > paginasAExtraer) {
                break;
            }
            
        // El bucle continuará MIENTRAS el método irASiguientePagina devuelva true (es decir, mientras exista el botón '>')
        } while (indecopiPage.irASiguientePagina());

        // 3. Validación Final QA
        long cantidadArchivos = Files.list(DIRECTORIO_DESCARGAS)
                .filter(p -> p.toString().toLowerCase().endsWith(".pdf"))
                .count();

        System.out.println("🎉 ¡Extracción finalizada! Total de PDFs recolectados: " + cantidadArchivos);
        assertTrue(cantidadArchivos > 0, "Deberíamos tener un buen lote de PDFs para la IA.");
    }
}
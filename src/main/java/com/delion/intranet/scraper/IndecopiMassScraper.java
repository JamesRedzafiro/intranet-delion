package com.delion.intranet.scraper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

import com.delion.intranet.page.IndecopiPropiedadIntelectualPage;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

/**
 * Motor Autónomo y Desatendido de Extracción Masiva de Resoluciones de INDECOPI.
 * Ejecuta en segundo plano (Headless) explorando múltiples páginas y consultas
 * de alta concentración de marcas denominativas puras.
 */
public class IndecopiMassScraper {

    public static final Path DIRECTORIO_BASE = Paths.get("ai-service/data/resoluciones_pdf");

    // Años específicos indicados por el usuario para extraer las 1,189 resoluciones (2026: 245, 2025: 568, 2024: 376)
    public static final List<String> ANIOS_OBJETIVO = Arrays.asList("2026", "2025", "2024");
    public static final String CONSULTA_PRINCIPAL = "marca denominativa";

    public static void main(String[] args) {
        String anioParam = System.getProperty("anio", null);
        List<String> aniosAProcesar = (anioParam != null && !anioParam.isBlank())
                ? Arrays.stream(anioParam.trim().split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .toList()
                : ANIOS_OBJETIVO;

        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "true"));

        System.out.println("================================================================================");
        System.out.println("  INICIANDO MOTOR DE DESCARGA MASIVA POR AÑOS");
        System.out.println("  Años a procesar: " + aniosAProcesar);
        System.out.println("  Consulta: \"" + CONSULTA_PRINCIPAL + "\"");
        System.out.println("  Modo headless: " + headless);
        System.out.println("  Directorio base: " + DIRECTORIO_BASE.toAbsolutePath());
        System.out.println("================================================================================");

        ejecutarScrapingMasivo(aniosAProcesar, headless);
    }

    public static void ejecutarScrapingMasivo(List<String> anios, boolean headless) {
        try {
            Files.createDirectories(DIRECTORIO_BASE);
            for (String a : anios) {
                Files.createDirectories(DIRECTORIO_BASE.resolve(a));
            }
        } catch (Exception e) {
            System.err.println("Error creando directorios de PDFs: " + e.getMessage());
            return;
        }

        Playwright playwright = null;
        Browser browser = null;
        Page page = null;

        try {
            playwright = Playwright.create();
            browser = lanzarNavegador(playwright, headless);
            page = browser.newPage();

            IndecopiPropiedadIntelectualPage indecopiPage = new IndecopiPropiedadIntelectualPage(page);

            for (String anio : anios) {
                Path dirAnio = DIRECTORIO_BASE.resolve(anio);
                long totalGuardadasAnio = contarPdfsEnDirectorio(dirAnio);

                System.out.println("\n================================================================================");
                System.out.println("▶ INICIANDO DESCARGA DEL AÑO: " + anio);
                System.out.println("  Carpeta: " + dirAnio.toAbsolutePath());
                System.out.println("  Resoluciones ya presentes en carpeta: " + totalGuardadasAnio);
                System.out.println("================================================================================");

                try {
                    indecopiPage.abrirBuscadorYActivarFormulario();
                    indecopiPage.buscarPorPalabraYAnio(CONSULTA_PRINCIPAL, anio);

                    int pagina = 1;
                    int maxPaginasPorAnio = 50; // Cubre hasta 1,250 resoluciones por año a 25/pág

                    do {
                        System.out.println("\n  📄 [Año " + anio + " - Página " + pagina + "] Descargando resoluciones...");
                        int nuevasEnPagina = indecopiPage.descargarResoluciones(dirAnio.toString());

                        totalGuardadasAnio = contarPdfsEnDirectorio(dirAnio);
                        System.out.println("  📊 [Año " + anio + " - Pág " + pagina + "] Nuevas guardadas: " + nuevasEnPagina + " | Total año " + anio + ": " + totalGuardadasAnio);

                        if (pagina >= maxPaginasPorAnio) {
                            System.out.println("Alcanzado límite de páginas configurado para año " + anio);
                            break;
                        }

                        pagina++;
                    } while (indecopiPage.irASiguientePagina());

                    System.out.println("✅ Finalizado año " + anio + " con " + totalGuardadasAnio + " resoluciones descargadas.");

                } catch (Exception e) {
                    System.err.println("⚠️ Error transitorio durante el año " + anio + ": " + e.getMessage());
                    System.out.println("Reiniciando sesión del navegador para continuar...");
                    try {
                        if (page != null) page.close();
                        page = browser.newPage();
                        indecopiPage = new IndecopiPropiedadIntelectualPage(page);
                    } catch (Exception recovEx) {
                        System.err.println("Error al reiniciar página: " + recovEx.getMessage());
                    }
                }
            }

        } catch (Exception e) {
            System.err.println("Error fatal en el scraper masivo: " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (browser != null) browser.close();
            if (playwright != null) playwright.close();
        }

        long totalGeneral = contarTotalPdfs();
        System.out.println("\n================================================================================");
        System.out.println("  DESCARGA MASIVA FINALIZADA");
        System.out.println("  Total general de resoluciones acumuladas: " + totalGeneral);
        for (String a : anios) {
            System.out.println("   - Año " + a + ": " + contarPdfsEnDirectorio(DIRECTORIO_BASE.resolve(a)) + " PDFs");
        }
        System.out.println("================================================================================");
    }

    private static Browser lanzarNavegador(Playwright playwright, boolean headless) {
        return playwright.chromium().launch(new BrowserType.LaunchOptions()
                .setHeadless(headless)
                .setArgs(Arrays.asList(
                    "--disable-dev-shm-usage",
                    "--no-sandbox",
                    "--disable-gpu"
                )));
    }

    public static long contarPdfsEnDirectorio(Path dir) {
        try {
            if (!Files.exists(dir)) return 0;
            return Files.list(dir)
                    .filter(p -> p.toString().toLowerCase().endsWith(".pdf"))
                    .count();
        } catch (Exception e) {
            return 0;
        }
    }

    public static long contarTotalPdfs() {
        try {
            if (!Files.exists(DIRECTORIO_BASE)) return 0;
            return Files.walk(DIRECTORIO_BASE)
                    .filter(p -> Files.isRegularFile(p) && p.toString().toLowerCase().endsWith(".pdf"))
                    .count();
        } catch (Exception e) {
            return 0;
        }
    }
}

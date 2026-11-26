package com.delion.intranet.page;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

public class IndecopiPropiedadIntelectualPage {
    private final Page page;
    private final Set<String> descartadasCache = Collections.synchronizedSet(new HashSet<>());
    private Path archivoDescartadas = null;
    private int paginaActual = 1;

    // 📌 Selectores estables (DOM)
    // Selector exacto extraído manualmente del DOM
    private final String tabSignosDistintivos = "a[id='FormListado1:bsqd-2']";
    private final String keywordInput = "input[id='FormListado1:txtTextoBusqueda']";
    private final String buscarBtn = "input[id='FormListado1:b_RealizaBusqueda']";
    private final String spinner = "div[id='form:ajaxStatus'] .ui-icon-loading";
    private final String comboRegistros = "select[id*='registrosPorPagina']";
    // Selector basado en la función JavaScript o la imagen del icono
    private final String pdfLinks = "span[onclick*='descargarDocumento']";

    public IndecopiPropiedadIntelectualPage(Page page) {
        this.page = page;
    }

    public void abrirBuscadorYActivarFormulario() {
        page.navigate("https://jurisprudencia.indecopi.gob.pe/buscadorResoluciones/propiedad-intelectual.seam");
        
        System.out.println("Cerrando modal inicial...");
        page.waitForTimeout(1000); 
        page.keyboard().press("Escape"); 
        
        System.out.println("Navegando a INDECOPI y activando pestaña de Signos Distintivos...");
        page.locator(tabSignosDistintivos).click();
        
        page.waitForSelector(spinner, new Page.WaitForSelectorOptions()
                .setState(WaitForSelectorState.HIDDEN));
        page.waitForTimeout(500);
    }

    public void seleccionarAnio(String anio) {
        try {
            System.out.println("Configurando año: " + anio);
            String currentYear = (String) page.evaluate("() => { " +
                "let el = document.getElementById('FormListado1:cmd_vc_distcomboboxValue'); " +
                "return el ? el.value : ''; " +
            "}");
            if (!anio.equals(currentYear)) {
                System.out.println("Cambiando año de " + currentYear + " a " + anio);
                page.locator("input[id='FormListado1:cmd_vc_distcomboboxButton']").click();
                page.waitForTimeout(300);
                page.locator("div[id='FormListado1:cmd_vc_distlist'] span.rich-combobox-item")
                    .getByText(anio, new Locator.GetByTextOptions().setExact(true))
                    .click();
                page.waitForTimeout(400);
            }
        } catch (Exception e) {
            System.out.println("Aviso al seleccionar año: " + e.getMessage());
        }
    }

    public void buscarPorPalabraYAnio(String palabraClave, String anio) {
        this.paginaActual = 1;
        seleccionarAnio(anio);
        System.out.println("Ingresando búsqueda: '" + palabraClave + "' para año " + anio);
        page.locator(keywordInput).fill(palabraClave);
        
        System.out.println("Haciendo clic en Buscar...");
        page.locator(buscarBtn).click();

        try {
            page.waitForSelector(spinner, new Page.WaitForSelectorOptions().setState(WaitForSelectorState.HIDDEN));
            page.waitForSelector("div[id='panResultado']", new Page.WaitForSelectorOptions()
                    .setState(WaitForSelectorState.VISIBLE).setTimeout(25000));
            page.waitForTimeout(3500);
        } catch (Exception e) {
            System.out.println("Aviso al esperar panResultado: " + e.getMessage());
        }
    }

    public void buscarPorFiltros(String palabraClave, String fechaDesde, String fechaHasta) {
        System.out.println("Ingresando parámetros de búsqueda...");
        
        // ¡ACTUALIZADO! Selector correcto para el campo de búsqueda
        page.locator("input[id='FormListado1:txtTextoBusqueda']").fill(palabraClave); 
        

        page.locator(buscarBtn).click();

        // 3. Esperar a que termine la búsqueda
        page.waitForSelector(spinner, new Page.WaitForSelectorOptions()
                .setState(WaitForSelectorState.HIDDEN));
    }

    public void descartarModalesSiExisten() {
        try {
            Locator modal = page.locator("div[id*='modalError']");
            if (modal.count() > 0 && modal.first().isVisible()) {
                System.out.println("Aviso/Modal detectado en INDECOPI. Descartándolo...");
                page.keyboard().press("Escape");
                page.evaluate("() => { " +
                    "document.querySelectorAll('[id*=\"modalError\"]').forEach(e => e.style.display = 'none'); " +
                    "document.querySelectorAll('.rich-mpnl-mask-div').forEach(e => e.style.display = 'none'); " +
                "}");
                page.waitForTimeout(500);
            }
        } catch (Exception ignored) {}
    }

    public void mostrarCienResultados() {
        try {
            System.out.println("Ampliando la tabla a 100 resultados...");
            Locator combo = page.locator(comboRegistros).first();
            if (combo.isVisible()) {
                combo.selectOption("100");
                page.waitForSelector(spinner, new Page.WaitForSelectorOptions()
                        .setState(WaitForSelectorState.HIDDEN));
                page.waitForTimeout(1500);
            }
        } catch (Exception e) {
            System.out.println("No se pudo seleccionar 100 registros: " + e.getMessage());
        }
    }

    public void inspeccionarTablaResultados() {
        try {
            System.out.println("=== INSPECCIONANDO TABLA INDECOPI ===");
            Locator ths = page.locator("table th, table td.rich-table-headercell");
            for (int i = 0; i < ths.count(); i++) {
                System.out.println("Columna [" + i + "]: " + ths.nth(i).innerText().trim());
            }
            Locator rows = page.locator("table tr.rich-table-row, table tr[id*='tablaResultados']");
            int rCount = Math.min(5, rows.count());
            for (int i = 0; i < rCount; i++) {
                System.out.println("Fila [" + i + "]: " + rows.nth(i).innerText().replaceAll("\\s+", " ").trim());
            }
            // Also inspect selects on page
            Locator selects = page.locator("select");
            for (int i = 0; i < selects.count(); i++) {
                System.out.println("Select [" + i + "] id=" + selects.nth(i).getAttribute("id") + " text=" + selects.nth(i).innerText().replaceAll("\\s+", " "));
            }
        } catch (Exception e) {
            System.out.println("Error inspeccionando tabla: " + e.getMessage());
        }
    }

    private static final java.util.regex.Pattern URL_TOKEN_PATTERN = 
            java.util.regex.Pattern.compile("descargarDocumento\\('([^']+)'\\)");
    private static final java.util.regex.Pattern FILENAME_PATTERN = 
            java.util.regex.Pattern.compile("filename=\"?([^\";]+)\"?");

    public int descargarResoluciones(String directorioDestino) {
        Path destPath = Paths.get(directorioDestino);
        try {
            Files.createDirectories(destPath);
        } catch (Exception ignored) {}

        @SuppressWarnings("unchecked")
        List<String> onclicks = (List<String>) page.evaluate("() => {" +
            "let spans = Array.from(document.querySelectorAll(\"span[onclick*='descargarDocumento']\"));" +
            "return spans.map(s => s.getAttribute('onclick') || '');" +
        "}");

        int cantidadPdfs = onclicks.size();
        int guardadas = 0;

        System.out.println("Se encontraron " + cantidadPdfs + " resoluciones en la página. Descargando mediante conexión HTTP directa...");

        for (int i = 0; i < cantidadPdfs; i++) {
            String onclick = onclicks.get(i);
            java.util.regex.Matcher m = URL_TOKEN_PATTERN.matcher(onclick);
            if (!m.find()) continue;

            String relUrl = m.group(1);
            String fullUrl = "https://jurisprudencia.indecopi.gob.pe" + relUrl;

            try {
                APIResponse resp = page.request().get(fullUrl);
                if (resp.status() == 200 && resp.body().length > 1000) {
                    String cd = resp.headers().get("content-disposition");
                    String nombre = null;
                    if (cd != null) {
                        java.util.regex.Matcher fnMatcher = FILENAME_PATTERN.matcher(cd);
                        if (fnMatcher.find()) {
                            nombre = fnMatcher.group(1).trim().replace("\"", "");
                        }
                    }
                    if (nombre == null || nombre.isBlank()) {
                        nombre = "doc_" + (System.currentTimeMillis() + "_" + i) + ".pdf";
                    }

                    Path finalFile = destPath.resolve(nombre);
                    if (Files.exists(finalFile)) {
                        System.out.println("⏩ [YA EXISTE (" + (i + 1) + "/" + cantidadPdfs + ")]: " + nombre);
                        continue;
                    }

                    Files.write(finalFile, resp.body());
                    guardadas++;
                    System.out.println("✅ [DESCARGADA (" + (i + 1) + "/" + cantidadPdfs + ")]: " + nombre + " (" + resp.body().length + " bytes)");
                } else {
                    System.err.println("⚠️ Respuesta no válida (" + resp.status() + ", bytes=" + resp.body().length + ") para: " + fullUrl);
                }
            } catch (Exception e) {
                System.err.println("Aviso al descargar resolución " + (i + 1) + ": " + e.getMessage());
            }
        }

        return guardadas;
    }

    public int descargarResolucionesDenominativas(String directorioDestino) {
        return descargarResoluciones(directorioDestino);
    }

    public void buscarPorPalabra(String palabraClave) {
        System.out.println("Ingresando palabra clave: " + palabraClave);
        page.locator(keywordInput).fill(palabraClave);
        
        System.out.println("Haciendo clic en Buscar...");
        page.locator(buscarBtn).click();

        System.out.println("Esperando a que el servidor de INDECOPI procese los resultados...");
        try {
            page.waitForSelector(spinner, new Page.WaitForSelectorOptions().setState(WaitForSelectorState.HIDDEN));
            page.waitForSelector("div[id='panResultado']", new Page.WaitForSelectorOptions()
                    .setState(WaitForSelectorState.VISIBLE).setTimeout(15000));
        } catch (Exception e) {
            System.out.println("Aviso al esperar panResultado: " + e.getMessage());
        }
    }

    public boolean irASiguientePagina() {
        descartarModalesSiExisten();
        int siguientePagina = paginaActual + 1;

        String filaActual = (String) page.evaluate("() => { " +
            "let r = document.querySelector(\"span[onclick*='descargarDocumento']\"); " +
            "return r ? r.closest('tr').innerText.replace(/\\s+/g, ' ').trim() : ''; " +
        "}");

        // 1. Click en el scroller inferior (j_id158) para actualizar la página en la sesión JSF
        Boolean clickeado = (Boolean) page.evaluate("sig => { " +
            "let links = Array.from(document.querySelectorAll('a[id*=\"j_id158\"][id$=\"cmlPage\"]')); " +
            "let target = links.find(l => l.innerText.trim() === String(sig)); " +
            "if (target) { target.click(); return true; } " +
            "let nextBtn = links.find(l => l.innerText.trim() === '>'); " +
            "if (nextBtn) { nextBtn.click(); return true; } " +
            "return false; " +
        "}", siguientePagina);

        if (Boolean.TRUE.equals(clickeado)) {
            System.out.println("Avanzando de página " + paginaActual + " a página " + siguientePagina + "...");

            // 2. Dar 1.5s para que el submit del scroller llegue al servidor
            page.waitForTimeout(1500);

            // 3. Disparar b_RealizaBusqueda explícitamente para garantizar el refresco de la tabla
            page.evaluate("() => { " +
                "let btn = document.getElementById('FormListado1:b_RealizaBusqueda'); " +
                "if (btn) btn.click(); " +
            "}");
            
            // 4. Esperar a que la tabla se actualice con la nueva fila
            try {
                page.waitForFunction("oldRow => { " +
                    "let r = document.querySelector(\"span[onclick*='descargarDocumento']\"); " +
                    "let curRow = r ? r.closest('tr').innerText.replace(/\\s+/g, ' ').trim() : ''; " +
                    "return curRow !== oldRow && curRow.length > 0; " +
                "}", filaActual, new Page.WaitForFunctionOptions().setTimeout(15000));
                
                paginaActual = siguientePagina;
                page.waitForTimeout(1000);
                return true;
            } catch (Exception e) {
                System.out.println("No hubo cambio de fila (última página alcanzada para este año).");
                return false;
            }
        } else {
            System.out.println("No se encontraron más páginas en el listado.");
            return false;
        }
    }
}
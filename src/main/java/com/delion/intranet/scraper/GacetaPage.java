package com.delion.intranet.scraper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

public class GacetaPage {

    private final Page page;

    public GacetaPage(Page page) {
        this.page = page;
    }

    public void abrir() {
        page.navigate("https://pi.indecopi.gob.pe/gaceta/index.seam");
        page.waitForSelector("input[id$='btnAceptar']");
    }

    public void escribirFechas(String inicio, String fin) {
        Locator fechaInicio = page.locator("input[id$='calendar1InputDate']");
        fechaInicio.evaluate("el => el.removeAttribute('readonly')");
        fechaInicio.fill(inicio);

        Locator fechaFin = page.locator("input[id$='calendar2InputDate']");
        fechaFin.evaluate("el => el.removeAttribute('readonly')");
        fechaFin.fill(fin);
    }

    public void seleccionarAreaSignosDistintivos() {
        Locator comboArea = page.locator("input[id$='cboAreGacetacomboboxField']");

        comboArea.evaluate("el => el.removeAttribute('readonly')");
        comboArea.click();
        comboArea.clear();

        comboArea.pressSequentially(
                "SIGNOS DISTINTIVOS",
                new Locator.PressSequentiallyOptions().setDelay(80)
        );

        page.waitForTimeout(2500);

        // fuerza aparición del dropdown con interacción real
        page.keyboard().press("ArrowDown");
        page.waitForTimeout(500);
        page.keyboard().press("Enter");
        page.waitForTimeout(1500);
        System.out.println("ÁREA FINAL: " + comboArea.inputValue());
    }

    public void buscar() {
        page.locator("input[id$='btnAceptar']").click();

        page.waitForSelector(
                "#modCargando",
                new Page.WaitForSelectorOptions()
                        .setState(
                            com.microsoft.playwright.options.WaitForSelectorState.HIDDEN
                        )
        );

        page.waitForTimeout(3000);
    }

    public String obtenerHtmlResultados() {
        Locator panelResultados = page.locator("#panResultado");
        panelResultados.waitFor();
        return panelResultados.innerHTML();
    }
    
    /**
     * Hace clic en el botón de descarga, espera a que finalice y guarda el archivo Excel
     * con un nombre basado en el rango de fechas.
     * @param directorioDestino Ruta donde se guardará el archivo descargado.
     * @param fechaInicio Fecha de inicio de la búsqueda (ej. "03/08/2026")
     * @param fechaFin Fecha de fin de la búsqueda (ej. "04/08/2026")
     * @return Path con la ruta exacta del archivo guardado.
     * @throws IOException Si ocurre un error al crear directorios o guardar el archivo.
     */
    public Path descargarExcel(Path directorioDestino, String fechaInicio, String fechaFin) throws IOException {
        // Esperar al botón de descarga
        page.waitForSelector("#FormListado\\:btnDescargarExcel");

        // Registrar la descarga mientras se hace clic
        Download download = page.waitForDownload(() -> {
            page.locator("#FormListado\\:btnDescargarExcel").click();
        });

        // Crear directorios si no existen
        Files.createDirectories(directorioDestino);

        // Limpiar las fechas para que sean válidas en nombres de archivos (cambiar '/' por '-')
        String inicioLimpio = fechaInicio.replace("/", "-");
        String finLimpio = fechaFin.replace("/", "-");
        
        // Crear el nombre personalizado
        String nombreArchivo = "Gaceta_" + inicioLimpio + "_al_" + finLimpio + ".xls";
        
        Path target = directorioDestino.resolve(nombreArchivo);
        
        // Manejo de nombres duplicados (por si ejecutas el test varias veces el mismo día)
        if (Files.exists(target)) {
            nombreArchivo = "Gaceta_" + inicioLimpio + "_al_" + finLimpio + "_" + System.currentTimeMillis() + ".xls";
            target = directorioDestino.resolve(nombreArchivo);
        }

        // Guardar el archivo
        download.saveAs(target);
        
        return target;
    }
    
}
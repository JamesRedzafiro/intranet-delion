package com.delion.intranet.page;

import java.nio.file.Paths;

import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

public class IndecopiPropiedadIntelectualPage {
    private final Page page;

    // 📌 Selectores estables (DOM)
    // Selector exacto extraído manualmente del DOM
    private final String tabSignosDistintivos = "a[id='FormListado1:bsqd-2']";
    private final String keywordInput = "input[id='FormListado1:txtTextoBusqueda']";
    private final String buscarBtn = "input[id='FormListado1:b_RealizaBusqueda']";
    private final String spinner = "div[id='form:ajaxStatus'] .ui-icon-loading";
    private final String comboRegistros = "select[id='form:tablaResultados:registrosPorPagina']";
    // Selector basado en la función JavaScript o la imagen del icono
    private final String pdfLinks = "span[onclick*='descargarDocumento']";

    public IndecopiPropiedadIntelectualPage(Page page) {
        this.page = page;
    }

    public void abrirBuscadorYActivarFormulario() {
        page.navigate("https://servicio.indecopi.gob.pe/buscadorResoluciones/propiedad-intelectual.seam");
        
        System.out.println("Cerrando modal inicial...");
        // Le damos 1 segundo al modal para que termine de aparecer
        page.waitForTimeout(1000); 
        // Simulamos presionar la tecla Escape para cerrar el pop-up
        page.keyboard().press("Escape"); 
        
        System.out.println("Navegando a INDECOPI y activando pestaña de Signos Distintivos...");
        // 1. Clic en la pestaña para revelar el formulario
        page.locator(tabSignosDistintivos).click();
        
        // 2. Esperar a que el spinner desaparezca para asegurar que el formulario es interactuable
        page.waitForSelector(spinner, new Page.WaitForSelectorOptions()
                .setState(WaitForSelectorState.HIDDEN));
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

    public void mostrarCienResultados() {
        System.out.println("Ampliando la tabla a 100 resultados...");
        page.selectOption(comboRegistros, "100");

        // 4. Esperar a que la tabla se recargue con los 100 registros
        page.waitForSelector(spinner, new Page.WaitForSelectorOptions()
                .setState(WaitForSelectorState.HIDDEN));
    }

    public void descargarResoluciones(String directorioDestino) {
        Locator enlacesPdf = page.locator(pdfLinks);
        int cantidadPdfs = enlacesPdf.count();

        System.out.println("Se encontraron " + cantidadPdfs + " resoluciones. Iniciando descarga...");

        for (int i = 0; i < cantidadPdfs; i++) {
            Locator enlaceActual = enlacesPdf.nth(i);
            
            // Atrapamos la descarga gestionada por el navegador
            Download download = page.waitForDownload(enlaceActual::click);
            String nombreSugerido = download.suggestedFilename();
            
            download.saveAs(Paths.get(directorioDestino, nombreSugerido));
            System.out.println("✅ Descargado: " + nombreSugerido);
        }
    }

    public void buscarPorPalabra(String palabraClave) {
        System.out.println("Ingresando palabra clave: " + palabraClave);
        page.locator(keywordInput).fill(palabraClave);
        
        System.out.println("Haciendo clic en Buscar...");
        page.locator(buscarBtn).click();

        System.out.println("Esperando a que el servidor de INDECOPI procese los resultados...");
        // Esperamos explícitamente a que el contenedor de resultados sea visible
        page.waitForSelector("div[id='panResultado']", new Page.WaitForSelectorOptions()
                .setState(WaitForSelectorState.VISIBLE));
    }

    public boolean irASiguientePagina() {
        // Enfoque QA Ninja: Buscamos un <a> cuyo ID termine en 'cmlPage' Y que contenga el texto '>'
        // Usamos hasText en lugar de text-is para ser más flexibles con los espacios o el HTML &gt;
        // 📌 Buscamos coincidencia exacta y seleccionamos el primero (.first())
        Locator btnSiguiente = page.locator("a[id$='cmlPage']")
                .getByText(">", new Locator.GetByTextOptions().setExact(true))
                .first();
        
        if (btnSiguiente.isVisible()) {
            System.out.println("Avanzando a la siguiente página...");
            btnSiguiente.click();
            
            // Esperar el spinner porque la tabla carga por AJAX
            page.waitForSelector(spinner, new Page.WaitForSelectorOptions()
                    .setState(WaitForSelectorState.HIDDEN));
                    
            // Pequeña pausa para asegurar que el DOM se reescribió por completo
            page.waitForTimeout(1000); 
            return true;
        } else {
            System.out.println("No hay más páginas (botón '>' no encontrado).");
            return false;
        }
    }
}
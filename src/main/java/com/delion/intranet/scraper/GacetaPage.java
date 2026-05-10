package com.delion.intranet.scraper;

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

        // 🔥 NO busques el DOM todavía
        page.waitForTimeout(2500);

        // 🔥 fuerza aparición del dropdown con interacción real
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
    
}
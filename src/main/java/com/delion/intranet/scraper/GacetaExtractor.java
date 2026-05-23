package com.delion.intranet.scraper;

import java.util.ArrayList;
import java.util.List;

import com.delion.intranet.dto.MarcaDTO;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

public class GacetaExtractor {

    public List<MarcaDTO> extraerResultados(Page page) {

        // Preferimos la tabla específica de resultados si existe
        Locator tablaResultados = page.locator("#FormListado3\\:formDSD\\:LISTADSDDIN");
        if (tablaResultados.count() == 0) {
            // fallback: contenedor más genérico
            tablaResultados = page.locator("#FormListado3\\:formDSD");
        }

        Locator filas = tablaResultados.locator("tbody tr");
        if (filas.count() == 0) {
            // fallback: por si no existe tbody
            filas = tablaResultados.locator("tr");
        }

        List<MarcaDTO> resultados = new ArrayList<>();

        int count = filas.count();
        for (int i = 0; i < count; i++) {
            Locator fila = filas.nth(i);

            // Extraemos celdas por columna (td o th)
            Locator celdasTd = fila.locator("td");
            Locator celdasTh = fila.locator("th");

            boolean tieneTd = celdasTd.count() > 0;
            Locator celdas = tieneTd ? celdasTd : celdasTh;

            int numCeldas = celdas.count();
            if (numCeldas == 0) continue;

            List<String> valores = new ArrayList<>(numCeldas);
            for (int c = 0; c < numCeldas; c++) {
                String v = celdas.nth(c).innerText();
                if (v != null) v = v.trim();
                if (v == null || v.isBlank()) v = "";
                valores.add(v);
            }

            // Si la fila es un "esqueleto" sin contenido, la ignoramos
            boolean filaTieneContenido = valores.stream().anyMatch(s -> s != null && !s.isBlank());
            if (!filaTieneContenido) continue;

            String descripcionEstructurada = String.join(" | ", valores);

            MarcaDTO dto = MarcaDTO.builder()
                    .descripcion(descripcionEstructurada)
                    .build();

            resultados.add(dto);
        }

        return resultados;
    }
}

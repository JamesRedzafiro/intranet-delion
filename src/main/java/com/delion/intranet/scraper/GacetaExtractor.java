package com.delion.intranet.scraper;
import java.util.ArrayList;
import java.util.List;

import com.delion.intranet.dto.MarcaDTO;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;


public class GacetaExtractor {

    public List<MarcaDTO> extraerResultados(Page page) {

        Locator filas = page.locator("#FormListado3\\:formDSD tbody tr");

        List<MarcaDTO> resultados = new ArrayList<>();

        int count = filas.count();

        for (int i = 0; i < count; i++) {

            Locator fila = filas.nth(i);
            String texto = fila.innerText();

            if (texto == null || texto.isBlank()) continue;

            MarcaDTO dto = MarcaDTO.builder()
                    .descripcion(texto)
                    .build();

            resultados.add(dto);
        }

        return resultados;
    }

}

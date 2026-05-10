package com.delion.intranet.scraper;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.delion.intranet.dto.MarcaDTO;

public class GacetaScraperTest {

    
    @Test
    void debeExtraerResultados() {

        GacetaScraper scraper = new GacetaScraper();

        List<MarcaDTO> resultados = scraper.ejecutarBusqueda();

        System.out.println("Resultados encontrados: " + resultados.size());

        // validación mínima real
        Assertions.assertFalse(resultados.isEmpty(), "No se extrajo ninguna marca");

        // inspección controlada (no spam)
        resultados.stream()
                .limit(5)
                .forEach(r -> System.out.println(r));
    }
}
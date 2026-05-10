package com.delion.intranet.scraper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import com.delion.intranet.dto.MarcaDTO;


public class GacetaExtractor {

    public List<MarcaDTO> extraer(String html) {

        Document doc = Jsoup.parse(html);

        Elements filas = doc.select("table tr");

        List<MarcaDTO> resultados = new ArrayList<>();

        for (Element fila : filas) {

            String texto = fila.text();

            if (texto.isBlank()) continue;

            MarcaDTO dto = new MarcaDTO();
            dto.setDescripcion(texto);

            resultados.add(dto);
        }

        return resultados;
    }
}

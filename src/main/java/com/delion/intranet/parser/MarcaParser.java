package com.delion.intranet.parser;


import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import com.delion.intranet.dto.MarcaDTO;

@Component
public class MarcaParser {

    public List<MarcaDTO> parse(File file) throws IOException {
    String texto = extraerTexto(file);

    List<MarcaDTO> resultados = new ArrayList<>();

        String[] bloques = texto.split("Nro\\. de Expediente");

        for (int i = 1; i < bloques.length; i++) {
            String bloque = "Nro. de Expediente" + bloques[i];

            String nombre = extraerNombre(bloque);
            String titular = extraerTitular(bloque);
            String clase = extraerClase(texto); // ojo aquí aún usa texto completo
            String expediente = extraerExpediente(bloque);
            String fecha = extraerFecha(bloque);

            MarcaDTO marca = MarcaDTO.builder()
                    .nombre(limpiar(nombre))
                    .titular(limpiar(titular))
                    .clase(limpiar(clase))
                    .expediente(limpiar(expediente))
                    .fecha(limpiar(fecha))
                    .build();

            resultados.add(marca);
        }

        return resultados;
    }

    private String extraerTexto(File file) throws IOException {
        try (PDDocument document = PDDocument.load(file)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private String extraerNombre(String texto) {
        String clave = "Descripción del Signo Solicitado:";
        int inicio = texto.indexOf(clave);

        if (inicio == -1) return null;

        String sub = texto.substring(inicio + clave.length());

        String[] lineas = sub.split("\n");

        String resultado = "";
        for (int i = 0; i < lineas.length && i < 3; i++) {
            resultado += lineas[i].trim() + " ";
        }

        return resultado
                .replace("La denominación", "")
                .replaceAll("y logotipo.*", "")   // elimina todo desde "y logotipo"
                .replaceAll("Página.*", "")       // elimina paginación
                .trim();
    }

    private String extraerTitular(String texto) {
        String clave = "Solicitante(s):";
        int inicio = texto.indexOf(clave);

        if (inicio == -1) return null;

        String sub = texto.substring(inicio + clave.length());
        String[] lineas = sub.split("\n");

        String titular = lineas[0].trim();

        // cortar todo desde ", de"
        int corte = titular.indexOf(", de");
        if (corte != -1) {
            titular = titular.substring(0, corte);
        }

        return titular.trim();
    }

    private String extraerClase(String texto) {
        String inicioClave = "Clase(s):";
        String finClave = "Signo Solicitado";

        int inicio = texto.indexOf(inicioClave);
        int fin = texto.indexOf(finClave);

        if (inicio == -1 || fin == -1) return null;

        String bloque = texto.substring(inicio, fin);

        Pattern pattern = Pattern.compile("(?m)^\\s*(\\d{2})\\s*$");
        Matcher matcher = pattern.matcher(bloque);

        Set<String> clases = new LinkedHashSet<>();

        while (matcher.find()) {
            clases.add(matcher.group(1));
        }

        return String.join(",", clases);
    }

    private String extraerExpediente(String texto) {
        String clave = "Nro. de Expediente";
        int inicio = texto.indexOf(clave);

        if (inicio == -1) return null;

        int fin = texto.indexOf("Fecha de Publicación", inicio);
        String bloque = texto.substring(inicio, fin);

        return bloque.replace(clave, "").trim().split(" ")[0];
    }

    private String extraerFecha(String texto) {
        String clave = "Fecha de Publicación";
        int inicio = texto.indexOf(clave);

        if (inicio == -1) return null;

        int fin = texto.indexOf("\n", inicio);
        return texto.substring(inicio + clave.length(), fin).trim();
    }

    private String limpiar(String valor) {
        return valor == null ? null : valor.trim().replaceAll("\\s+", " ");
    }

    
}
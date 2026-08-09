package com.delion.intranet.parser;

public class PdfMarcaParser {

    public String extraerClase(String textoLimpio) {
        if (textoLimpio.contains("Clase: 35") || textoLimpio.contains("clase 35")) {
            return "35";
        } else if (textoLimpio.contains("Clase: 03") || textoLimpio.contains("clase 03")) {
            return "03";
        }
        return "No detectada";
    }

    public String extraerDecision(String textoLimpio) {
        // Convertimos a mayúsculas internamente para que la búsqueda no falle por minúsculas/mayúsculas
        String textoMayusculas = textoLimpio.toUpperCase();

        if (textoMayusculas.contains("DENEGAR") || textoMayusculas.contains("INFUNDADA")) {
            return "RECHAZADA (HAY SIMILITUD)";
        } else if (textoMayusculas.contains("OTORGAR") || textoMayusculas.contains("FUNDADA")) {
            return "APROBADA (NO HAY RIESGO)";
        }
        
        return "INDETERMINADA";
    }
}
package com.delion.intranet.parser;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.nio.file.Paths;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

public class GeneradorDataset {

    // Cambia esto a la ruta exacta donde se descargaron tus PDFs
    private static final String RUTA_PDFS = "target/descargas_indecopi_test"; 
    private static final String RUTA_CSV = "dataset_marcas.csv";

    public static void main(String[] args) {
        File carpeta = new File(RUTA_PDFS);
        File[] archivosPdf = carpeta.listFiles((dir, name) -> name.toLowerCase().endsWith(".pdf"));

        if (archivosPdf == null || archivosPdf.length == 0) {
            System.out.println("No se encontraron PDFs en la ruta: " + RUTA_PDFS);
            return;
        }

        System.out.println("Iniciando procesamiento de " + archivosPdf.length + " PDFs...");

        try (PrintWriter writer = new PrintWriter(new FileWriter(RUTA_CSV))) {
            // Escribir la cabecera del Excel/CSV
            writer.println("Archivo,Clase,Decision,Texto_Completo_Limpio");

            for (File pdf : archivosPdf) {
                try (PDDocument documento = Loader.loadPDF(pdf)) {
                    PDFTextStripper stripper = new PDFTextStripper();
                    String textoCompleto = stripper.getText(documento);

                    // 1. Limpiar el texto (quitar saltos de línea y tabulaciones para que entre en una celda de Excel)
                    String textoLimpio = textoCompleto.replaceAll("\\r\\n|\\r|\\n", " ").replaceAll("\"", "'");

                    // 2. Extraer la Clase (Búsqueda básica)
                    String clase = "No detectada";
                    if (textoLimpio.contains("Clase: 35") || textoLimpio.contains("clase 35")) {
                        clase = "35";
                    } else if (textoLimpio.contains("Clase: 03") || textoLimpio.contains("clase 03")) {
                        clase = "03";
                    } // Aquí luego agregaremos Regex para atrapar cualquier número de clase

                    // 3. Extraer la Decisión (Target de tu Red Neuronal)
                    String decision = "INDETERMINADA";
                    if (textoLimpio.contains("DENEGAR") || textoLimpio.contains("denegar el registro") || textoLimpio.contains("INFUNDADA")) {
                        decision = "RECHAZADA (HAY SIMILITUD)";
                    } else if (textoLimpio.contains("OTORGAR") || textoLimpio.contains("FUNDADA")) {
                        decision = "APROBADA (NO HAY RIESGO)";
                    }

                    // 4. Escribir la fila en el CSV
                    writer.println("\"" + pdf.getName() + "\",\"" + clase + "\",\"" + decision + "\",\"" + textoLimpio.substring(0, Math.min(textoLimpio.length(), 500)) + "...\"");
                    
                    System.out.println("✅ Procesado: " + pdf.getName() + " -> " + decision);
                } catch (Exception e) {
                    System.err.println("❌ Error al leer el archivo: " + pdf.getName());
                }
            }
            System.out.println("🎉 Dataset generado exitosamente en: " + Paths.get(RUTA_CSV).toAbsolutePath());
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
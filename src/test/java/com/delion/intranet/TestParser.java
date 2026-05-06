package com.delion.intranet;

import java.io.File;
import java.util.List;

import com.delion.intranet.dto.MarcaDTO;
import com.delion.intranet.parser.MarcaParser;

public class TestParser {

    public static void main(String[] args) {
        try {
            MarcaParser parser = new MarcaParser();

            List<File> pdfs = List.of(
                new File("C:\\Users\\James_Red\\Desktop\\intranet-delion\\src\\main\\resources\\static\\PDFs\\ImportGaceta190739270427155335.pdf"),
                new File("C:\\Users\\James_Red\\Desktop\\intranet-delion\\src\\main\\resources\\static\\PDFs\\ImportGaceta2915960159586738918.pdf"),
                new File("C:\\Users\\James_Red\\Desktop\\intranet-delion\\src\\main\\resources\\static\\PDFs\\ImportGaceta5420257147548506944.pdf")
            );

            

            for (int i =0; i < pdfs.size(); i++) {
                File pdf = pdfs.get(i);

                System.out.println("\n=== PROCESANDO PDF " + i+ " ===");

                List<MarcaDTO> marcas = parser.parse(pdf);

                
                for (MarcaDTO marca : marcas) {
                    if (marca.getNombre() == null || marca.getNombre().isBlank()) continue;
                    if (marca.getClase() == null || marca.getClase().isBlank()) continue;
                    System.out.println("=== ===");
                    System.out.println("Nombre: " + marca.getNombre());
                    System.out.println("Titular: " + marca.getTitular());
                    System.out.println("Clase: " + marca.getClase());
                    System.out.println("Expediente: " + marca.getExpediente());
                    System.out.println("Fecha: " + marca.getFecha());
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
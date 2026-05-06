package com.delion.intranet.scraper;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.*;
import java.net.URL;

public class IndecopiScraper {

    public static void main(String[] args) throws Exception {
        // 1. Conectar a la página
        Document doc = Jsoup.connect("https://pi.indecopi.gob.pe/gaceta/index.seam").get();

        // 2. Buscar enlaces a PDFs
        Elements links = doc.select("a[href$=.pdf]");
        for (Element link : links) {
            String pdfUrl = link.absUrl("href");
            System.out.println("Descargando: " + pdfUrl);

            // 3. Descargar PDF
            String fileName = pdfUrl.substring(pdfUrl.lastIndexOf("/") + 1);
            try (InputStream in = new URL(pdfUrl).openStream();
                 FileOutputStream out = new FileOutputStream("downloads/" + fileName)) {
                in.transferTo(out);
            }

            // 4. Parsear PDF
            try (PDDocument pdf = PDDocument.load(new File("downloads/" + fileName))) {
                PDFTextStripper stripper = new PDFTextStripper();
                String text = stripper.getText(pdf);
                System.out.println("Contenido del PDF:\n" + text);
            }
        }
    }
}

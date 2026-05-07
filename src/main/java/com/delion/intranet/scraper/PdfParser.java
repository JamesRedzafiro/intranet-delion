package com.delion.intranet.scraper;

import java.io.File;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

public class PdfParser {

    public String extraerTexto(File file) throws Exception {

        try (PDDocument pdf = PDDocument.load(file)) {

            PDFTextStripper stripper = new PDFTextStripper();

            return stripper.getText(pdf);
        }
    }
}
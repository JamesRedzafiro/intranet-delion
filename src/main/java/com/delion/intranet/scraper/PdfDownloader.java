package com.delion.intranet.scraper;

import java.io.File;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

public class PdfDownloader {

    public File descargar(String pdfUrl, String destino) throws Exception {

        String fileName = pdfUrl.substring(pdfUrl.lastIndexOf("/") + 1);

        Path output = Path.of(destino, fileName);

        try (
                InputStream in = URI.create(pdfUrl).toURL().openStream()
        ) {
            Files.copy(in, output);
        }

        return output.toFile();
    }
}
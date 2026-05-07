package com.delion.intranet.scraper;

import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.File;

public class IndecopiScraper {

    private final IndecopiHtmlScraper htmlScraper;
    private final PdfDownloader downloader;
    private final PdfParser parser;

    public IndecopiScraper(
            IndecopiHtmlScraper htmlScraper,
            PdfDownloader downloader,
            PdfParser parser
    ) {
        this.htmlScraper = htmlScraper;
        this.downloader = downloader;
        this.parser = parser;
    }

    public void ejecutar() throws Exception {

        Elements links = htmlScraper.obtenerLinksPdf();

        for (Element link : links) {

            String pdfUrl = link.absUrl("href");

            File file = downloader.descargar(pdfUrl, "downloads");

            String texto = parser.extraerTexto(file);

            System.out.println(texto);
        }
    }
}

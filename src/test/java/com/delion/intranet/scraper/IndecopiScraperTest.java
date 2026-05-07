package com.delion.intranet.scraper;

import java.io.File;
import java.util.List;

import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;


class IndecopiScraperTest {

    @Test
    void cuando_no_hay_links_no_descarga_ni_parsea() throws Exception {
        // arrange
        IndecopiHtmlScraper htmlScraper = mock(IndecopiHtmlScraper.class);
        PdfDownloader downloader = mock(PdfDownloader.class);
        PdfParser parser = mock(PdfParser.class);

        when(htmlScraper.obtenerLinksPdf()).thenReturn(new Elements());

        IndecopiScraper scraper = new IndecopiScraper(htmlScraper, downloader, parser);

        // act
        scraper.ejecutar();

        // assert
        verify(htmlScraper, times(1)).obtenerLinksPdf();
        verifyNoInteractions(downloader);
        verifyNoInteractions(parser);
    }

    @Test
    void cuando_hay_links_descarga_y_parsea_por_cada_pdf() throws Exception {
        // arrange
        IndecopiHtmlScraper htmlScraper = mock(IndecopiHtmlScraper.class);
        PdfDownloader downloader = mock(PdfDownloader.class);
        PdfParser parser = mock(PdfParser.class);

        Element link1 = mock(Element.class);
        when(link1.absUrl("href")).thenReturn("https://example.com/pdfs/a.pdf");

        Element link2 = mock(Element.class);
        when(link2.absUrl("href")).thenReturn("https://example.com/pdfs/b.pdf");

        Elements links = new Elements(List.of(link1, link2));
        when(htmlScraper.obtenerLinksPdf()).thenReturn(links);

        File downloaded1 = mock(File.class);
        File downloaded2 = mock(File.class);

        when(downloader.descargar("https://example.com/pdfs/a.pdf", "downloads")).thenReturn(downloaded1);
        when(downloader.descargar("https://example.com/pdfs/b.pdf", "downloads")).thenReturn(downloaded2);

        when(parser.extraerTexto(downloaded1)).thenReturn("texto-a");
        when(parser.extraerTexto(downloaded2)).thenReturn("texto-b");

        IndecopiScraper scraper = new IndecopiScraper(htmlScraper, downloader, parser);

        // act
        scraper.ejecutar();

        // assert
        verify(htmlScraper, times(1)).obtenerLinksPdf();

        verify(downloader, times(1)).descargar("https://example.com/pdfs/a.pdf", "downloads");
        verify(downloader, times(1)).descargar("https://example.com/pdfs/b.pdf", "downloads");

        verify(parser, times(1)).extraerTexto(downloaded1);
        verify(parser, times(1)).extraerTexto(downloaded2);
    }
}


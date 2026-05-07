package com.delion.intranet.scraper;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

public class IndecopiHtmlScraper {

    public Elements obtenerLinksPdf() throws Exception {
        Document doc = Jsoup
                .connect("https://pi.indecopi.gob.pe/gaceta/index.seam")
                .get();

        return doc.select("a[href$=.pdf]");
    }
}
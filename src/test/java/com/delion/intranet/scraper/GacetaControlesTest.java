package com.delion.intranet.scraper;

import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.WaitUntilState;

public class GacetaControlesTest {

    @Test
    void debeListarBotonesYLinks() {

        try (Playwright playwright = Playwright.create()) {

            Browser browser = playwright.chromium().launch(
                    new BrowserType.LaunchOptions()
                            .setHeadless(false)
            );

            Page page = browser.newPage();

            page.navigate(
                    "https://pi.indecopi.gob.pe/gaceta/index.seam",
                    new Page.NavigateOptions()
                            .setWaitUntil(WaitUntilState.DOMCONTENTLOADED)
            );

            page.waitForSelector("#FormListado");

            System.out.println("=========== BUTTONS ===========");

            Locator botones = page.locator("button, input[type='button'], input[type='submit']");

            for (int i = 0; i < botones.count(); i++) {

                Locator b = botones.nth(i);

                System.out.println();
                System.out.println("TEXT: " + b.innerText());
                System.out.println("VALUE: " + b.getAttribute("value"));
                System.out.println("ID: " + b.getAttribute("id"));
            }

            System.out.println();
            System.out.println("=========== LINKS ===========");

            Locator links = page.locator("a");

            for (int i = 0; i < links.count(); i++) {

                Locator link = links.nth(i);

                String texto = link.innerText().trim();

                if (!texto.isBlank()) {

                    System.out.println();
                    System.out.println("TEXT: " + texto);
                    System.out.println("ID: " + link.getAttribute("id"));
                }
            }

            page.waitForTimeout(10000);

            browser.close();
        }
    }
}

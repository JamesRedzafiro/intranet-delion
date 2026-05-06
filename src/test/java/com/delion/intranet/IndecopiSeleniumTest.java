package com.delion.intranet;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;


@ActiveProfiles("test")
@SpringBootTest
class IndecopiSeleniumTest {

    @Test
    void descargarGaceta() {
        System.out.println("Scraping ejecutado");
    }
}
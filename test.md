# Documentación de Pruebas del Proyecto Intranet-Delion

> **Documento de investigación / tesis**
> Revisión de todos los tests de la carpeta `src/test`, orden de creación lógica, finalidad de cada uno y tecnologías (frameworks) empleadas.

---

## 1. Contexto del proyecto

El proyecto **Intranet-Delion** es una aplicación Java/Spring Boot cuyo objetivo es:
1. Extraer datos de la **Gaceta Electrónica de INDECOPI** (Perú) mediante automatización web.
2. Procesar documentos (primero **PDF**, luego **Excel `.xls`** descargado de la Gaceta).
3. Normalizar y persistir registros de **marcas** en una base de datos.
4. (Futuro) Realizar *matching* de similitudes y exponer una API REST.

La carpeta de pruebas (`src/test/java/`) contiene **10 archivos**, de los cuales **9 son pruebas automatizadas (JUnit 5)** y **1 es una herramienta manual de inspección** (`TestParser`).

---

## 2. Marco tecnológico (frameworks y herramientas)

| Tecnología | Uso real en tests | Propósito |
|------------|-------------------|-----------|
| **JUnit 5 (Jupiter)** | ✅ Sí | Framework base de testing. Anotaciones `@Test`, aserciones `Assertions`. |
| **Spring Boot Test** (`@SpringBootTest`) | ✅ Sí | Carga el contexto completo de la aplicación (test de contexto). |
| **Playwright for Java** | ✅ Sí | Automatización de navegador (Chromium) para scraping de la Gaceta. |
| **Page Object Model (POM)** | ✅ Sí | Patrón de diseño: `GacetaPage` encapsula la interacción con la página. |
| **Apache PDFBox** | ✅ Sí (indirecto) | Lectura de PDFs a través de `MarcaParser` (usado en `TestParser`). |
| **Mockito** | ⚠️ Declarada pero **NO usada** | Dependencia en `pom.xml` para futuros unit tests de mocks. |
| **Selenium** | ❌ No usada | **No se utiliza** en este proyecto; se eligió Playwright. |
| **H2 Database** | ✅ (scope test) | Base de datos en memoria para tests de persistencia futuros. |

### Notas importantes para la tesis

- **Selenium no forma parte del proyecto.** La automatización web se resolvió con **Playwright**, que es más moderno, soporta *auto-waiting* y manejo nativo de descargas.
- **Mockito está declarado** en `pom.xml` (`mockito-core` y `mockito-junit-jupiter`) pero **ningún test actual lo utiliza**. Está preparado para futuras pruebas unitarias con mocks (ej. aislar `MarcaService` del repositorio).
- Todos los tests de scraping usan `setHeadless(false)`, es decir, **abren un navegador visible**. Esto los hace **frágiles** (dependen de la página en vivo de INDECOPI) y **no aptos para CI**.

---

## 3. Orden de creación de las pruebas (narrativa lógica)

El orden presentado a continuación corresponde a la **secuencia lógica/didáctica** en la que debieron crearse las pruebas, siguiendo el ciclo de desarrollo del proyecto:

1. **Validar el arranque de la aplicación** → `IntranetApplicationTests`
2. **Probar la extracción de PDFs (manual)** → `TestParser`
3. **Reconocimiento de la página web (exploración)** → `GacetaControlesTest`, `GacetaHtmlDebugTest`, `GacetaFilasTest`, `GacetaPlaywrightTest`
4. **Ejecutar una búsqueda real con datos correctos** → `GacetaAreaTest`
5. **Refactorizar hacia Page Object Model** → creación de `GacetaPage`
6. **Extracción estructurada de datos** → `GacetaExtraccionTest`
7. **Orquestador del scraping (integración)** → `GacetaScraper` + `GacetaScraperTest`
8. **Nuevo flujo de descarga de Excel** → `GacetaExcelExtraccionTest`

---

## 4. Detalle de cada prueba (paso a paso y finalidad)

### 4.1 `IntranetApplicationTests` — Prueba de contexto

- **Ruta:** `src/test/java/com/delion/intranet/IntranetApplicationTests.java`
- **Método:** `contextLoads()`
- **Tecnologías:** JUnit 5 + `@SpringBootTest`
- **Finalidad:** Verificar que el **contexto de Spring Boot se levanta correctamente**. Si hay un error de configuración (beans, datasource, dependencias), esta prueba falla primero.
- **Tipo de prueba:** Smoke test / prueba de humo.
- **Detalle de la clase:**
  - `@SpringBootTest` → levanta el contexto completo de la aplicación.
  - `@Test void contextLoads()` → método vacío que solo valida que el contexto se instancie sin excepciones.

```java
@SpringBootTest
class IntranetApplicationTests {
	@Test
	void contextLoads() { }
}
```

- **Orden:** **Primera** prueba creada. Todo proyecto Spring Boot la genera por defecto.

---

### 4.2 `TestParser` — Herramienta manual de inspección de PDFs

- **Ruta:** `src/test/java/com/delion/intranet/TestParser.java`
- **Estructura:** **NO es una prueba JUnit**. Contiene un método `main()` ejecutable manualmente.
- **Tecnologías:** Apache PDFBox (a través de `MarcaParser`), `MarcaDTO`.
- **Finalidad:** Probar de forma manual la **extracción de datos desde archivos PDF** (`ImportGaceta*.pdf`) usando el parser. Imprime por consola los campos extraídos: `nombre`, `titular`, `clase`, `expediente`, `fecha`.
- **Detalle del flujo:**
  1. Instancia `MarcaParser`.
  2. Define una lista de PDFs de prueba.
  3. Llama a `parser.parse(pdf)` para cada uno.
  4. Filtra registros con `nombre` y `clase` no vacíos.
  5. Imprime los campos en consola.
- **Orden:** Se creó en la **fase de pruebas con PDFs** (antes de migrar al scraping web). Es una herramienta de desarrollo, no parte del producto.

---

### 4.3 `GacetaControlesTest` — Reconocimiento de controles

- **Ruta:** `src/test/java/com/delion/intranet/scraper/GacetaControlesTest.java`
- **Método:** `debeListarBotonesYLinks()`
- **Tecnologías:** JUnit 5 + Playwright.
- **Finalidad:** **Explorar el DOM** de la Gaceta para identificar los **botones** (`button`, `input[type=button]`, `input[type=submit]`) y los **enlaces** (`a`) disponibles en la página. Es una prueba de *reconocimiento* inicial.
- **Detalle del flujo:**
  1. Lanza Chromium con `setHeadless(false)`.
  2. Navega a `https://pi.indecopi.gob.pe/gaceta/index.seam`.
  3. Espera el selector `#FormListado`.
  4. Recorre e imprime `TEXT`, `VALUE` e `ID` de cada botón.
  5. Recorre e imprime los links con texto no vacío.
- **Tipo de prueba:** Exploratoria / inspección visual.
- **Orden:** **Tercera** — primera de exploración web. Sirve para conocer qué controles existen antes de interactuar.

---

### 4.4 `GacetaHtmlDebugTest` — Inspección de tablas

- **Ruta:** `src/test/java/com/delion/intranet/scraper/GacetaHtmlDebugTest.java`
- **Método:** `debeInspeccionarTablas()`
- **Tecnologías:** JUnit 5 + Playwright.
- **Finalidad:** Tras realizar una búsqueda, **enumerar todas las tablas** del documento, mostrar su `id` y una porción de su contenido. Ayuda a localizar la tabla que contiene los resultados.
- **Detalle del flujo:**
  1. Navega a la Gaceta.
  2. Asigna fechas vía JavaScript (`document.getElementById(...).value`).
  3. Hace clic en "Buscar".
  4. Espera la carga AJAX (`waitForTimeout`).
  5. Recorre todas las tablas, imprime `ID`, y el contenido (truncado a 1000 caracteres).
- **Tipo de prueba:** Exploratoria / debugging.
- **Orden:** **Cuarta** — complementa el reconocimiento identificando la estructura de tablas tras la búsqueda.

---

### 4.5 `GacetaFilasTest` — Localización de la tabla de resultados

- **Ruta:** `src/test/java/com/delion/intranet/scraper/GacetaFilasTest.java`
- **Método:** `debeEncontrarTablaConResultados()`
- **Tecnologías:** JUnit 5 + Playwright.
- **Finalidad:** **Identificar cuál tabla contiene los resultados** reales, contando filas (`tr`) y mostrando solo las tablas con más de 5 filas.
- **Detalle del flujo:**
  1. Navega y espera `#FormListado`.
  2. Asigna fechas mediante `page.evaluate` (eliminando `readonly` y disparando eventos `change`).
  3. Clic en "Buscar".
  4. Enlista todas las tablas, su `id` y número de filas.
  5. Para tablas grandes, muestra el contenido (truncado).
- **Tipo de prueba:** Exploratoria.
- **Orden:** **Quinta** — refina la búsqueda de la tabla correcta de resultados.

---

### 4.6 `GacetaPlaywrightTest` — Lectura de filas de la tabla

- **Ruta:** `src/test/java/com/delion/intranet/scraper/GacetaPlaywrightTest.java`
- **Método:** `debeBuscarYLeerTabla()`
- **Tecnologías:** JUnit 5 + Playwright.
- **Finalidad:** **Verificar que se pueden leer los datos** de las filas del `tbody` tras la búsqueda. Es la primera aproximación a la *extracción de datos*.
- **Detalle del flujo:**
  1. Navega y espera `#FormListado`.
  2. Asigna fechas vía JS.
  3. Clic en "Buscar".
  4. Imprime el contenido completo de la página (`page.content()`).
  5. Localiza las filas `tbody tr`.
  6. Itera e imprime el texto de cada fila no vacía.
- **Tipo de prueba:** Exploratoria.
- **Orden:** **Sexta** — establece que la información se puede leer desde la tabla.

---

### 4.7 `GacetaAreaTest` — Búsqueda con datos de ingreso correctos

- **Ruta:** `src/test/java/com/delion/intranet/scraper/GacetaAreaTest.java`
- **Método:** `debeRealizarBusquedaYExtraerResultados()`
- **Tecnologías:** JUnit 5 + Playwright.
- **Comentario en código:** `//NO TOCAR` — es la referencia de cómo deben ingresarse los datos correctamente.
- **Finalidad:** **Ejecutar una búsqueda completa y exitosa** sobre la Gaceta, con fechas reales del pasado y selección del área **"SIGNOS DISTINTIVOS"**, extrayendo el HTML del panel de resultados.
- **Detalle del flujo (clave):**
  1. Navega y espera el botón `btnAceptar`.
  2. Escribe fechas reales (`01/04/2024` a `05/04/2024`) quitando el atributo `readonly`.
  3. **Selecciona el área** con `pressSequentially` a 50ms por tecla (simula tecleo humano para evitar el Error 500) y presiona `Enter`.
  4. Clic en "Buscar".
  5. Espera que el modal de carga `#modCargando` quede oculto.
  6. Extrae el `innerHTML` de `#panResultado`.
  7. Muestra el HTML truncado.
- **Tipo de prueba:** Exploratoria / validación del flujo de búsqueda.
- **Importancia:** Este test **descubrió la técnica correcta** para rellenar el combo de área (quitar `readonly` + `pressSequentially` + `Enter`). Es la base del `GacetaPage`.
- **Orden:** **Séptima** — consolida el conocimiento para automatizar la búsqueda de forma fiable.

---

### 4.8 `GacetaPage` (Page Object Model) — Clase de soporte

- **Ruta:** `src/main/java/com/delion/intranet/scraper/GacetaPage.java`
- **Tecnologías:** Playwright, patrón **Page Object Model (POM)**.
- **Finalidad:** **Encapsular toda la interacción** con la Gaceta en métodos reutilizables, evitando duplicación en los tests.
- **Métodos:**
  - `abrir()` → navega a la Gaceta y espera `btnAceptar`.
  - `escribirFechas(inicio, fin)` → rellena fechas quitando `readonly`.
  - `seleccionarAreaSignosDistintivos()` → selecciona "SIGNOS DISTINTIVOS" con tecleo simulado.
  - `buscar()` → clic en "Buscar" y espera el fin del modal de carga.
  - `obtenerHtmlResultados()` → extrae el HTML de `#panResultado`.
  - `descargarExcel(directorio, inicio, fin)` → **descarga el Excel** manejando el evento `Download` y guardándolo con nombre basado en fechas.
- **Tipo:** Clase de infraestructura (no es un test, pero es **creada para soportar los tests**).
- **Orden:** Se creó **después** de los tests exploratorios (para consolidar el conocimiento) y **antes** de los tests de extracción e integración.

---

### 4.9 `GacetaExtraccionTest` — Extracción estructurada de datos

- **Ruta:** `src/test/java/com/delion/intranet/scraper/GacetaExtraccionTest.java`
- **Método:** `debeExtraerDatosPlanosDesdeHtmlEstructuradosPorCeldas()`
- **Tecnologías:** JUnit 5 (`Assertions`), Playwright, POM (`GacetaPage`).
- **Finalidad:** **Extraer los datos de la tabla de resultados de forma estructurada por celdas**, uniéndolos con el separador `" | "`. También guarda el HTML completo en `gaceta_offline.html` para poder trabajar sin conexión.
- **Detalle del flujo:**
  1. Abre la Gaceta mediante POM.
  2. Escribe fechas y selecciona área.
  3. Busca.
  4. Verifica que el HTML no esté vacío (`Assertions.assertNotNull`).
  5. Guarda el HTML completo en `src/main/resources/static/gaceta_offline.html`.
  6. Extrae filas como strings con `extraerFilasComoStrings()`.
  7. Valida que existan filas con separador `" | "`.
- **Métodos auxiliares:**
  - `extraerFilasComoStrings(Page)` → recorre `td`/`th` de cada fila y las une con `" | "`.
  - `guardarHtmlCompleto(String)` → escribe el HTML offline.
- **Tipo de prueba:** Integración (usa POM + extracción).
- **Orden:** **Octava** — valida la extracción estructurada y genera el HTML offline para pruebas posteriores.

---

### 4.10 `GacetaScraper` + `GacetaScraperTest` — Orquestador e integración

- **Ruta (clase soporte):** `src/main/java/com/delion/intranet/scraper/GacetaScraper.java`
- **Ruta (test):** `src/test/java/com/delion/intranet/scraper/GacetaScraperTest.java`
- **Método del test:** `debeExtraerResultados()`
- **Tecnologías:** JUnit 5, Playwright, POM (`GacetaPage`), `GacetaExtractor`, `MarcaDTO`.
- **Finalidad:** **Orquestar el flujo completo de scraping** (abrir → filtrar → buscar → extraer) y verificar que se obtiene una lista de `MarcaDTO` no vacía.
- **Detalle de `GacetaScraper.ejecutarBusqueda()`:**
  1. Crea Playwright, lanza Chromium.
  2. Instancia `GacetaPage` y `GacetaExtractor`.
  3. `abrir()` → `escribirFechas("01/04/2024","05/04/2024")` → `seleccionarAreaSignosDistintivos()` → `buscar()`.
  4. Extrae el HTML de resultados.
  5. Convierte a objetos `MarcaDTO` con `extractor.extraerResultados(page)`.
  6. Cierra el navegador.
- **Detalle del test:**
  - Llama a `scraper.ejecutarBusqueda()`.
  - `Assertions.assertFalse(resultados.isEmpty())` → al menos una marca.
  - Imprime los primeros 5 resultados para inspección controlada.
- **Tipo de prueba:** **Integración end-to-end** del scraper.
- **Orden:** **Novena** — consolida el flujo completo en un orquestador reutilizable.

---

### 4.11 `GacetaExcelExtraccionTest` — Nuevo flujo de descarga de Excel

- **Ruta:** `src/test/java/com/delion/intranet/scraper/GacetaExcelExtraccionTest.java`
- **Método:** `debeDescargarExcelStaticEnDescargasExcel()`
- **Tecnologías:** JUnit 5, Playwright (evento `Download`), POM (`GacetaPage.descargarExcel()`), `java.nio.file` (gestión de archivos).
- **Finalidad:** **Validar el nuevo flujo del proyecto: descargar el Excel de la Gaceta** en lugar de procesar PDFs. Comprueba que el archivo `.xls` se guarda en `src/main/resources/static/descargas/excel/`.
- **Detalle del flujo:**
  1. Calcula dinámicamente las fechas de **ayer** y **hoy** (`LocalDate`).
  2. Formatea las fechas en `dd/MM/yyyy`.
  3. Usa el POM: `abrir()`, `escribirFechas(ayer, hoy)`, `seleccionarAreaSignosDistintivos()`, `buscar()`.
  4. Llama a `descargarExcel(EXCEL_DIR, strAyer, strHoy)` que:
     - Espera el botón `btnDescargarExcel`.
     - Registra el evento `page.waitForDownload(...)`.
     - Crea el directorio si no existe.
     - Genera el nombre `Gaceta_<inicio>_al_<fin>.xls` (con manejo de duplicados).
     - Guarda el archivo con `download.saveAs(...)`.
  5. Verifica con `assertTrue(Files.exists(...))` que el archivo existe.
  6. Maneja errores con `try/catch` y `Assertions.fail`.
- **Tipo de prueba:** Integración (nuevo flujo Excel).
- **Orden:** **Décima y última** — implementa el flujo definitivo del proyecto (migración de PDF a Excel).

---

## 5. Resumen comparativo de todos los tests

| # | Clase / Método | Framework(s) | Tipo | Finalidad |
|---|----------------|--------------|------|-----------|
| 1 | `IntranetApplicationTests.contextLoads()` | JUnit 5, SpringBootTest | Smoke | Validar contexto Spring |
| 2 | `TestParser.main()` | Apache PDFBox (manual) | Manual | Extraer datos de PDFs |
| 3 | `GacetaControlesTest.debeListarBotonesYLinks()` | JUnit 5, Playwright | Exploratorio | Reconocer botones/links |
| 4 | `GacetaHtmlDebugTest.debeInspeccionarTablas()` | JUnit 5, Playwright | Exploratorio | Inspeccionar tablas |
| 5 | `GacetaFilasTest.debeEncontrarTablaConResultados()` | JUnit 5, Playwright | Exploratorio | Localizar tabla de resultados |
| 6 | `GacetaPlaywrightTest.debeBuscarYLeerTabla()` | JUnit 5, Playwright | Exploratorio | Leer filas de la tabla |
| 7 | `GacetaAreaTest.debeRealizarBusquedaYExtraerResultados()` | JUnit 5, Playwright | Exploratorio | Búsqueda con datos correctos |
| — | `GacetaPage` (POM, clase soporte) | Playwright (POM) | Infraestructura | Encapsular interacción |
| 8 | `GacetaExtraccionTest.debeExtraerDatosPlanosDesdeHtml...` | JUnit 5, Playwright, POM | Integración | Extracción estructurada |
| 9 | `GacetaScraperTest.debeExtraerResultados()` | JUnit 5, Playwright, POM | Integración | Flujo completo del scraper |
| 10 | `GacetaExcelExtraccionTest.debeDescargarExcelStatic...` | JUnit 5, Playwright, POM | Integración | Descarga de Excel |

---

## 6. Conclusiones y observaciones para la tesis

1. **Evolución clara del proyecto:** Las pruebas reflejan la migración de **PDF → scraping HTML → Excel**. El orden de creación lógico es: contexto → PDF manual → exploración web → búsqueda correcta → POM → extracción → scraper → Excel.

2. **Playwright como elección frente a Selenium:** El proyecto usa **Playwright** y descarta **Selenium**. Justificación: mejor manejo de descargas (`Download`), *auto-waiting*, y soporte moderno de navegadores.

3. **Los tests exploratorios** (`GacetaControlesTest`, `GacetaHtmlDebugTest`, `GacetaFilasTest`, `GacetaPlaywrightTest`, `GacetaAreaTest`) son **frágiles** (abren navegador visible, dependen de la página en vivo de INDECOPI) y **no aptos para CI**. Su valor es didáctico: documentan el proceso de descubrimiento del DOM.

4. **Mockito está declarado pero sin uso.** Es una oportunidad para futuros **unit tests** que aíslen, por ejemplo, `MarcaService` o `MarcaParser` con mocks, mejorando la calidad del proyecto.

5. **Dependencias sin usar:** `jsoup`, `webflux`, `jackson-databind` están declaradas en `pom.xml` pero no se emplean en los tests actuales; indican la intención futura de exponer una **API REST**.

6. **Limitaciones actuales:** No existen unit tests con Mockito ni tests de persistencia (aunque H2 está configurado en `application-test.properties`). El `MarcaMapper` tiene un bug conocido (parseo de `fecha`), lo cual es un área de mejora a documentar.

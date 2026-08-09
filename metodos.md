viam

# Análisis de Métodos del Proyecto Intranet-Delion

> **Nota importante:** La aplicación se realizará mediante **API REST** (según decisión del cliente). Esto condiciona los métodos que son necesarios, los que servirán en el futuro y los que no sirven.

---

## 📌 Contexto del proyecto

El proyecto está migrando de trabajar con **PDFs** (fase de pruebas) a trabajar con **Excel descargado de la Gaceta** (`.xls`). Los pasos "FALTA" a futuro son: matching de similitudes, API REST y Thymeleaf.

**El objetivo final:** exponer resultados al frontend mediante **API REST** (`GET /api/comparacion`, etc.) en lugar de Thymeleaf.

---

## ✅ MÉTODOS REQUERIDOS (necesarios y bien usados)

| Clase                         | Método                                                     | Comentario                                           |
| ----------------------------- | ----------------------------------------------------------- | ---------------------------------------------------- |
| `IntranetApplication`       | `main()`                                                  | Punto de entrada Spring Boot. Esencial.              |
| `GacetaPage`                | `abrir()`                                                 | Abre la Gaceta. Esencial.                            |
| `GacetaPage`                | `escribirFechas()`                                        | Rellena fechas. Esencial.                            |
| `GacetaPage`                | `seleccionarAreaSignosDistintivos()`                      | Selecciona el área. Esencial.                       |
| `GacetaPage`                | `buscar()`                                                | Dispara la búsqueda. Esencial.                      |
| `GacetaPage`                | `descargarExcel()`                                        | **Clave para el nuevo flujo Excel**. Esencial. |
| `GacetaExtractor`           | `extraerResultados()`                                     | Extrae filas de la tabla. Esencial hoy.              |
| `GacetaScraper`             | `ejecutarBusqueda()`                                      | Orquesta el scraping. Esencial.                      |
| `MarcaRepository`           | *(interface)*                                             | Acceso a datos. Esencial.                            |
| `Marca` / `MarcaDTO`      | getters/setters (Lombok)                                    | Esenciales.                                          |
| `IntranetApplicationTests`  | `contextLoads()`                                          | Test de contexto. Necesario.                         |
| `GacetaExcelExtraccionTest` | `debeDescargarExcelStaticEnDescargasExcel()`              | Valida el**nuevo flujo Excel**. Necesario.     |
| `GacetaExtraccionTest`      | `debeExtraerDatosPlanosDesdeHtmlEstructuradosPorCeldas()` | Valida extracción. Útil.                           |
| `GacetaScraperTest`         | `debeExtraerResultados()`                                 | Integración del scraper. Útil.                     |

---

## ⚠️ MÉTODOS MAL IMPLEMENTADOS (necesarios PERO con bugs — NO eliminar)

1. **`MarcaParser.parse()`**

   - **Bug:** Se le pasa `extraerClase(texto)` con el **documento completo** en vez de `bloque`. Todos los bloques obtienen la **misma clase** (la primera encontrada).
   - **Fix:** Debería ser `extraerClase(bloque)`.
   - **Relevancia API REST:** Esencial si seguimos procesando PDFs; si el flujo pasa a Excel, no hace falta.
2. **`MarcaMapper.toEntity()`**

   - **Bug:** `LocalDate.parse(dto.getFecha(), ...)` lanza `DateTimeParseException`/`NullPointerException` si `fecha` es `null` o no está en formato `dd/MM/yyyy`.
   - **Complemento:** En `MarcaService.procesarPDF()` solo se valida `nombre` y `clase`, **no `fecha`**.
   - **Relevancia API REST:** Esencial para persistir datos correctos.
3. **`GacetaScraper.ejecutarBusqueda()`**

   - **Bug/Mejora:** Llama a `obtenerHtmlResultados()` y guarda el resultado en `String html`, pero **nunca lo usa** (variable muerta).
   - **Mejora:** Tiene **fechas hardcodeadas** (`01/04/2024` a `05/04/2024`), limita la reutilización.
   - **Relevancia API REST:** Debería aceptar parámetros por API (fechas, área) en lugar de hardcodear.
4. **`GacetaPage.obtenerHtmlResultados()`**

   - Su resultado se descarta en `GacetaScraper`. Útil para *debug*, pero hoy en el flujo principal es código muerto.
   - **Recomendación:** Mantener para depuración, pero documentar que no es parte del flujo principal.
5. **Duplicación de lógica de descarga**

   - La lógica de `descargarExcel()` de `GacetaPage` está **duplicada** dentro de `GacetaExcelExtraccionTest`.
   - **Problema:** Dos versiones que pueden divergir; mala mantenibilidad.
   - **Fix:** El test debería delegar en `GacetaPage.descargarExcel()`.

---

## � MÉTODOS QUE SERVIRÁN EN EL FUTURO (hoy no se usan al 100%)

1. **`MarcaService.procesarPDF()`**

   - El Readme indica que el PDF es "PARA PRUEBAS" y el flujo migra a Excel.
   - Si se abandona el PDF → pasa a **innecesario**.
   - Si se mantienen PDFs históricos → **servirá en el futuro**.
   - **Relevancia API REST:** Un endpoint `POST /marcas/procesar-pdf` podría exponerlo.
2. **Métodos privados de `MarcaParser`**

   - `extraerTexto`, `extraerNombre`, `extraerTitular`, `extraerClase`, `extraerExpediente`, `extraerFecha`, `limpiar`.
   - Útiles **solo si** se sigue trabajando con PDFs. Si todo pasa a Excel, quedarán obsoletos.
3. **`TestParser.main()`**

   - Herramienta manual de prueba/inspección (no es JUnit). Útil durante desarrollo, no es parte del producto.
4. **`GacetaExtraccionTest.extraerFilasComoStrings()`** y **`guardarHtmlCompleto()`**

   - Lógica casi idéntica a `GacetaExtractor`. Sirven para debug/offline (`gaceta_offline.html`).
   - **Ideal:** deberían usar `GacetaExtractor` en lugar de duplicar.

---

## �️ MÉTODOS QUE NO SIRVEN (innecesarios / obsoletos de depuración)

Estos son test de exploración puntual creados durante el desarrollo. Abren navegador real (`setHeadless(false)`), dependen de la página en vivo de INDECOPI, son frágiles y **no aportan a CI**.

| Clase                    | Método                                      | Motivo                                                               |
| ------------------------ | -------------------------------------------- | -------------------------------------------------------------------- |
| `GacetaAreaTest`       | `debeRealizarBusquedaYExtraerResultados()` | Exploratorio (marcado "NO TOCAR"). Duplica lógica de`GacetaPage`. |
| `GacetaControlesTest`  | `debeListarBotonesYLinks()`                | Imprime botones/links. Exploratorio.                                 |
| `GacetaFilasTest`      | `debeEncontrarTablaConResultados()`        | Inspecciona tablas. Exploratorio.                                    |
| `GacetaHtmlDebugTest`  | `debeInspeccionarTablas()`                 | Inspecciona tablas (solapa con el anterior). Exploratorio.           |
| `GacetaPlaywrightTest` | `debeBuscarYLeerTabla()`                   | Lectura de tabla. Redundante.                                        |

---

## 📋 Dependencias en `pom.xml` (sugieren métodos futuros)

`jsoup`, `spring-boot-starter-webflux`, `jackson-databind`, `spring-boot-starter-webmvc` están declaradas pero **no se usan** en el código actual. Indican intención de crear **API REST** (Paso 5 del Readme).

**No hay ningún `@RestController` aún.** Habrá que crearlos para exponer la lógica actual como API REST.

---

## 🔧 Implicaciones de hacer la app por API REST

- Crear `@RestController` para exponer:
  - `POST /gaceta/buscar` (ejecutar búsqueda con fechas/área como parámetros).
  - `POST /gaceta/descargar-excel` (descargar y guardar Excel).
  - `GET /api/comparacion` (resultados de matching).
  - `POST /marcas/procesar-pdf` (si se mantiene PDF).
- `GacetaScraper.ejecutarBusqueda()` debería aceptar parámetros (fechas, área) en lugar de hardcodear.
- `MarcaService` debería exponer métodos para la capa REST.
- Corregir los bugs detectados antes de exponerlos por API (parse, mapper).

---

## ❓ Dudas pendientes

1. **¿Se abandonará definitivamente el procesamiento de PDFs?**

   - Si es así → `MarcaService.procesarPDF()` y todos los métodos de `MarcaParser` pasan a **innecesarios** (se pueden eliminar).
   - Si no → se corrigen y conservan.
2. **¿Los test exploratorios** (`GacetaAreaTest`, `GacetaControlesTest`, `GacetaFilasTest`, `GacetaHtmlDebugTest`, `GacetaPlaywrightTest`) ya cumplieron su función?

   - ¿Los elimino o los conservo como referencia?
3. **¿Corrijo los bugs** de `MarcaParser.parse()` y `MarcaMapper.toEntity()`, y elimino la **variable muerta** en `GacetaScraper`?

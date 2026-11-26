# Arquitectura Técnica y Catálogo de Métodos

> **Especificación de Componentes, Clases, Métodos y Contratos REST**  
> **Intranet Delion & AI Surveillance Service**

---

## 1. Arquitectura del Sistema

El sistema implementa una arquitectura desacoplada de microservicios:
* **Backend de Gestión y Automatización (Spring Boot / Java 21):** Responsable de la persistencia de datos (JPA / PostgreSQL / H2), orquestación de Playwright para scraping de la Gaceta e INDECOPI, gestión de carteras de clientes y consumo reactivo del servicio de IA.
* **Microservicio de Inteligencia Artificial (FastAPI / Python 3.14):** Responsable del procesamiento de lenguaje natural (PLN), cálculo de similitudes multidimensionales, inferencia de probabilidad de confusión con ensamble de ML (`joblib`) y generación de dictámenes explicables (XAI).
* **Frontend Web (HTML5, CSS3, JS Vanilla / React Vite):** Interfaz para abogados y analistas de marcas.

---

## 2. Catálogo de Clases y Métodos: Backend Spring Boot

### Paquete `com.delion.intranet.client`

#### `AiSurveillanceClient`
Cliente HTTP reactivo basado en `WebClient` para comunicación con el microservicio FastAPI.
* `predecirConflicto(brandProtected, brandApplied, classProtected, classApplied)`: Ejecuta una predicción de cotejo individual síncrona/bloqueante con timeout de 10s. Retorna `AiPredictionResponseDTO`.
* `vigilanciaMasiva(brandApplied, classApplied, clientes)`: Ejecuta una comparación por lotes contra toda la cartera de marcas de clientes activos mediante `POST /api/v1/batch-predict`.

### Paquete `com.delion.intranet.scraper`

#### `IndecopiPropiedadIntelectualPage`
Page Object Model (POM) para la interacción con el portal de resoluciones de jurisprudencia de INDECOPI (`/buscadorResoluciones/propiedad-intelectual.seam`).
* `abrirBuscadorYActivarFormulario()`: Inicializa la página y activa la pestaña de búsqueda por contenido textual.
* `buscarPorPalabraYAnio(palabraClave, anio)`: Llena los inputs del formulario y dispara la consulta AJAX de RichFaces.
* `descargarPdfsDePaginaActual(directorioDestino, maxPdfs)`: Extrae los tokens seguros de descarga de las filas visibles y descarga directamente los archivos PDF usando `page.request().get()` para evitar colapsar el ciclo de vida del navegador.
* `irASiguientePagina()`: Avanza la paginación del Datascroller y espera la actualización asíncrona de la tabla de resultados.

#### `IndecopiMassScraper`
Ejecutable desatendido para la extracción masiva de resoluciones en segundo plano.
* `main(args)`: Punto de entrada autónomo con manejo de 28 consultas especializadas por clases Niza y rotación de contextos de navegador.

#### `GacetaPage` y `GacetaScraper`
* `abrir()`, `escribirFechas()`, `seleccionarAreaSignosDistintivos()`, `buscar()`: Automatizan la navegación en la Gaceta Electrónica de Propiedad Industrial de INDECOPI.
* `descargarExcel()`: Descarga el archivo oficial `.xls` consolidado con las publicaciones del día o rango seleccionado.

### Paquete `com.delion.intranet.service`

#### `ExcelImportService`
* `importarMarcasDesdeExcel(archivoExcel)`: Lee el formato HSSF de Apache POI (`.xls`), normaliza denominaciones, titulares, clases y expedientes, y los persiste en la entidad `Marca`.

#### `MarcaService`
* `guardarMarca(marcaDTO)`: Valida y registra una nueva marca en el repositorio.
* `listarTodas()`: Recupera el inventario de marcas procesadas.

### Paquete `com.delion.intranet.model` y `repository`
* **`Marca`:** Solicitudes publicadas en la Gaceta (expediente, denominación, titular, clase, fecha).
* **`MarcaCliente`:** Cartera de signos distintivos protegidos del Estudio Delion con sus respectivas clases Niza y estado de vigencia.
* **`AlertaOposicion`:** Registro de riesgos de confusión detectados por el sistema (marca solicitada vs marca cliente, probabilidad de confusión, veredicto proyectado, justificación XAI y estado de revisión).

---

## 3. Catálogo de Módulos y Métodos: AI Service (FastAPI)

### Paquete `app.similarity`

#### `phonetic_es.py`
* `spanish_phonetic_code(text)`: Transforma la denominación según reglas fonológicas hispanoamericanas:
  * Homogeneización de bilabiales `/b/` (`B` y `V`).
  * Unificación por seseo `/s/` (`Z`, y `C` ante `E`, `I`).
  * Asignación del fonema oclusivo velar `/k/` (`K`, `QU`, y `C` ante `A`, `O`, `U`).
  * Yeísmo consonántico (`LL` $\rightarrow$ `Y`).
  * Fricativas velares `/x/` (`G` ante `E`/`I` y `J`).
  * Eliminación de `H` muda y reducción de consonantes dobles.
* `compute_phonetic_similarity(brand_a, brand_b)`: Calcula la similitud fonética combinando coincidencia de códigos normalizados y Levenshtein fonológico (0 a 100%).

#### `orthographic.py`
* `levenshtein_ratio(s1, s2)`: Distancia de edición normalizada de 0 a 100%.
* `jaro_winkler_similarity(s1, s2)`: Ponderación con énfasis en los primeros 4 caracteres (prefijos y raíces léxicas).
* `bigram_dice(s1, s2)`: Coeficiente de Dice sobre pares de caracteres adyacentes.
* `compute_orthographic_similarity(brand_a, brand_b)`: Combinación ponderada ($40\%$ Levenshtein + $40\%$ Jaro-Winkler + $20\%$ Dice).

#### `semantic.py`
* `compute_semantic_similarity(brand_a, brand_b)`: Evalúa similitud conceptual:
  1. Diccionario de equivalencias de traducción de marcas comunes evaluadas por INDECOPI (*King/Rey*, *Sun/Sol*, etc.).
  2. Embeddings multilingües con modelo SBERT (`paraphrase-multilingual-MiniLM-L12-v2`).
  3. Cálculo de distancia Chi-cuadrada ($\chi^2$) en el espacio latente de conceptos.

#### `nice_classification.py`
* `compute_nice_affinity(class_a, class_b)`: Matriz de conexidad competitiva (0 a 100%) entre las 45 clases Niza, reflejando criterios del TJCA (ej. conexidad fuerte entre clase 05 productos farmacéuticos y clase 35 retail/farmacias).

#### `morphological.py`
* `count_syllables_es(word)`: Estimación fonológica de número de sílabas por agrupamiento vocálico.
* `get_initial_syllable(word)`: Extracción de la sílaba inicial (heurística de mayor impacto perceptivo en el consumidor).
* `compute_morphological_features(brand_a, brand_b, class_a, class_b)`: Genera el vector de 10 dimensiones morfológicas y jurisprudenciales.

---

## 4. Endpoints de la API REST (FastAPI)

### `POST /api/v1/predict`
* **Request:** `ComparisonRequest` (`brand_protected`, `brand_applied`, `class_protected`, `class_applied`).
* **Response:** `PredictionResponse`:
  * `confusion_probability` (float: 0.0 - 100.0)
  * `predicted_verdict` ("OPOSICION_FUNDADA_RIESGO_ALTO" | "RIESGO_MEDIO_EVALUAR" | "OPOSICION_INFUNDADA_RIESGO_BAJO")
  * `risk_of_confusion` (boolean)
  * `similarity_scores` (fonética, ortográfica, semántica, afinidad Niza, global)
  * `xai_report` (resumen ejecutivo, fundamentos jurídicos, ponderación de signos y clases)

### `POST /api/v1/batch-predict`
* **Request:** `BatchComparisonRequest` (`brand_applied`, `class_applied`, lista de `protected_brands`).
* **Response:** Lista de `PredictionResponse` ordenadas descendentemente por probabilidad de riesgo.

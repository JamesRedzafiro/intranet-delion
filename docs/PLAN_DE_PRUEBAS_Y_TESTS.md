# Plan de Pruebas y Documentación de Testing

> **Documento de Control de Calidad y Pruebas de Integración (QA)**  
> **Intranet Delion & AI Surveillance Service**

---

## 1. Marco Tecnológico de Testing

| Framework / Herramienta | Capa | Propósito en el Proyecto |
| :--- | :--- | :--- |
| **JUnit 5 (Jupiter)** | Java / Spring Boot | Motor de ejecución de pruebas unitarias y de integración. |
| **Spring Boot Test (`@SpringBootTest`)** | Java / Spring Boot | Carga del contexto de dependencias e inyección de beans. |
| **Playwright for Java** | Automatización Web | Navegación autónoma en Chromium para scraping en Gaceta e INDECOPI. |
| **Apache PDFBox** | Java Core | Validación de extracción de texto y cabeceras de resoluciones. |
| **Pytest / Scikit-learn Test Split** | Python / AI Service | Validación cruzada, cálculo de métricas y evaluación de matrices de confusión. |
| **H2 In-Memory Database** | Persistencia Test | Base de datos relacional volátil para aislamiento de pruebas sin afectar producción. |

---

## 2. Catálogo de Pruebas Automatizadas (Java / Spring Boot)

### 1. `IntranetApplicationTests.java`
* **Ruta:** `src/test/java/com/delion/intranet/IntranetApplicationTests.java`
* **Tipo:** Prueba de Contexto.
* **Finalidad:** Verifica que la aplicación Spring Boot cargue todos sus componentes, repositorios, configuraciones y beans sin fallos de inyección de dependencias (`contextLoads`).

### 2. `IndecopiPdfExtraccionTest.java`
* **Ruta:** `src/test/java/com/delion/intranet/page/IndecopiPdfExtraccionTest.java`
* **Tipo:** Prueba de Integración Web con INDECOPI en Vivo.
* **Finalidad:**
  * Abre el portal de jurisprudencia de INDECOPI en modo Headless.
  * Valida que el formulario de búsqueda por texto se active correctamente.
  * Realiza consultas exploratorias por término ("marca denominativa") en los años 2024, 2025 y 2026.
  * Corrobora el mensaje de conteo total de resoluciones devuelto por el servidor de INDECOPI.

### 3. `GacetaExcelExtraccionTest.java`
* **Ruta:** `src/test/java/com/delion/intranet/scraper/GacetaExcelExtraccionTest.java`
* **Tipo:** Prueba de Flujo de Descarga.
* **Finalidad:** Valida la interacción con el botón de exportación de la Gaceta Electrónica y comprueba que el archivo `.xls` se guarde íntegro en `src/main/resources/static/descargas/excel/`.

### 4. `GacetaExtraccionTest.java`
* **Ruta:** `src/test/java/com/delion/intranet/scraper/GacetaExtraccionTest.java`
* **Tipo:** Prueba de Parsing HTML / Celdas.
* **Finalidad:** Valida que `GacetaExtractor` pueda procesar estructuras tabulares de la Gaceta y generar objetos `MarcaDTO` válidos sin generar excepciones de formato.

### 5. `GacetaScraperTest.java`
* **Ruta:** `src/test/java/com/delion/intranet/scraper/GacetaScraperTest.java`
* **Tipo:** Prueba de Integración End-to-End del Scraper.
* **Finalidad:** Ejecuta el ciclo completo de búsqueda por rango de fechas en la Gaceta, extracción de registros y verificación de resultados.

---

## 3. Pruebas y Validación del Microservicio de IA (Python)

### 1. Arnés de Evaluación Científica (`benchmark_evaluation.py`)
* **Ruta:** `ai-service/scripts/benchmark_evaluation.py`
* **Tipo:** Benchmark Experimental y Validación de Tesis.
* **Finalidad:**
  * Evalúa el test ciego de **199 resoluciones reales del año 2026**.
  * Ejecuta comparativas multi-algorítmicas frente a Levenshtein, Jaro-Winkler y Double Metaphone estándar.
  * Calcula de forma automatizada: Exactitud, Precisión, Recall, F1-Score, Tasa de Omisión y Matriz de Confusión.

### 2. Prueba de Entrenamiento y Calibración (`train_model.py`)
* **Ruta:** `ai-service/scripts/train_model.py`
* **Tipo:** Validación de Backtesting Jurisprudencial.
* **Finalidad:** Entrena el clasificador con datos de 2024-2025 y evalúa la generalización en 2026, asegurando que el modelo exportado a `trained_classifier.joblib` cumpla con los estándares de predicción.

---

## 4. Instrucciones para Ejecutar la Suite de Pruebas

### En Java / Spring Boot:
```bash
# Compilar código y pruebas
mvn test-compile

# Ejecutar pruebas unitarias de contexto
mvn test -Dtest=IntranetApplicationTests

# Ejecutar validación de extracción de resoluciones INDECOPI
mvn test -Dtest=IndecopiPdfExtraccionTest
```

### En Python / AI Service:
```bash
cd ai-service
.\.venv\Scripts\activate

# Ejecutar el benchmark científico comparativo
python scripts/benchmark_evaluation.py

# Verificar predicción en tiempo real
python -c "from app.models.predictor import predict_trademark_conflict, ComparisonRequest; print(predict_trademark_conflict(ComparisonRequest(brand_protected='KOLINOS', brand_applied='COLINOS', class_protected='03', class_applied='03')).confusion_probability)"
```

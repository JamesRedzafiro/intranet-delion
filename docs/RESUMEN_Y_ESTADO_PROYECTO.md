# Resumen Ejecutivo y Estado del Proyecto: Intranet Delion & AI Surveillance

> **Sistema Integral de Vigilancia Tecnológica Marcaria y Detección de Conflictos en INDECOPI**  
> **Estudio Delion (1984 - 2026)** | **Proyecto de Grado / Tesis de Ingeniería y Derecho**  
> *Fecha de última actualización:* 26 de septiembre de 2026

---

## 1. Visión General del Proyecto

El proyecto **Intranet Delion** es una plataforma corporativa y de inteligencia artificial diseñada para automatizar la vigilancia de marcas registradas frente a las solicitudes publicadas en la **Gaceta Electrónica de Propiedad Industrial de INDECOPI (Perú)**.

El sistema resuelve la vulnerabilidad de los métodos tradicionales de búsqueda fonética y sintáctica (que presentan tasas de omisión superiores al 80%), implementando un **enfoque multidimensional de Procesamiento de Lenguaje Natural (PLN)** adaptado al español peruano junto con un **ensamble supervisado de Machine Learning** calibrado con jurisprudencia real (2024–2026).

```mermaid
flowchart LR
    A["Gaceta INDECOPI / Resoluciones"] -->|"Playwright Scraper"| B["Spring Boot Core (Java 21)"]
    B -->|"WebClient HTTP"| C["Delion AI Service (FastAPI / Python)"]
    C -->|"PLN Multidimensional + Ensamble"| D["trained_classifier.joblib"]
    C -->|"Reporte XAI"| B
    B -->|"Alertas de Oposición"| E["Base de Datos / Repositorio"]
    B -->|"REST API"| F["Frontend Intranet Delion"]
```

---

## 2. Lo Creado y Avanzado (100% Implementado y Verificado)

### A. Capa de Scraping y Automatización Web (Java + Playwright)
* **[`IndecopiPropiedadIntelectualPage.java`](file:///c:/Users/James_Red/Desktop/intranet-delion/src/main/java/com/delion/intranet/page/IndecopiPropiedadIntelectualPage.java):** Page Object Model robusto para el buscador de resoluciones de INDECOPI, con manejo de AJAX RichFaces, navegación por Datascroller y descarga directa asíncrona de PDFs vía token de sesión.
* **[`IndecopiMassScraper.java`](file:///c:/Users/James_Red/Desktop/intranet-delion/src/main/java/com/delion/intranet/scraper/IndecopiMassScraper.java):** Motor de recolección continua desatendida en modo Headless con batería de 28 consultas especializadas por clases Niza y resolución de duplicados.
* **[`GacetaPage.java`](file:///c:/Users/James_Red/Desktop/intranet-delion/src/main/java/com/delion/intranet/scraper/GacetaPage.java) y [`GacetaScraper.java`](file:///c:/Users/James_Red/Desktop/intranet-delion/src/main/java/com/delion/intranet/scraper/GacetaScraper.java):** Automatización de descarga y extracción de la Gaceta Electrónica diaria.

### B. Microservicio de Inteligencia Artificial (Python 3.14 + FastAPI)
* **[`ai-service/app/main.py`](file:///c:/Users/James_Red/Desktop/intranet-delion/ai-service/app/main.py):** API REST de alto rendimiento con endpoints `/health`, `/api/v1/predict` (cotejo individual) y `/api/v1/batch-predict` (vigilancia de cartera masiva).
* **Motores de Similitud Multidimensional:**
  * **[`phonetic_es.py`](file:///c:/Users/James_Red/Desktop/intranet-delion/ai-service/app/similarity/phonetic_es.py):** Algoritmo *PhoneticSpanish* con codificación fonológica para español peruano (seseo `C/S/Z`, yeísmo `LL/Y`, bilabiales `B/V`, oclusivas velares `/k/`).
  * **[`orthographic.py`](file:///c:/Users/James_Red/Desktop/intranet-delion/ai-service/app/similarity/orthographic.py):** Similitud ortográfica compuesta (Levenshtein ponderado, Jaro-Winkler con énfasis en prefijos y Bigram Dice).
  * **[`semantic.py`](file:///c:/Users/James_Red/Desktop/intranet-delion/ai-service/app/similarity/semantic.py):** Análisis conceptual mediante equivalencias de traducción (ej. *The King* vs *El Rey*) y embeddings SBERT multilingües con distancia Chi-cuadrada ($\chi^2$).
  * **[`nice_classification.py`](file:///c:/Users/James_Red/Desktop/intranet-delion/ai-service/app/similarity/nice_classification.py):** Matriz de afinidad competitiva y conexidad de productos/servicios según criterios del Tribunal de Justicia de la Comunidad Andina (TJCA).
  * **[`morphological.py`](file:///c:/Users/James_Red/Desktop/intranet-delion/ai-service/app/similarity/morphological.py):** Extracción de longitudes, ratio de caracteres, conteo fonológico de sílabas y reglas para marcas cortas ($\le 4$ letras).
  * **[`symspell_filter.py`](file:///c:/Users/James_Red/Desktop/intranet-delion/ai-service/app/similarity/symspell_filter.py):** Filtro de preselección ultrarrápido $O(1)$ para cribado masivo de miles de marcas en milisegundos.
* **Explicabilidad Jurídica (XAI):**
  * **[`xai_reporter.py`](file:///c:/Users/James_Red/Desktop/intranet-delion/ai-service/app/services/xai_reporter.py):** Generador de auditoría jurídica con desglose de fundamentos legales (artículos 134, 135 y 136 de la Decisión Andina 486).

### C. Datasets Oficiales y Pipeline de Extracción (1,164 PDFs & 940 Litigios Reales)
* **Descarga Masiva:** 1,164 PDFs organizados por año en `ai-service/data/resoluciones_pdf/`:
  * `2024/`: 369 PDFs
  * `2025/`: 553 PDFs
  * `2026/`: 242 PDFs
* **Extracción con IA (`extract_resolutions_gemini.py`):** Procesamiento estructurado con Gemini Flash, extrayendo denominaciones solicitadas y opositoras, clases Niza, características morfológicas, fallos y justificación jurídica.
* **Datasets CSV Generados:**
  * `dataset_indecopi_2024.csv`: 304 pares en disputa.
  * `dataset_indecopi_2025.csv`: 437 pares en disputa.
  * `dataset_indecopi_2026.csv`: 199 pares en disputa.
  * **[`dataset_indecopi_denominativas.csv`](file:///c:/Users/James_Red/Desktop/intranet-delion/ai-service/data/dataset_indecopi_denominativas.csv):** **940 registros únicos consolidados** (617 con conflicto fundada/riesgo, 323 infundadas/coexistencia).

### D. Entrenamiento con Partición Temporal y Benchmark de Tesis
* **Modelo Entrenado:** Ensamble híbrido calibrado (Red Neuronal MLP + Gradient Boosting + Random Forest) guardado en `ai-service/app/models/trained_classifier.joblib`.
* **Partición Temporal (Backtesting):** Entrenamiento en **2024–2025 (741 casos)** y prueba ciega en **2026 (199 casos)**.
* **Resultados Experimentales Validados:**
  * **Recall (Exhaustividad):** **97.73%** (frente al 18.18% de Levenshtein y 19.70% de Metaphone).
  * **Tasa de Omisión:** Reducida al **2.27%** (frente al 81.82% tradicional).
  * **Precisión:** **77.25%** | **F1-Score:** **86.29%** | **Latencia:** **8.82 ms**.

### E. Integración en Spring Boot (Java Core)
* **[`AiSurveillanceClient.java`](file:///c:/Users/James_Red/Desktop/intranet-delion/src/main/java/com/delion/intranet/client/AiSurveillanceClient.java):** Cliente reactivo no bloqueante con WebClient para comunicación con FastAPI.
* **Entidades JPA:** `Marca`, `MarcaCliente`, `AlertaOposicion`.
* **DTOs:** `AiComparisonRequestDTO`, `AiPredictionResponseDTO`, `AiBatchComparisonRequestDTO`.
* **Servicios:** `MarcaService`, `ExcelImportService`.

### F. Frontend Rediseñado con Estándares Anti-Clichés de IA (Alta Gama / Crafted UI)
* **[`frontend/index.html`](file:///c:/Users/James_Red/Desktop/intranet-delion/frontend/index.html):** Landing page institucional con diseño editorial de firma boutique internacional:
  * **Tipografía Calibrada:** *Instrument Serif* para titulares editoriales de gran presencia, *Plus Jakarta Sans* para lectura limpia y *JetBrains Mono* para datos forenses e indicadores técnicos.
  * **Layout Asimétrico:** Eliminación de tarjetas genéricas simétricas; división editorial en 2 columnas, expediente en vivo de cotejo real (*VITALIS* vs *VITALITE*) y matriz de evidencia científica con los resultados del benchmark 2026.
  * **Interacciones y Accesibilidad:** Modo Oscuro (obsidiana/pizarra) y Claro (alabastro cálido), micro-animaciones táctiles, formulario confidencial de contacto y pasarela modal a la intranet.
* **[`frontend/dashboard.html`](file:///c:/Users/James_Red/Desktop/intranet-delion/frontend/dashboard.html):** Terminal de Vigilancia Tecnológica Marcaria de alta densidad (estilo *Linear* / *Bloomberg* para propiedad intelectual):
  * **Telemetría y Estado en Tiempo Real:** Barra superior con latencia media (8.82 ms), estado del microservicio FastAPI y número de edición de la Gaceta INDECOPI auditada.
  * **Bira de Comandos y Atajos de Teclado:** Búsqueda predictiva instantánea activable con atajo `⌘K` o `/`, y tecla `Esc` para cierre rápido de modales.
  * **Tabla Quirúrgica de Alertas:** Filas compactas con micro-indicadores de riesgo (puntos de color discretos), expedientes INDECOPI y barras de progreso proporcionales de 1px.
  * **Suite de 4 Modales Operativos:**
    1. *Dictamen Forense XAI:* Explicabilidad jurídica fundamentada en el Art. 136 inc. a) de la Decisión 486 CAN.
    2. *Redactor de Oposición INDECOPI:* Borrador formal listo para presentar ante la Dirección de Signos Distintivos con copiado en 1 clic.
    3. *Probador de Inferencia IA:* Cotejo en tiempo real ejecutando el microservicio en vivo.
    4. *Ingesta de Gaceta:* Área de carga y procesamiento de publicaciones semanales.

---

## 3. Lo que Falta Terminar (En Progreso / Refactorización)

1. **Controlador REST para Alertas en Spring Boot:**
   * Crear `AlertaOposicionController.java` para exponer endpoints REST (`GET /api/alertas`, `POST /api/alertas/evaluar-gaceta`, `PUT /api/alertas/{id}/revisar`) que permitan al frontend listar y gestionar las alertas de oposición detectadas.
2. **Conexión Frontend $\leftrightarrow$ Backend:**
   * Conectar los formularios y tablas de `frontend/` mediante llamadas `fetch()` / `axios` hacia los endpoints de Spring Boot (`http://localhost:8080/api/alertas`) y FastAPI (`http://localhost:8000`).
3. **Automatización del flujo de carga de Gaceta:**
   * Vincular `ExcelImportService` con un endpoint de carga de archivo (`POST /api/gaceta/upload-excel`) para que cuando el usuario suba el `.xls` semanal de INDECOPI, se dispare inmediatamente la vigilancia automática por lotes.
4. **Exportación de Dictamen Jurídico en PDF:**
   * Formatear el reporte de Explicabilidad (`xai_report`) en una plantilla PDF imprimible con membrete del Estudio Delion para entregar directamente al cliente.

---

## 4. Lo que Falta Iniciar (Módulos Futuros / Nuevas Fases)

1. **Scheduler Desatendido de Vigilancia Diaria:**
   * Tarea programada (`@Scheduled` en Spring Boot) que ejecute Playwright de madrugada, descargue la última edición de la Gaceta de INDECOPI, la procese con la IA y deje listas las alertas antes del inicio de la jornada laboral.
2. **Módulo de Notificaciones Automáticas:**
   * Servicio de despacho automático de correos electrónicos (JavaMailSender) o integración WhatsApp Webhook para avisar al cliente cuando se detecte un signo con $\ge 70\%$ de riesgo de confusión.
3. **Migración del Frontend a Dashboard React + Vite (Opcional recomendado):**
   * Migrar la UI actual a una SPA moderna en React con componentes interactivos (gráficos de radar de similitud fonética/ortográfica/semántica, tablas con filtros avanzados de clases Niza).
4. **Contenedorización para Despliegue (Docker Compose):**
   * Crear `docker-compose.yml` que orqueste:
     * Contenedor 1: Backend Spring Boot (Java 21).
     * Contenedor 2: AI Service FastAPI (Python 3.14 con modelo joblib).
     * Contenedor 3: Base de Datos PostgreSQL.
5. **Autenticación y Seguridad (Spring Security + JWT):**
   * Módulo de login y roles para diferenciar accesos (Socio / Abogado Litigante / Asistente Legal).

---

## 5. Matriz de Estado y Prioridades

| Módulo / Característica | Estado | Prioridad Siguiente | Esfuerzo Estimado |
| :--- | :---: | :---: | :---: |
| Scraping Masivo INDECOPI (1,164 PDFs) | **100% Terminado** | Mantenimiento | Bajo |
| Pipeline Extracción Gemini (940 registros) | **100% Terminado** | Concluido | Concluido |
| Motores Similitud PLN + Morfológico | **100% Terminado** | Concluido | Concluido |
| Ensamble ML + Partición Temporal (2026 Test) | **100% Terminado** | Concluido | Concluido |
| Benchmark Científico Comparativo (Tesis) | **100% Terminado** | Redacción Tesis | Concluido |
| Cliente Spring Boot WebClient (`AiSurveillanceClient`) | **100% Terminado** | Concluido | Concluido |
| Controlador REST de Alertas (`AlertaController`) | **0% Por Iniciar** | **Alta (Inmediata)** | 2 horas |
| Carga y cotejo web de Gaceta Excel | **70% En Progreso** | **Alta (Inmediata)** | 3 horas |
| Conexión UI Frontend con APIs | **50% En Progreso** | **Media** | 3 horas |
| Reporte descargable de dictamen PDF | **0% Por Iniciar** | **Media** | 4 horas |
| Docker Compose para despliegue | **0% Por Iniciar** | **Baja** | 2 horas |
